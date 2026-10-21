package com.sims.dao.impl;

import com.sims.dao.GradeDao;
import com.sims.model.Grade;
import com.sims.util.CsvUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 基于文件（CSV）的成绩 DAO 实现。
 */
public class FileGradeDao extends AbstractFileDao<Grade> implements GradeDao {

    @Override
    protected String fileName() {
        return "grades.csv";
    }

    @Override
    protected String header() {
        return "学号|课程编号|学期|成绩";
    }

    @Override
    protected String toLine(Grade g) {
        return CsvUtil.join(g.getStudentId(), g.getCourseId(), g.getSemester(), g.getScore());
    }

    @Override
    protected Grade fromLine(List<String> f) {
        try {
            Grade g = new Grade();
            g.setStudentId(get(f, 0));
            g.setCourseId(get(f, 1));
            g.setSemester(get(f, 2));
            g.setScore(Double.parseDouble(get(f, 3)));
            if (g.getStudentId().isEmpty() || g.getCourseId().isEmpty()) {
                return null;
            }
            return g;
        } catch (Exception e) {
            return null;
        }
    }

    private static String get(List<String> f, int i) {
        return i < f.size() ? f.get(i) : "";
    }

    @Override
    public List<Grade> findAll() {
        return loadAll();
    }

    @Override
    public Optional<Grade> find(String studentId, String courseId, String semester) {
        return findAll().stream()
                .filter(g -> g.getStudentId().equals(studentId)
                        && g.getCourseId().equals(courseId)
                        && g.getSemester().equals(semester))
                .findFirst();
    }

    @Override
    public void save(Grade grade) {
        List<Grade> all = new ArrayList<>(loadAll());
        all.removeIf(g -> g.getStudentId().equals(grade.getStudentId())
                && g.getCourseId().equals(grade.getCourseId())
                && g.getSemester().equals(grade.getSemester()));
        all.add(grade);
        saveAll(all);
    }

    @Override
    public boolean update(Grade grade) {
        List<Grade> all = new ArrayList<>(loadAll());
        int idx = -1;
        for (int i = 0; i < all.size(); i++) {
            Grade g = all.get(i);
            if (g.getStudentId().equals(grade.getStudentId())
                    && g.getCourseId().equals(grade.getCourseId())
                    && g.getSemester().equals(grade.getSemester())) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return false;
        }
        all.set(idx, grade);
        saveAll(all);
        return true;
    }

    @Override
    public void delete(String studentId, String courseId, String semester) {
        List<Grade> all = new ArrayList<>(loadAll());
        all.removeIf(g -> g.getStudentId().equals(studentId)
                && g.getCourseId().equals(courseId)
                && g.getSemester().equals(semester));
        saveAll(all);
    }

    @Override
    public void saveAll(List<Grade> grades) {
        super.saveAll(grades);
    }
}
