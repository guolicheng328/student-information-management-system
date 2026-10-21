package com.sims.service;

import com.sims.dao.ClassInfoDao;
import com.sims.dao.DaoFactory;
import com.sims.dao.StudentDao;
import com.sims.model.ClassInfo;
import com.sims.model.Student;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 班级服务：班级（班主任/辅导员/联系电话）的增删改查，以及班级学生名单。
 */
public class ClassInfoService {

    private final ClassInfoDao dao;
    private final DaoFactory factory;
    private final StudentDao studentDao;

    public ClassInfoService(DaoFactory factory) {
        this.factory=factory;
        this.dao = factory.classInfoDao();
        this.studentDao = factory.studentDao();
    }

    public List<ClassInfo> getAll() {
        return dao.findAll().stream()
                .sorted(Comparator.comparing(ClassInfo::getClassName))
                .collect(Collectors.toList());
    }

    public Optional<ClassInfo> findByClassName(String className) {
        return dao.findByClassName(className);
    }

    /** 全部班级名称（下拉选项） */
    public List<String> allClassNames() {
        return getAll().stream().map(ClassInfo::getClassName).collect(Collectors.toList());
    }

    public ClassInfo add(String className, String headTeacher, String counselor, String phone) {
        return factory.transaction(() -> {
        if (className == null || className.trim().isEmpty()) {
            throw new IllegalArgumentException("班级名称不能为空");
        }
        if (dao.findByClassName(className.trim()).isPresent()) {
            throw new IllegalArgumentException("班级 " + className.trim() + " 已存在");
        }
        validateFields(className,headTeacher,counselor,phone);
        ClassInfo c = new ClassInfo(className.trim(), nullToEmpty(headTeacher),
                nullToEmpty(counselor), nullToEmpty(phone));
        dao.save(c);
        return c;
    
        });
    }

    public ClassInfo update(String className, String headTeacher, String counselor, String phone) {
        return factory.transaction(() -> {
        ClassInfo c = dao.findByClassName(className)
                .orElseThrow(() -> new IllegalArgumentException("班级 " + className + " 不存在"));
        validateFields(className,headTeacher,counselor,phone);
        c.setHeadTeacher(nullToEmpty(headTeacher));
        c.setCounselor(nullToEmpty(counselor));
        c.setPhone(nullToEmpty(phone));
        dao.update(c);
        return c;
    
        });
    }

    public void delete(String className) {
        factory.transaction(() -> {
        if (dao.findByClassName(className).isEmpty()) {
            throw new IllegalArgumentException("班级 " + className + " 不存在");
        }
        dao.delete(className);
    
        return null;
        });
    }

    /** 某班级的学生名单（按学号排序） */
    public List<Student> roster(String className) {
        return studentDao.findAll().stream()
                .filter(s -> className.equals(s.getClassName()))
                .sorted(Comparator.comparing(Student::getId))
                .collect(Collectors.toList());
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
    private static void validateFields(String... values) {
        for (String value:values) if (value!=null && value.trim().length()>120) throw new IllegalArgumentException("每个字段最多120个字符");
    }
}
