package com.sims.dao.jdbc;
import com.sims.dao.EnrollmentDao;
import com.sims.model.Enrollment;
import java.sql.*;
import java.util.Optional;
public final class JdbcEnrollmentDao extends AbstractJdbcDao<Enrollment> implements EnrollmentDao {
    public JdbcEnrollmentDao(DerbyDatabase db) { super(db,"enrollments","student_id,course_id,semester,completed",3); }
    protected Enrollment read(ResultSet r) throws SQLException { return new Enrollment(r.getString(1),r.getString(2),r.getString(3),r.getBoolean(4)); }
    protected Object[] values(Enrollment e) { return new Object[]{e.getStudentId(),e.getCourseId(),e.getSemester(),e.isCompleted()}; }
    public Optional<Enrollment> find(String student,String course,String semester) { return findKey(student,course,semester); }
    public void delete(String student,String course,String semester) { deleteKey(student,course,semester); }
    public java.util.List<Enrollment> byStudent(String student) {
        return db.query("SELECT student_id,course_id,semester,completed FROM enrollments WHERE student_id=? ORDER BY semester,course_id",this::read,student);
    }
}
