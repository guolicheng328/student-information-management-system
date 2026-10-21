package com.sims.dao.jdbc;
import com.sims.dao.StudentDao;
import com.sims.model.Student;
import java.sql.*;
import java.util.Optional;
public final class JdbcStudentDao extends AbstractJdbcDao<Student> implements StudentDao {
    public JdbcStudentDao(DerbyDatabase db) { super(db,"students","student_id,student_name,gender,major,class_name,college,phone,enroll_year,ethnicity,political_status,birth_date,enrollment_status",1); }
    protected Student read(ResultSet r) throws SQLException { Student s=new Student(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8));
        s.setEthnicity(r.getString(9)); s.setPoliticalStatus(r.getString(10)); s.setBirthDate(r.getString(11)); s.setEnrollmentStatus(r.getString(12)); return s; }
    protected Object[] values(Student s) { return new Object[]{s.getId(),s.getName(),s.getGender(),s.getMajor(),s.getClassName(),s.getCollege(),s.getPhone(),s.getEnrollYear(),s.getEthnicity(),s.getPoliticalStatus(),s.getBirthDate(),s.getEnrollmentStatus()}; }
    public Optional<Student> findById(String id) { return findKey(id); }
    public void delete(String id) { deleteKey(id); }
    public java.util.List<Student> search(String keyword) {
        String key=keyword==null?"":keyword.trim();
        return db.query("SELECT student_id,student_name,gender,major,class_name,college,phone,enroll_year,ethnicity,political_status,birth_date,enrollment_status FROM students "
                +"WHERE LOCATE(?,student_id)>0 OR LOCATE(?,student_name)>0 OR LOCATE(?,major)>0 OR LOCATE(?,class_name)>0 ORDER BY student_id",
                this::read,key,key,key,key);
    }
}
