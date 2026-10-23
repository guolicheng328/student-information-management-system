package com.sims.service;

import com.sims.dao.CourseDao;
import com.sims.dao.DaoFactory;
import com.sims.dao.EnrollmentDao;
import com.sims.dao.StudentDao;
import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.model.CreditStats;
import com.sims.model.Enrollment;

import java.util.List;
import java.util.Set;
import com.sims.model.Student;
import java.util.stream.Collectors;


public class EnrollmentService {
    private final DaoFactory factory;

    private final EnrollmentDao enrollmentDao;
    private final StudentDao studentDao;
    private final CourseDao courseDao;

    public EnrollmentService(DaoFactory factory) {
        this.factory = factory;
        this.enrollmentDao = factory.enrollmentDao();
        this.studentDao = factory.studentDao();
        this.courseDao = factory.courseDao();
    }


    public List<Enrollment> getAll() {
        return enrollmentDao.findAll();
    }


    public List<Enrollment> getByStudent(String studentId) {
        return enrollmentDao.byStudent(studentId);
    }


    public Enrollment enroll(String studentId, String courseId, String semester) {
        return factory.transaction(() -> {
        if (studentDao.findById(studentId).isEmpty()) {
            throw new IllegalArgumentException("Student ID " + studentId + " does not exist");
        }
        if (courseDao.findById(courseId).isEmpty()) {
            throw new IllegalArgumentException("Course ID " + courseId + " does not exist");
        }
        if (semester == null || semester.trim().isEmpty()) {
            throw new IllegalArgumentException("Semester is required");
        }
        if (enrollmentDao.find(studentId, courseId, semester.trim()).isPresent()) {
            throw new IllegalArgumentException("Student is already enrolled in this course");
        }
        Enrollment e = new Enrollment(studentId, courseId, SemesterRules.normalize(semester), false);
        enrollmentDao.save(e);
        return e;
        });
    }


    public void setCompleted(String studentId, String courseId, String semester, boolean completed) {
        factory.transaction(() -> {
        Enrollment e = enrollmentDao.find(studentId, courseId, semester)
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found; enroll in the course first"));
        e.setCompleted(completed);
        enrollmentDao.save(e);
        return null;
        });
    }


    public void deleteEnrollment(String studentId, String courseId, String semester) {
        enrollmentDao.delete(studentId, courseId, semester);
    }


    public void deleteByStudent(String studentId) {
        getByStudent(studentId).forEach(e -> enrollmentDao.delete(e.getStudentId(), e.getCourseId(), e.getSemester()));
    }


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
private static boolean eq(String filter, String value) {
        return filter == null || filter.isEmpty() || filter.equals(value);
    }
}
