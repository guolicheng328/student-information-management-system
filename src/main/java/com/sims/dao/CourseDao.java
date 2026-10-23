package com.sims.dao;

import com.sims.model.Course;

import java.util.List;
import java.util.Optional;


public interface CourseDao {

    List<Course> findAll();

    Optional<Course> findById(String courseId);

    void save(Course course);


    boolean update(Course course);

    void delete(String courseId);

    void saveAll(List<Course> courses);
default List<Course> filter(String semester, com.sims.model.CourseCategory category, String keyword) {
        String key=keyword==null?"":keyword.trim();
        return findAll().stream().filter(c -> semester==null || semester.isBlank() || semester.equals(c.getSemester()))
                .filter(c -> category==null || category==c.getCategory())
                .filter(c -> key.isEmpty() || c.getCourseId().contains(key) || c.getCourseName().contains(key) || c.getTeacher().contains(key)).toList();
    }
}
