package com.sims.dao;

import com.sims.model.ClassInfo;

import java.util.List;
import java.util.Optional;


public interface ClassInfoDao {

    List<ClassInfo> findAll();

    Optional<ClassInfo> findByClassName(String className);

    void save(ClassInfo classInfo);


    boolean update(ClassInfo classInfo);

    void delete(String className);

    void saveAll(List<ClassInfo> list);
}
