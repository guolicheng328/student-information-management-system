package com.sims.dao.jdbc;

import java.util.*;

/** Template Method: preserves save/upsert and replacement semantics of the original File DAOs. */
public abstract class AbstractJdbcDao<T> {
    protected final DerbyDatabase db;
    private final String table;
    private final List<String> columns;
    private final int keyCount;
    protected AbstractJdbcDao(DerbyDatabase db,String table,String columns,int keyCount) {
        this.db=db; this.table=table; this.columns=List.of(columns.split(",")); this.keyCount=keyCount;
    }
    protected abstract T read(java.sql.ResultSet row) throws java.sql.SQLException;
    protected abstract Object[] values(T value);
    public List<T> findAll() { return db.query(select()+" ORDER BY "+String.join(",",columns.subList(0,keyCount)),this::read); }
    protected Optional<T> findKey(Object... keys) { return db.query(select()+" WHERE "+where(),this::read,keys).stream().findFirst(); }
    private String select() { return "SELECT "+String.join(",",columns)+" FROM "+table; }
    private String where() { return String.join(" AND ",columns.subList(0,keyCount).stream().map(c->c+" = ?").toList()); }
    public void save(T entity) {
        db.transaction(()->{
            Object[] row=values(entity), keys=Arrays.copyOf(row,keyCount);
            if (findKey(keys).isPresent()) {
                Object[] update=new Object[row.length];
                System.arraycopy(row,keyCount,update,0,row.length-keyCount);
                System.arraycopy(keys,0,update,row.length-keyCount,keyCount);
                String assignments=String.join(",",columns.subList(keyCount,columns.size()).stream().map(c->c+" = ?").toList());
                db.execute("UPDATE "+table+" SET "+assignments+" WHERE "+where(),update);
            } else {
                String slots=String.join(",",Collections.nCopies(row.length,"?"));
                db.execute("INSERT INTO "+table+" ("+String.join(",",columns)+") VALUES ("+slots+")",row);
            }
            return null;
        });
    }
    /** Update-only contract inherited from Project 1: never inserts a missing record. */
    public boolean update(T entity) {
        return db.transaction(() -> {
            Object[] row=values(entity), keys=Arrays.copyOf(row,keyCount);
            if (findKey(keys).isEmpty()) return false;
            save(entity);
            return true;
        });
    }
    protected void deleteKey(Object... keys) { db.execute("DELETE FROM "+table+" WHERE "+where(),keys); }
    public void saveAll(List<T> rows) {
        db.transaction(()->{
            List<T> old=findAll();
            Set<List<Object>> retained=new HashSet<>();
            for (T row:rows) {
                List<Object> key=Arrays.asList(Arrays.copyOf(values(row),keyCount));
                if (!retained.add(key)) throw new IllegalArgumentException("Batch data contains a duplicate primary key");
                save(row);
            }
            // Keep referenced keys in place; delete only records absent from the replacement list.
            for (T row:old) {
                Object[] key=Arrays.copyOf(values(row),keyCount);
                if (!retained.contains(Arrays.asList(key))) deleteKey(key);
            }
            return null;
        });
    }
}
