package com.sims.dao.jdbc;
import com.sims.dao.StudentDao;
import com.sims.model.Student;
import java.sql.*;
import java.util.Optional;
public final class JdbcStudentDao extends AbstractJdbcDao<Student> implements StudentDao {
    public JdbcStudentDao(DerbyDatabase db) { super(db,"students","student_id,student_name,gender,major,class_name,college,phone,enroll_year",1); }
    protected Student read(ResultSet r) throws SQLException { return new Student(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8)); }
    protected Object[] values(Student s) { return new Object[]{s.getId(),s.getName(),s.getGender(),s.getMajor(),s.getClassName(),s.getCollege(),s.getPhone(),s.getEnrollYear()}; }
    public Optional<Student> findById(String id) { return findKey(id); }
    public void delete(String id) { deleteKey(id); }
}
