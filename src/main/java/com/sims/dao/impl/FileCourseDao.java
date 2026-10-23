package com.sims.dao.impl;

import com.sims.dao.CourseDao;
import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.util.CsvUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class FileCourseDao extends AbstractFileDao<Course> implements CourseDao {

    @Override
    protected String fileName() {
        return "courses.csv";
    }

    @Override
    protected String header() {
        return "Course ID|Course name|Teacher|Credits|Category|College|Schedule|Semester";
    }

    @Override
    protected String toLine(Course c) {
        return CsvUtil.join(c.getCourseId(), c.getCourseName(), c.getTeacher(), c.getCredit(),
                c.getCategory() == null ? "" : c.getCategory().getLabel(),
                c.getCollege(), c.getSchedule(), c.getSemester());
    }

    @Override
    protected Course fromLine(List<String> f) {
        String courseId=get(f,0);
        if (courseId.isBlank()) throw new IllegalArgumentException("Course ID is empty");
        Course c = new Course();
        c.setCourseId(courseId);
        c.setCourseName(get(f, 1));
        c.setTeacher(get(f, 2));
        c.setCredit(parseCredit(get(f, 3),courseId));
        c.setCategory(CourseCategory.fromLabel(get(f, 4)));
        c.setCollege(get(f, 5));
        c.setSchedule(get(f, 6));
        c.setSemester(get(f, 7));
        return c;
    }

    private static String get(List<String> f, int i) {
        return i < f.size() ? f.get(i) : "";
    }

    private static double parseCredit(String raw,String courseId) {
        double credit;
        try {
            credit=Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Credits for course "+courseId+": \""+raw+"\" is not a valid number",e);
        }
        if (!Double.isFinite(credit) || credit<=0)
            throw new IllegalArgumentException("Credits for course "+courseId+": \""+raw+"\" must be a finite positive number");
        return credit;
    }

    @Override
    public List<Course> findAll() {
        return loadAll();
    }

    @Override
    public Optional<Course> findById(String courseId) {
        return findAll().stream().filter(c -> c.getCourseId().equals(courseId)).findFirst();
    }

    @Override
    public void save(Course course) {
        List<Course> all = new ArrayList<>(loadAll());
        all.removeIf(c -> c.getCourseId().equals(course.getCourseId()));
        all.add(course);
        saveAll(all);
    }

    @Override
    public boolean update(Course course) {
        List<Course> all = new ArrayList<>(loadAll());
        int idx = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getCourseId().equals(course.getCourseId())) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return false;
        }
        all.set(idx, course);
        saveAll(all);
        return true;
    }

    @Override
    public void delete(String courseId) {
        List<Course> all = new ArrayList<>(loadAll());
        all.removeIf(c -> c.getCourseId().equals(courseId));
        saveAll(all);
    }

    @Override
    public void saveAll(List<Course> courses) {
        super.saveAll(courses);
    }
}
