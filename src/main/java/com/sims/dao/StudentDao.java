package com.sims.dao;

import com.sims.model.Student;

import java.util.List;
import java.util.Optional;


public interface StudentDao {

    List<Student> findAll();

    Optional<Student> findById(String id);

    void save(Student student);


    boolean update(Student student);

    void delete(String id);

    void saveAll(List<Student> students);
default List<Student> search(String keyword) {
        String key=keyword==null?"":keyword.trim();
        return findAll().stream().filter(s -> key.isEmpty() || s.getId().contains(key)
                || s.getName().contains(key) || s.getMajor().contains(key) || s.getClassName().contains(key)).toList();
    }
}
