package com.sims.dao.jdbc;
import com.sims.dao.DeleteLogDao;
import com.sims.model.DeleteRecord;
import java.util.List;
/** Audit rows intentionally have no FK to a student's deleted record. */
public final class JdbcDeleteLogDao implements DeleteLogDao {
    private final DerbyDatabase db;
    public JdbcDeleteLogDao(DerbyDatabase db) { this.db=db; }
    public List<DeleteRecord> findAll() {
        return db.query("SELECT student_id,student_name,reason,deleted_at FROM delete_log ORDER BY audit_id",r->{
            DeleteRecord record=new DeleteRecord(); record.setStudentId(r.getString(1)); record.setStudentName(r.getString(2));
            record.setReason(r.getString(3)); record.setTime(r.getString(4)); return record;
        });
    }
    public void add(DeleteRecord record) {
        db.execute("INSERT INTO delete_log (student_id,student_name,reason,deleted_at) VALUES (?,?,?,?)",record.getStudentId(),record.getStudentName(),record.getReason(),record.getTime());
    }
}
