package com.sims.dao.impl;

import com.sims.dao.ClassInfoDao;
import com.sims.model.ClassInfo;
import com.sims.util.CsvUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 基于文件（CSV）的班级 DAO 实现。
 */
public class FileClassInfoDao extends AbstractFileDao<ClassInfo> implements ClassInfoDao {

    @Override
    protected String fileName() {
        return "classes.csv";
    }

    @Override
    protected String header() {
        return "班级名称|班主任|辅导员|联系电话";
    }

    @Override
    protected String toLine(ClassInfo c) {
        return CsvUtil.join(c.getClassName(), c.getHeadTeacher(), c.getCounselor(), c.getPhone());
    }

    @Override
    protected ClassInfo fromLine(List<String> f) {
        try {
            ClassInfo c = new ClassInfo();
            c.setClassName(get(f, 0));
            c.setHeadTeacher(get(f, 1));
            c.setCounselor(get(f, 2));
            c.setPhone(get(f, 3));
            if (c.getClassName() == null || c.getClassName().isEmpty()) {
                return null;
            }
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    private static String get(List<String> f, int i) {
        return i < f.size() ? f.get(i) : "";
    }

    @Override
    public List<ClassInfo> findAll() {
        return loadAll();
    }

    @Override
    public Optional<ClassInfo> findByClassName(String className) {
        return findAll().stream().filter(c -> c.getClassName().equals(className)).findFirst();
    }

    @Override
    public void save(ClassInfo classInfo) {
        List<ClassInfo> all = new ArrayList<>(loadAll());
        all.removeIf(c -> c.getClassName().equals(classInfo.getClassName()));
        all.add(classInfo);
        saveAll(all);
    }

    @Override
    public boolean update(ClassInfo classInfo) {
        List<ClassInfo> all = new ArrayList<>(loadAll());
        int idx = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getClassName().equals(classInfo.getClassName())) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return false;
        }
        all.set(idx, classInfo);
        saveAll(all);
        return true;
    }

    @Override
    public void delete(String className) {
        List<ClassInfo> all = new ArrayList<>(loadAll());
        all.removeIf(c -> c.getClassName().equals(className));
        saveAll(all);
    }

    @Override
    public void saveAll(List<ClassInfo> list) {
        super.saveAll(list);
    }
}
