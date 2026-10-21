package com.sims.dao;

import com.sims.model.Student;

import java.util.List;
import java.util.Optional;

/**
 * 学生数据访问接口（DAO 模式）。
 * 通过接口隔离持久化实现，后续可无缝替换为 Derby/JDBC 实现（Project 2）。
 */
public interface StudentDao {

    List<Student> findAll();

    Optional<Student> findById(String id);

    void save(Student student);

    /** 更新已存在学生；返回 false 表示学号不存在（CRUD 的 Update） */
    boolean update(Student student);

    void delete(String id);

    void saveAll(List<Student> students);
default List<Student> search(String keyword) {
        String key=keyword==null?"":keyword.trim();
        return findAll().stream().filter(s -> key.isEmpty() || s.getId().contains(key)
                || s.getName().contains(key) || s.getMajor().contains(key) || s.getClassName().contains(key)).toList();
    }
}
