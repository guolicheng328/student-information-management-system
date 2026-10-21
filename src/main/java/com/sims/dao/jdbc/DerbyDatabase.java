package com.sims.dao.jdbc;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.sql.*;
import java.util.*;
import java.util.function.Supplier;

/** One serialized embedded connection with a shared transaction per service operation. */
public final class DerbyDatabase implements AutoCloseable {
    @FunctionalInterface public interface RowReader<T> { T read(ResultSet row) throws SQLException; }
    private final Connection connection;
    private final String url;
    private int depth;
    private boolean rollbackOnly;
    private boolean closed;

    public DerbyDatabase(Path directory) {
        Path path=directory.toAbsolutePath().normalize();
        if (path.toString().contains(";")) throw new IllegalArgumentException("数据库路径不能含分号");
        url="jdbc:derby:"+path;
        Connection opened=null;
        try {
            Files.createDirectories(path.getParent());
            opened=DriverManager.getConnection(url+";create=true"); connection=opened;
            connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE); initialize();
        } catch (SQLException | IOException | RuntimeException ex) {
            if (opened!=null) try { if (!opened.getAutoCommit()) opened.rollback(); opened.close(); }
            catch (SQLException close) { ex.addSuppressed(close); }
            throw new PersistenceException("无法打开整合版数据库，请检查路径权限、版本或其他进程占用",ex);
        }
    }
    private void initialize() throws SQLException,IOException {
        boolean exists;
        try (ResultSet r=connection.getMetaData().getTables(null,"APP","SIMS_SCHEMA",new String[]{"TABLE"})) { exists=r.next(); }
        if (!exists) {
            try (ResultSet r=connection.getMetaData().getTables(null,"APP",null,new String[]{"TABLE"})) {
                if (r.next()) throw new SQLException("现有表不属于本整合版，拒绝自动覆盖");
            }
            String sql;
            try (InputStream in=getClass().getResourceAsStream("/db/schema-v1.sql")) {
                if (in==null) throw new IOException("缺少建表脚本");
                sql=new String(in.readAllBytes(),StandardCharsets.UTF_8);
            }
            connection.setAutoCommit(false);
            try (Statement s=connection.createStatement()) {
                for (String command:sql.split(";")) if (!command.isBlank()) s.executeUpdate(command.strip());
                connection.commit();
            } catch (SQLException ex) { connection.rollback(); throw ex; }
            finally { connection.setAutoCommit(true); }
        }
        int version;
        try (Statement s=connection.createStatement(); ResultSet r=s.executeQuery("SELECT version FROM sims_schema")) {
            if (!r.next()) throw new SQLException("缺少数据结构版本");
            version=r.getInt(1);
            if (r.next() || version<1 || version>3) throw new SQLException("不支持的数据结构版本");
        }
        if (version==1) {
            connection.setAutoCommit(false);
            try (InputStream in=getClass().getResourceAsStream("/db/schema-v2.sql"); Statement s=connection.createStatement()) {
                if (in==null) throw new IOException("缺少版本升级脚本");
                for (String command:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                    if (!command.isBlank()) s.executeUpdate(command.strip());
                connection.commit();
            } catch (SQLException | IOException ex) { connection.rollback(); throw ex; }
            finally { connection.setAutoCommit(true); }
        }
        if (version<=2) {
            connection.setAutoCommit(false);
            try (InputStream in=getClass().getResourceAsStream("/db/schema-v3.sql"); Statement s=connection.createStatement()) {
                if (in==null) throw new IOException("缺少第三版升级脚本");
                for (String command:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                    if (!command.isBlank()) s.executeUpdate(command.strip());
                connection.commit();
            } catch (SQLException | IOException ex) { connection.rollback(); throw ex; }
            finally { connection.setAutoCommit(true); }
        }
        for (String table:List.of("students","courses","grades","enrollments","delete_log","grade_changes","classes","reward_punishments"))
            try (Statement s=connection.createStatement(); ResultSet ignored=s.executeQuery("SELECT * FROM "+table+" WHERE 1=0")) { }
    }
    private void checkOpen() { if (closed) throw new IllegalStateException("数据库已关闭"); }
    private RuntimeException error(SQLException ex) {
        if (ex.getSQLState()!=null && ex.getSQLState().startsWith("23"))
            return new IllegalArgumentException("记录重复、关联不存在或数据违反约束，操作未提交",ex);
        return new PersistenceException("数据库操作失败（SQLState "+ex.getSQLState()+"），操作未成功保存",ex);
    }
    public synchronized <T> List<T> query(String sql,RowReader<T> reader,Object... values) {
        checkOpen();
        try (PreparedStatement ps=connection.prepareStatement(sql)) {
            bind(ps,values);
            try (ResultSet r=ps.executeQuery()) {
                List<T> result=new ArrayList<>(); while (r.next()) result.add(reader.read(r)); return result;
            }
        } catch (SQLException ex) { if (depth>0) rollbackOnly=true; throw error(ex); }
    }
    public int execute(String sql,Object... values) {
        return transaction(()->{
            try (PreparedStatement ps=connection.prepareStatement(sql)) { bind(ps,values); return ps.executeUpdate(); }
            catch (SQLException ex) { throw error(ex); }
        });
    }
    private static void bind(PreparedStatement ps,Object[] values) throws SQLException {
        for (int i=0;i<values.length;i++) ps.setObject(i+1,values[i]);
    }
    public synchronized <T> T transaction(Supplier<T> work) {
        checkOpen();
        if (depth>0) {
            try { return work.get(); } catch (RuntimeException | Error ex) { rollbackOnly=true; throw ex; }
        }
        try { connection.setAutoCommit(false); } catch (SQLException ex) { throw error(ex); }
        depth=1; rollbackOnly=false; Throwable original=null;
        try {
            T result=work.get();
            if (rollbackOnly) throw new IllegalStateException("事务中存在失败操作，所有改动已回滚");
            connection.commit(); return result;
        } catch (SQLException ex) {
            RuntimeException wrapped=error(ex); original=wrapped; rollback(wrapped); throw wrapped;
        } catch (RuntimeException | Error ex) { original=ex; rollback(ex); throw ex; }
        finally {
            depth=0;
            try { connection.setAutoCommit(true); }
            catch (SQLException ex) { if (original!=null) original.addSuppressed(ex); else throw error(ex); }
        }
    }
    private void rollback(Throwable original) { try { connection.rollback(); } catch (SQLException ex) { original.addSuppressed(ex); } }
    public synchronized void close() {
        if (closed) return;
        if (depth>0) throw new IllegalStateException("不能在事务中关闭数据库");
        try { connection.close(); } catch (SQLException ex) { throw error(ex); }
        closed=true;
        try (Connection ignored=DriverManager.getConnection(url+";shutdown=true")) { }
        catch (SQLException ex) { if (!"08006".equals(ex.getSQLState())) throw error(ex); }
    }
}
