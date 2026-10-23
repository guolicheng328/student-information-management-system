package com.sims.dao;

import com.sims.model.Enrollment;

import java.util.List;
import java.util.Optional;


public interface EnrollmentDao {

    List<Enrollment> findAll();

    Optional<Enrollment> find(String studentId, String courseId, String semester);

    void save(Enrollment enrollment);


    boolean update(Enrollment enrollment);

    void delete(String studentId, String courseId, String semester);

    void saveAll(List<Enrollment> enrollments);
default List<Enrollment> byStudent(String student) {
        return findAll().stream().filter(e -> e.getStudentId().equals(student)).toList();
    }
}
