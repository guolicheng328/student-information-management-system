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


    public List<String> allClassNames() {
        return getAll().stream().map(ClassInfo::getClassName).collect(Collectors.toList());
    }

    public ClassInfo add(String className, String headTeacher, String counselor, String phone) {
        return factory.transaction(() -> {
        if (className == null || className.trim().isEmpty()) {
            throw new IllegalArgumentException("Class name is required");
        }
        if (dao.findByClassName(className.trim()).isPresent()) {
            throw new IllegalArgumentException("Class " + className.trim() + " already exists");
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
                .orElseThrow(() -> new IllegalArgumentException("Class " + className + " does not exist"));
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
            throw new IllegalArgumentException("Class " + className + " does not exist");
        }
        dao.delete(className);

        return null;
        });
    }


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
        for (String value:values) if (value!=null && value.trim().length()>120) throw new IllegalArgumentException("Each field must have at most 120 characters");
    }
}
