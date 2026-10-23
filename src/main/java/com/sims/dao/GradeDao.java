package com.sims.dao;

import com.sims.model.Grade;

import java.util.List;
import java.util.Optional;


public interface GradeDao {

    List<Grade> findAll();

    Optional<Grade> find(String studentId, String courseId, String semester);

    void save(Grade grade);


    boolean update(Grade grade);

    void delete(String studentId, String courseId, String semester);

    void saveAll(List<Grade> grades);
default List<Grade> byStudent(String student, String semester) {
        return findAll().stream().filter(g -> g.getStudentId().equals(student))
                .filter(g -> semester==null || semester.equals(g.getSemester())).toList();
    }
}
