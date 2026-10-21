package com.sims.dao.jdbc;
import com.sims.dao.GradeChangeDao;
import com.sims.model.GradeChange;
import java.util.List;

public final class JdbcGradeChangeDao implements GradeChangeDao {
    private final DerbyDatabase db;
    public JdbcGradeChangeDao(DerbyDatabase db) { this.db=db; }
    public List<GradeChange> findAll() {
        return db.query("SELECT student_id,course_id,semester,old_score,new_score,reason,changed_at FROM grade_changes ORDER BY change_id",
                r -> new GradeChange(r.getString(1),r.getString(2),r.getString(3),r.getDouble(4),r.getDouble(5),r.getString(6),r.getString(7)));
    }
    public void add(GradeChange c) {
        db.execute("INSERT INTO grade_changes(student_id,course_id,semester,old_score,new_score,reason,changed_at) VALUES(?,?,?,?,?,?,?)",
                c.studentId(),c.courseId(),c.semester(),c.oldScore(),c.newScore(),c.reason(),c.changedAt());
    }
}
