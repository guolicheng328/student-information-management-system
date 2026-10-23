package com.sims.dao.jdbc;
import com.sims.dao.GradeDao;
import com.sims.model.Grade;
import java.sql.*;
import java.util.Optional;
public final class JdbcGradeDao extends AbstractJdbcDao<Grade> implements GradeDao {
    public java.util.List<Grade> byStudent(String student,String semester) {
        String sql="SELECT student_id,course_id,semester,score FROM grades WHERE student_id=?";
        return semester==null ? db.query(sql+" ORDER BY semester,course_id",this::read,student)
                : db.query(sql+" AND semester=? ORDER BY course_id",this::read,student,semester);
    }
    public JdbcGradeDao(DerbyDatabase db) { super(db,"grades","student_id,course_id,semester,score",3); }
    protected Grade read(ResultSet r) throws SQLException { return new Grade(r.getString(1),r.getString(2),r.getString(3),r.getDouble(4)); }
    protected Object[] values(Grade g) {
        if (!Double.isFinite(g.getScore()) || g.getScore()<0 || g.getScore()>100) throw new IllegalArgumentException("Score must be between 0 and 100");
        return new Object[]{g.getStudentId(),g.getCourseId(),g.getSemester(),g.getScore()};
    }
    public Optional<Grade> find(String student,String course,String semester) { return findKey(student,course,semester); }
    public void delete(String student,String course,String semester) { deleteKey(student,course,semester); }
}
