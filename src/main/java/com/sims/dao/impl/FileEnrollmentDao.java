package com.sims.dao.impl;

import com.sims.dao.EnrollmentDao;
import com.sims.model.Enrollment;
import com.sims.util.CsvUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 基于文件（CSV）的选课记录 DAO 实现。
 */
public class FileEnrollmentDao extends AbstractFileDao<Enrollment> implements EnrollmentDao {

    @Override
    protected String fileName() {
        return "enrollments.csv";
    }

    @Override
    protected String header() {
        return "学号|课程编号|学期|是否已修";
    }

    @Override
    protected String toLine(Enrollment e) {
        return CsvUtil.join(e.getStudentId(), e.getCourseId(), e.getSemester(), e.isCompleted() ? "1" : "0");
    }

    @Override
    protected Enrollment fromLine(List<String> f) {
        try {
            Enrollment e = new Enrollment();
            e.setStudentId(get(f, 0));
            e.setCourseId(get(f, 1));
            e.setSemester(get(f, 2));
            e.setCompleted("1".equals(get(f, 3)));
            if (e.getStudentId().isEmpty() || e.getCourseId().isEmpty()) {
                return null;
            }
            return e;
        } catch (Exception ex) {
            return null;
        }
    }

    private static String get(List<String> f, int i) {
        return i < f.size() ? f.get(i) : "";
    }

    @Override
    public List<Enrollment> findAll() {
        return loadAll();
    }

    @Override
    public Optional<Enrollment> find(String studentId, String courseId, String semester) {
        return findAll().stream()
                .filter(e -> e.getStudentId().equals(studentId)
                        && e.getCourseId().equals(courseId)
                        && e.getSemester().equals(semester))
                .findFirst();
    }

    @Override
    public void save(Enrollment enrollment) {
        List<Enrollment> all = new ArrayList<>(loadAll());
        all.removeIf(e -> e.getStudentId().equals(enrollment.getStudentId())
                && e.getCourseId().equals(enrollment.getCourseId())
                && e.getSemester().equals(enrollment.getSemester()));
        all.add(enrollment);
        saveAll(all);
    }

    @Override
    public boolean update(Enrollment enrollment) {
        List<Enrollment> all = new ArrayList<>(loadAll());
        int idx = -1;
        for (int i = 0; i < all.size(); i++) {
            Enrollment e = all.get(i);
            if (e.getStudentId().equals(enrollment.getStudentId())
                    && e.getCourseId().equals(enrollment.getCourseId())
                    && e.getSemester().equals(enrollment.getSemester())) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return false;
        }
        all.set(idx, enrollment);
        saveAll(all);
        return true;
    }

    @Override
    public void delete(String studentId, String courseId, String semester) {
        List<Enrollment> all = new ArrayList<>(loadAll());
        all.removeIf(e -> e.getStudentId().equals(studentId)
                && e.getCourseId().equals(courseId)
                && e.getSemester().equals(semester));
        saveAll(all);
    }

    @Override
    public void saveAll(List<Enrollment> enrollments) {
        super.saveAll(enrollments);
    }
}
