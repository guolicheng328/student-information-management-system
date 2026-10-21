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

    /** 更新已存在课程；返回 false 表示课程编号不存在（CRUD 的 Update） */
    boolean update(Course course);

    void delete(String courseId);

    void saveAll(List<Course> courses);
}
