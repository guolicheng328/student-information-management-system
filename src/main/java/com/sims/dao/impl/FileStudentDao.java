package com.sims.dao.impl;

import com.sims.dao.StudentDao;
import com.sims.model.Student;
import com.sims.util.CsvUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class FileStudentDao extends AbstractFileDao<Student> implements StudentDao {

    @Override
    protected String fileName() {
        return "students.csv";
    }

    @Override
    protected String header() {
        return "Student ID|Name|Gender|Major|Class|College|Contact|Admission year|Ethnicity|Political status|Date of birth|Enrollment status";
    }

    @Override
    protected String toLine(Student s) {
        return CsvUtil.join(s.getId(), s.getName(), s.getGender(), s.getMajor(),
                s.getClassName(), s.getCollege(), s.getPhone(), s.getEnrollYear(),
                s.getEthnicity(), s.getPoliticalStatus(), s.getBirthDate(), s.getEnrollmentStatus());
    }

    @Override
    protected Student fromLine(List<String> f) {
        try {
            Student s = new Student();
            s.setId(get(f, 0));
            s.setName(get(f, 1));
            s.setGender(get(f, 2));
            s.setMajor(get(f, 3));
            s.setClassName(get(f, 4));
            s.setCollege(get(f, 5));
            s.setPhone(get(f, 6));
            s.setEnrollYear(get(f, 7));
            s.setEthnicity(get(f, 8));
            s.setPoliticalStatus(get(f, 9));
            s.setBirthDate(get(f, 10));
            s.setEnrollmentStatus(get(f, 11));
            if (s.getId() == null || s.getId().isEmpty()) {
                return null;
            }
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    private static String get(List<String> f, int i) {
        return i < f.size() ? f.get(i) : "";
    }

    @Override
    public List<Student> findAll() {
        return loadAll();
    }

    @Override
    public Optional<Student> findById(String id) {
        return findAll().stream().filter(s -> s.getId().equals(id)).findFirst();
    }

    @Override
    public void save(Student student) {
        List<Student> all = new ArrayList<>(loadAll());
        all.removeIf(s -> s.getId().equals(student.getId()));
        all.add(student);
        saveAll(all);
    }

    @Override
    public boolean update(Student student) {
        List<Student> all = new ArrayList<>(loadAll());
        int idx = indexOfId(all, student.getId());
        if (idx < 0) {
            return false;
        }
        all.set(idx, student);
        saveAll(all);
        return true;
    }

    private static int indexOfId(List<Student> all, String id) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void delete(String id) {
        List<Student> all = new ArrayList<>(loadAll());
        all.removeIf(s -> s.getId().equals(id));
        saveAll(all);
    }

    @Override
    public void saveAll(List<Student> students) {
        super.saveAll(students);
    }
}
