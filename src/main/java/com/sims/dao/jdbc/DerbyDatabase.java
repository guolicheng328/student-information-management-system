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
        if (path.toString().contains(";")) throw new IllegalArgumentException("Database path must not contain a semicolon");
        url="jdbc:derby:"+path;
        Connection opened=null;
        try {
            Files.createDirectories(path.getParent());
            opened=DriverManager.getConnection(url+";create=true"); connection=opened;
            connection.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE); initialize();
        } catch (SQLException | IOException | RuntimeException ex) {
            if (opened!=null) try { if (!opened.getAutoCommit()) opened.rollback(); opened.close(); }
            catch (SQLException close) { ex.addSuppressed(close); }
            throw new PersistenceException("Could not open the database; check path permissions, version, or another process using it",ex);
        }
    }
    private void initialize() throws SQLException,IOException {
        boolean exists;
        try (ResultSet r=connection.getMetaData().getTables(null,"APP","SIMS_SCHEMA",new String[]{"TABLE"})) { exists=r.next(); }
        if (!exists) {
            try (ResultSet r=connection.getMetaData().getTables(null,"APP",null,new String[]{"TABLE"})) {
                if (r.next()) throw new SQLException("Existing tables do not belong to this version; automatic overwrite refused");
            }
            String sql;
            try (InputStream in=getClass().getResourceAsStream("/db/schema-v1.sql")) {
                if (in==null) throw new IOException("Missing schema creation script");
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
            if (!r.next()) throw new SQLException("Missing schema version");
            version=r.getInt(1);
            if (r.next() || version<1 || version>4) throw new SQLException("Unsupported schema version");
        }
        if (version==1) {
            connection.setAutoCommit(false);
            try (InputStream in=getClass().getResourceAsStream("/db/schema-v2.sql"); Statement s=connection.createStatement()) {
                if (in==null) throw new IOException("Missing migration script");
                for (String command:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                    if (!command.isBlank()) s.executeUpdate(command.strip());
                connection.commit();
            } catch (SQLException | IOException ex) { connection.rollback(); throw ex; }
            finally { connection.setAutoCommit(true); }
        }
        if (version<=2) {
            connection.setAutoCommit(false);
            try (InputStream in=getClass().getResourceAsStream("/db/schema-v3.sql"); Statement s=connection.createStatement()) {
                if (in==null) throw new IOException("Missing version 3 migration script");
                for (String command:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                    if (!command.isBlank()) s.executeUpdate(command.strip());
                connection.commit();
            } catch (SQLException | IOException ex) { connection.rollback(); throw ex; }
            finally { connection.setAutoCommit(true); }
        }
        if (version<=3) {
            connection.setAutoCommit(false);
            try (InputStream in=getClass().getResourceAsStream("/db/schema-v4.sql"); Statement s=connection.createStatement()) {
                if (in==null) throw new IOException("Missing version 4 migration script");
                for (String command:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";")) {
                    if (command.isBlank()) continue;
                    if (command.strip().startsWith("ALTER TABLE reward_punishments ADD CONSTRAINT"))
                        translateLegacyRewardTypes();
                    s.executeUpdate(command.strip());
                }
                connection.commit();
            } catch (SQLException | IOException ex) { connection.rollback(); throw ex; }
            finally { connection.setAutoCommit(true); }
        }
        for (String table:List.of("students","courses","grades","enrollments","delete_log","grade_changes","classes","reward_punishments"))
            try (Statement s=connection.createStatement(); ResultSet ignored=s.executeQuery("SELECT * FROM "+table+" WHERE 1=0")) { }
    }
    private void translateLegacyRewardTypes() throws SQLException {
        String[][] values = {
                {"Disciplinary action", "\u5904\u5206"},
                {"Scholarship", "\u5956\u5b66\u91d1"},
                {"Competition award", "\u7ade\u8d5b\u83b7\u5956"}
        };
        try (PreparedStatement statement=connection.prepareStatement(
                "UPDATE reward_punishments SET record_type=? WHERE record_type=?")) {
            for (String[] pair:values) {
                statement.setString(1,pair[0]);
                statement.setString(2,pair[1]);
                statement.executeUpdate();
            }
        }
        List<String[]> amounts=new ArrayList<>();
        try (Statement statement=connection.createStatement();
             ResultSet rows=statement.executeQuery("SELECT record_id,record_type,amount FROM reward_punishments")) {
            while (rows.next()) {
                String type=rows.getString(2),amount=rows.getString(3);
                String oldUnit="Scholarship".equals(type)?"\u5143":
                        "Competition award".equals(type)?"\u5b66\u5206":"";
                if (!oldUnit.isEmpty() && amount.endsWith(oldUnit))
                    amounts.add(new String[]{rows.getString(1),amount.substring(0,amount.length()-oldUnit.length()).trim()
                            +(oldUnit.equals("\u5143")?" CNY":" credits")});
            }
        }
        try (PreparedStatement update=connection.prepareStatement("UPDATE reward_punishments SET amount=? WHERE record_id=?")) {
            for (String[] amount:amounts) {
                update.setString(1,amount[1]);
                update.setString(2,amount[0]);
                update.executeUpdate();
            }
        }
    }
    private void checkOpen() { if (closed) throw new IllegalStateException("Database is closed"); }
    private RuntimeException error(SQLException ex) {
        if (ex.getSQLState()!=null && ex.getSQLState().startsWith("23"))
            return new IllegalArgumentException("Duplicate record, missing relation, or constraint violation; operation not committed",ex);
        return new PersistenceException("Database operation failed (SQLState "+ex.getSQLState()+"); changes were not saved",ex);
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
            if (rollbackOnly) throw new IllegalStateException("A transaction operation failed; all changes were rolled back");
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
        if (depth>0) throw new IllegalStateException("Cannot close the database during a transaction");
        try { connection.close(); } catch (SQLException ex) { throw error(ex); }
        closed=true;
        try (Connection ignored=DriverManager.getConnection(url+";shutdown=true")) { }
        catch (SQLException ex) { if (!"08006".equals(ex.getSQLState())) throw error(ex); }
    }
}
