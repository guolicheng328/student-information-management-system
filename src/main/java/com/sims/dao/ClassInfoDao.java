package com.sims.dao;

import com.sims.model.ClassInfo;

import java.util.List;
import java.util.Optional;

/**
 * 班级数据访问接口（DAO 模式）。
 */
public interface ClassInfoDao {

    List<ClassInfo> findAll();

    Optional<ClassInfo> findByClassName(String className);

    void save(ClassInfo classInfo);

    /** 更新已存在班级；返回 false 表示班级名称不存在 */
    boolean update(ClassInfo classInfo);

    void delete(String className);

    void saveAll(List<ClassInfo> list);
}
