package com.sims.dao;

import com.sims.model.Enrollment;

import java.util.List;
import java.util.Optional;

/**
 * 选课记录数据访问接口（DAO 模式）。
 */
public interface EnrollmentDao {

    List<Enrollment> findAll();

    Optional<Enrollment> find(String studentId, String courseId, String semester);

    void save(Enrollment enrollment);

    void delete(String studentId, String courseId, String semester);

    void saveAll(List<Enrollment> enrollments);
}
