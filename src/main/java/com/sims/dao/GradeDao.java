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

    /** 更新已存在成绩记录；返回 false 表示记录不存在（CRUD 的 Update，用于“修改成绩”） */
    boolean update(Grade grade);

    void delete(String studentId, String courseId, String semester);

    void saveAll(List<Grade> grades);
default List<Grade> byStudent(String student, String semester) {
        return findAll().stream().filter(g -> g.getStudentId().equals(student))
                .filter(g -> semester==null || semester.equals(g.getSemester())).toList();
    }
}
