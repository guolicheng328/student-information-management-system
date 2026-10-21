package com.sims.service;

import com.sims.dao.CourseDao;
import com.sims.dao.DaoFactory;
import com.sims.dao.EnrollmentDao;
import com.sims.dao.StudentDao;
import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.model.CreditStats;
import com.sims.model.Enrollment;
import com.sims.model.Student;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 学生课程服务：选课登记、已修/未修标记、学分总体统计与安排表数据。
 */
public class EnrollmentService {

    private final EnrollmentDao enrollmentDao;
    private final StudentDao studentDao;
    private final CourseDao courseDao;

    public EnrollmentService(DaoFactory factory) {
        this.enrollmentDao = factory.enrollmentDao();
        this.studentDao = factory.studentDao();
        this.courseDao = factory.courseDao();
    }

    /** 全部选课记录 */
    public List<Enrollment> getAll() {
        return enrollmentDao.findAll();
    }

    /** 某学生的选课记录 */
    public List<Enrollment> getByStudent(String studentId) {
        return getAll().stream()
                .filter(e -> e.getStudentId().equals(studentId))
                .collect(Collectors.toList());
    }

    /** 按学院/专业/班级（学生分组）+ 学期筛选选课记录 */
    public List<Enrollment> queryByGroup(String college, String major, String className, String semester) {
        Set<String> ids = studentDao.findAll().stream()
                .filter(s -> eq(college, s.getCollege()))
                .filter(s -> eq(major, s.getMajor()))
                .filter(s -> eq(className, s.getClassName()))
                .map(Student::getId)
                .collect(Collectors.toSet());
        return getAll().stream()
                .filter(e -> ids.contains(e.getStudentId()))
                .filter(e -> eq(semester, e.getSemester()))
                .collect(Collectors.toList());
    }

    /** 选课登记（默认未修状态） */
    public Enrollment enroll(String studentId, String courseId, String semester) {
        if (studentDao.findById(studentId).isEmpty()) {
            throw new IllegalArgumentException("学号 " + studentId + " 不存在");
        }
        if (courseDao.findById(courseId).isEmpty()) {
            throw new IllegalArgumentException("课程编号 " + courseId + " 不存在");
        }
        if (semester == null || semester.trim().isEmpty()) {
            throw new IllegalArgumentException("学期不能为空");
        }
        if (enrollmentDao.find(studentId, courseId, semester.trim()).isPresent()) {
            throw new IllegalArgumentException("该生已登记此课程，请勿重复登记");
        }
        Enrollment e = new Enrollment(studentId, courseId, semester.trim(), false);
        enrollmentDao.save(e);
        return e;
    }

    /** 标记为已修 / 未修 */
    public void setCompleted(String studentId, String courseId, String semester, boolean completed) {
        Enrollment e = enrollmentDao.find(studentId, courseId, semester)
                .orElseThrow(() -> new IllegalArgumentException("未找到该选课记录，请先登记课程"));
        e.setCompleted(completed);
        enrollmentDao.save(e);
    }

    /** 取消选课记录 */
    public void deleteEnrollment(String studentId, String courseId, String semester) {
        enrollmentDao.delete(studentId, courseId, semester);
    }

    /** 级联删除某学生全部选课记录 */
    public void deleteByStudent(String studentId) {
        getByStudent(studentId).forEach(e -> enrollmentDao.delete(e.getStudentId(), e.getCourseId(), e.getSemester()));
    }

    /**
     * 学分总体统计：已修/未修学分（必修、选修分列）。
     */
    public CreditStats creditStats(String studentId) {
        CreditStats stats = new CreditStats();
        for (Enrollment e : getByStudent(studentId)) {
            Course c = courseDao.findById(e.getCourseId()).orElse(null);
            if (c == null) {
                continue;
            }
            if (c.getCategory() == CourseCategory.COMPULSORY) {
                if (e.isCompleted()) {
                    stats.setCompletedCompulsory(stats.getCompletedCompulsory() + c.getCredit());
                } else {
                    stats.setUncompletedCompulsory(stats.getUncompletedCompulsory() + c.getCredit());
                }
            } else {
                if (e.isCompleted()) {
                    stats.setCompletedElective(stats.getCompletedElective() + c.getCredit());
                } else {
                    stats.setUncompletedElective(stats.getUncompletedElective() + c.getCredit());
                }
            }
        }
        return stats;
    }

    private static boolean eq(String filter, String value) {
        return filter == null || filter.isEmpty() || filter.equals(value);
    }
}
