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

    /** 更新已存在选课记录；返回 false 表示记录不存在（CRUD 的 Update） */
    boolean update(Enrollment enrollment);

    void delete(String studentId, String courseId, String semester);

    void saveAll(List<Enrollment> enrollments);
default List<Enrollment> byStudent(String student) {
        return findAll().stream().filter(e -> e.getStudentId().equals(student)).toList();
    }
}
