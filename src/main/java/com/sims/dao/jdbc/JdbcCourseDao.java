package com.sims.dao.jdbc;
import com.sims.dao.CourseDao;
import com.sims.model.*;
import java.sql.*;
import java.util.Optional;
public final class JdbcCourseDao extends AbstractJdbcDao<Course> implements CourseDao {
    public JdbcCourseDao(DerbyDatabase db) { super(db,"courses","course_id,course_name,teacher,credit,category,college,schedule_text,semester",1); }
    protected Course read(ResultSet r) throws SQLException { return new Course(r.getString(1),r.getString(2),r.getString(3),r.getDouble(4),CourseCategory.valueOf(r.getString(5)),r.getString(6),r.getString(7),r.getString(8)); }
    protected Object[] values(Course c) {
        if (!Double.isFinite(c.getCredit()) || c.getCredit()<=0) throw new IllegalArgumentException("Credits must be a finite positive number");
        if (c.getCategory()==null) throw new IllegalArgumentException("Course category is required");
        return new Object[]{c.getCourseId(),c.getCourseName(),c.getTeacher(),c.getCredit(),c.getCategory().name(),c.getCollege(),c.getSchedule(),c.getSemester()};
    }
    public Optional<Course> findById(String id) { return findKey(id); }
    public void delete(String id) { deleteKey(id); }
    public java.util.List<Course> filter(String semester,CourseCategory category,String keyword) {
        String term=semester==null?"":semester, type=category==null?"":category.name(), key=keyword==null?"":keyword.trim();
        return db.query("SELECT course_id,course_name,teacher,credit,category,college,schedule_text,semester FROM courses "
                +"WHERE (?='' OR semester=?) AND (?='' OR category=?) AND (LOCATE(?,course_id)>0 OR LOCATE(?,course_name)>0 OR LOCATE(?,teacher)>0) ORDER BY course_id",
                this::read,term,term,type,type,key,key,key);
    }
}
