package com.sims.dao;

import com.sims.model.Grade;

import java.util.List;
import java.util.Optional;

/**
 * 成绩数据访问接口（DAO 模式）。
 */
public interface GradeDao {

    List<Grade> findAll();

    Optional<Grade> find(String studentId, String courseId, String semester);

    void save(Grade grade);

    void delete(String studentId, String courseId, String semester);

    void saveAll(List<Grade> grades);
}
