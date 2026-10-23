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


    public List<Course> getSemesterSchedule(String semester) {
        if (semester == null || semester.trim().isEmpty()) {
            return getAll();
        }
        return getAll().stream()
                .filter(c -> semester.equals(c.getSemester()))
                .collect(Collectors.toList());
    }


    public List<Course> filter(String semester, CourseCategory category, String keyword) {
        return courseDao.filter(semester,category,keyword);
    }


    public List<String> allSemesters() {
        return getAll().stream()
                .map(Course::getSemester)
                .filter(s -> s != null && !s.isEmpty())
                .distinct()
                .sorted(SemesterRules.CHRONOLOGICAL)
                .collect(Collectors.toList());
    }


    public Course addCourse(String courseId, String courseName, String teacher, double credit,
                            CourseCategory category, String college, String schedule, String semester) {
        return factory.transaction(() -> {
        if (courseId == null || courseId.trim().isEmpty()) {
            throw new IllegalArgumentException("Course ID is required");
        }
        if (courseName == null || courseName.trim().isEmpty()) {
            throw new IllegalArgumentException("Course name is required");
        }
        if (!Double.isFinite(credit) || credit <= 0) {
            throw new IllegalArgumentException("Credits must be greater than 0");
        }
        if (category == null) {
            throw new IllegalArgumentException("Choose a course category (Required / Elective)");
        }
        if (courseDao.findById(courseId.trim()).isPresent()) {
            throw new IllegalArgumentException("Course ID " + courseId.trim() + " already exists");
        }
        Course c = new Course(courseId.trim(), courseName.trim(), nullToEmpty(teacher), credit, category,
                nullToEmpty(college), nullToEmpty(schedule), SemesterRules.normalize(semester));
        courseDao.save(c);
        return c;
        });
    }


    public Course updateCourse(String id,String name,String teacher,double credit,CourseCategory category,
            String college,String schedule,String semester) {
        return factory.transaction(() -> {
            Course old=courseDao.findById(id).orElseThrow(() -> new IllegalArgumentException("Course does not exist"));
            if (name==null || name.isBlank()) throw new IllegalArgumentException("Course name is required");
            if (!Double.isFinite(credit) || credit<=0) throw new IllegalArgumentException("Credits must be a finite positive number");
            if (category==null) throw new IllegalArgumentException("Choose a course category");
            String term=SemesterRules.normalize(semester);
            var impact=deletionImpact(id);
            if ((impact.grades()>0 || impact.enrollments()>0) &&
                    (Double.compare(old.getCredit(),credit)!=0 || old.getCategory()!=category || !old.getSemester().equals(term)))
                throw new IllegalArgumentException("This course has related records; credits, category, and semester cannot be changed. Add a separate course instead");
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
            throw new IllegalArgumentException("Course ID " + courseId + " does not exist");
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
