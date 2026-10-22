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
    private final DaoFactory factory;

    private final CourseDao courseDao;
    private final GradeDao gradeDao;
    private final EnrollmentDao enrollmentDao;

    public CourseService(DaoFactory factory) {
        this.factory = factory;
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
        return courseDao.filter(semester,category,keyword);
    }

    /** 全部学期编号（去重、按实际学期顺序） */
    public List<String> allSemesters() {
        return getAll().stream()
                .map(Course::getSemester)
                .filter(s -> s != null && !s.isEmpty())
                .distinct()
                .sorted(SemesterRules.CHRONOLOGICAL)
                .collect(Collectors.toList());
    }

    /** 新增课程 */
    public Course addCourse(String courseId, String courseName, String teacher, double credit,
                            CourseCategory category, String college, String schedule, String semester) {
        return factory.transaction(() -> {
        if (courseId == null || courseId.trim().isEmpty()) {
            throw new IllegalArgumentException("课程编号不能为空");
        }
        if (courseName == null || courseName.trim().isEmpty()) {
            throw new IllegalArgumentException("课程名称不能为空");
        }
        if (!Double.isFinite(credit) || credit <= 0) {
            throw new IllegalArgumentException("学分必须大于 0");
        }
        if (category == null) {
            throw new IllegalArgumentException("必须选择课程类别（必修课/选修课）");
        }
        if (courseDao.findById(courseId.trim()).isPresent()) {
            throw new IllegalArgumentException("课程编号 " + courseId.trim() + " 已存在");
        }
        Course c = new Course(courseId.trim(), courseName.trim(), nullToEmpty(teacher), credit, category,
                nullToEmpty(college), nullToEmpty(schedule), SemesterRules.normalize(semester));
        courseDao.save(c);
        return c;
        });
    }

    /** 删除课程（级联删除相关成绩与选课记录） */
    public Course updateCourse(String id,String name,String teacher,double credit,CourseCategory category,
            String college,String schedule,String semester) {
        return factory.transaction(() -> {
            Course old=courseDao.findById(id).orElseThrow(() -> new IllegalArgumentException("课程不存在"));
            if (name==null || name.isBlank()) throw new IllegalArgumentException("课程名称不能为空");
            if (!Double.isFinite(credit) || credit<=0) throw new IllegalArgumentException("学分必须为有限正数");
            if (category==null) throw new IllegalArgumentException("请选择课程类别");
            String term=SemesterRules.normalize(semester);
            var impact=deletionImpact(id);
            if ((impact.grades()>0 || impact.enrollments()>0) &&
                    (Double.compare(old.getCredit(),credit)!=0 || old.getCategory()!=category || !old.getSemester().equals(term)))
                throw new IllegalArgumentException("课程已有关联记录，不能修改学分、类别或学期；可新增独立课程");
            Course updated=new Course(id,name.trim(),nullToEmpty(teacher),credit,category,
                    nullToEmpty(college),nullToEmpty(schedule),term);
            courseDao.save(updated); return updated;
        });
    }

    public com.sims.model.DeletionImpact deletionImpact(String id) {
        return new com.sims.model.DeletionImpact(
                (int)gradeDao.findAll().stream().filter(g -> g.getCourseId().equals(id)).count(),
                (int)enrollmentDao.findAll().stream().filter(e -> e.getCourseId().equals(id)).count());
    }

    public void deleteCourse(String courseId) {
        factory.transaction(() -> {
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
        return null;
        });
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
public List<String> allColleges() {
        return getAll().stream()
                .map(Course::getCollege)
                .filter(s -> s != null && !s.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }
public List<Course> queryByCollegeAndSemester(String college, String semester) {
        return getAll().stream()
                .filter(c -> college == null || college.isEmpty() || college.equals(c.getCollege()))
                .filter(c -> semester == null || semester.isEmpty() || semester.equals(c.getSemester()))
                .collect(Collectors.toList());
    }
}
