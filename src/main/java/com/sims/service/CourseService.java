package com.sims.service;

import com.sims.dao.CourseDao;
import com.sims.dao.DaoFactory;
import com.sims.dao.EnrollmentDao;
import com.sims.dao.GradeDao;
import com.sims.model.Course;
import com.sims.model.CourseCategory;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 课程管理服务：课程明细维护、学期课表、按学期/类别筛选。
 */
public class CourseService {

    private final CourseDao courseDao;
    private final GradeDao gradeDao;
    private final EnrollmentDao enrollmentDao;

    public CourseService(DaoFactory factory) {
        this.courseDao = factory.courseDao();
        this.gradeDao = factory.gradeDao();
        this.enrollmentDao = factory.enrollmentDao();
    }

    public List<Course> getAll() {
        return courseDao.findAll().stream()
                .sorted(Comparator.comparing(Course::getCourseId))
                .collect(Collectors.toList());
    }

    public Optional<Course> findById(String courseId) {
        return courseDao.findById(courseId);
    }

    /** 学期课表：按学期编号筛选当前学期课程明细 */
    public List<Course> getSemesterSchedule(String semester) {
        if (semester == null || semester.trim().isEmpty()) {
            return getAll();
        }
        return getAll().stream()
                .filter(c -> semester.equals(c.getSemester()))
                .collect(Collectors.toList());
    }

    /** 按学期 + 课程类别筛选 */
    public List<Course> filter(String semester, CourseCategory category, String keyword) {
        return getAll().stream()
                .filter(c -> semester == null || semester.isEmpty() || semester.equals(c.getSemester()))
                .filter(c -> category == null || category == c.getCategory())
                .filter(c -> keyword == null || keyword.trim().isEmpty()
                        || c.getCourseName().contains(keyword.trim())
                        || c.getCourseId().contains(keyword.trim())
                        || c.getTeacher().contains(keyword.trim()))
                .collect(Collectors.toList());
    }

    /** 全部学期编号（去重、按字典序） */
    public List<String> allSemesters() {
        return getAll().stream()
                .map(Course::getSemester)
                .filter(s -> s != null && !s.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /** 全部授课学院（去重排序，供下拉） */
    public List<String> allColleges() {
        return getAll().stream()
                .map(Course::getCollege)
                .filter(s -> s != null && !s.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /** 按授课学院 + 学期筛选课程（空条件表示不过滤） */
    public List<Course> queryByCollegeAndSemester(String college, String semester) {
        return getAll().stream()
                .filter(c -> college == null || college.isEmpty() || college.equals(c.getCollege()))
                .filter(c -> semester == null || semester.isEmpty() || semester.equals(c.getSemester()))
                .collect(Collectors.toList());
    }

    /** 新增课程 */
    public Course addCourse(String courseId, String courseName, String teacher, double credit,
                            CourseCategory category, String college, String schedule, String semester) {
        if (courseId == null || courseId.trim().isEmpty()) {
            throw new IllegalArgumentException("课程编号不能为空");
        }
        if (courseName == null || courseName.trim().isEmpty()) {
            throw new IllegalArgumentException("课程名称不能为空");
        }
        if (credit <= 0) {
            throw new IllegalArgumentException("学分必须大于 0");
        }
        if (category == null) {
            throw new IllegalArgumentException("必须选择课程类别（必修课/选修课）");
        }
        if (courseDao.findById(courseId.trim()).isPresent()) {
            throw new IllegalArgumentException("课程编号 " + courseId.trim() + " 已存在");
        }
        Course c = new Course(courseId.trim(), courseName.trim(), nullToEmpty(teacher), credit, category,
                nullToEmpty(college), nullToEmpty(schedule), nullToEmpty(semester));
        courseDao.save(c);
        return c;
    }

    /** 修改课程信息（课程编号为主键，不可修改；其余字段可编辑） */
    public Course updateCourse(String courseId, String courseName, String teacher, double credit,
                               CourseCategory category, String college, String schedule, String semester) {
        Course existing = courseDao.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("课程编号 " + courseId + " 不存在，无法修改"));
        if (courseName == null || courseName.trim().isEmpty()) {
            throw new IllegalArgumentException("课程名称不能为空");
        }
        if (credit <= 0) {
            throw new IllegalArgumentException("学分必须大于 0");
        }
        if (category == null) {
            throw new IllegalArgumentException("必须选择课程类别（必修课/选修课）");
        }
        existing.setCourseName(courseName.trim());
        existing.setTeacher(nullToEmpty(teacher));
        existing.setCredit(credit);
        existing.setCategory(category);
        existing.setCollege(nullToEmpty(college));
        existing.setSchedule(nullToEmpty(schedule));
        existing.setSemester(nullToEmpty(semester));
        courseDao.update(existing);
        return existing;
    }

    /** 删除课程（级联删除相关成绩与选课记录） */
    public void deleteCourse(String courseId) {
        if (courseDao.findById(courseId).isEmpty()) {
            throw new IllegalArgumentException("课程编号 " + courseId + " 不存在");
        }
        List<com.sims.model.Grade> grades = gradeDao.findAll().stream()
                .filter(g -> g.getCourseId().equals(courseId)).collect(Collectors.toList());
        grades.forEach(g -> gradeDao.delete(g.getStudentId(), g.getCourseId(), g.getSemester()));

        List<com.sims.model.Enrollment> enrollments = enrollmentDao.findAll().stream()
                .filter(e -> e.getCourseId().equals(courseId)).collect(Collectors.toList());
        enrollments.forEach(e -> enrollmentDao.delete(e.getStudentId(), e.getCourseId(), e.getSemester()));

        courseDao.delete(courseId);
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
}
