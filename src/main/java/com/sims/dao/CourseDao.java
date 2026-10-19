package com.sims.dao;

import com.sims.model.Course;

import java.util.List;
import java.util.Optional;

/**
 * 课程数据访问接口（DAO 模式）。
 */
public interface CourseDao {

    List<Course> findAll();

    Optional<Course> findById(String courseId);

    void save(Course course);

    void delete(String courseId);

    void saveAll(List<Course> courses);
}
