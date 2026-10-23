package com.sims.service;

import com.sims.dao.CourseDao;
import com.sims.dao.DaoFactory;
import com.sims.dao.GradeDao;
import com.sims.dao.StudentDao;
import com.sims.model.Course;
import com.sims.model.Grade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import com.sims.model.Student;
import java.util.Map;
import java.util.stream.Collectors;


public class GradeService {
    private final DaoFactory factory;

    private final GradeDao gradeDao;
    private final StudentDao studentDao;
    private final CourseDao courseDao;
    private final GpaPolicy gpaPolicy;

    public GradeService(DaoFactory factory, GpaPolicy gpaPolicy) {
        this.factory = factory;
        this.gradeDao = factory.gradeDao();
        this.studentDao = factory.studentDao();
        this.courseDao = factory.courseDao();
        this.gpaPolicy = gpaPolicy;
    }




    public List<Grade> getAll() {
        return gradeDao.findAll();
    }


    public List<Grade> getByStudent(String studentId) {
        return gradeDao.byStudent(studentId,null);
    }


    public List<Grade> getByStudentAndSemester(String studentId, String semester) {
        return gradeDao.byStudent(studentId,semester);
    }


    public Grade saveGrade(String studentId, String courseId, String semester, double score) {
        return saveWithReason(studentId,courseId,semester,score,"Re-enter grade");
    }

    public Grade correctGrade(String studentId,String courseId,String semester,double score,String reason) {
        return factory.transaction(() -> {
            if (gradeDao.find(studentId,courseId,semester).isEmpty()) throw new IllegalArgumentException("Previous grade does not exist");
            if (reason==null || reason.isBlank() || reason.trim().length()>2048)
                throw new IllegalArgumentException("Enter a correction reason of 1–2048 characters");
            return saveWithReason(studentId,courseId,semester,score,reason.trim());
        });
    }

    public java.util.Optional<Grade> findGrade(String student,String course,String semester) {
        return gradeDao.find(student,course,semester);
    }

    public List<com.sims.model.GradeChange> changes(String studentId) {
        return factory.gradeChangeDao().findAll().stream()
                .filter(c -> studentId==null || studentId.equals(c.studentId())).toList();
    }

    private Grade saveWithReason(String studentId,String courseId,String semester,double score,String reason) {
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
        if (!Double.isFinite(score) || score < 0 || score > 100) {
            throw new IllegalArgumentException("Score must be between 0 and 100");
        }
        String term=SemesterRules.normalize(semester);
        var old=gradeDao.find(studentId,courseId,term);
        if (old.isPresent() && Double.compare(old.get().getScore(),score)!=0)
            factory.gradeChangeDao().add(com.sims.model.GradeChange.now(studentId,courseId,term,old.get().getScore(),score,reason));
        Grade g = new Grade(studentId, courseId, term, score);
        gradeDao.save(g);
        return g;
        });
    }

    public void deleteGrade(String studentId, String courseId, String semester) {
        gradeDao.delete(studentId, courseId, semester);
    }


    public void deleteByStudent(String studentId) {
        List<Grade> grades = getByStudent(studentId);
        grades.forEach(g -> gradeDao.delete(g.getStudentId(), g.getCourseId(), g.getSemester()));
    }




    public double toGradePoint(double score) {
        return gpaPolicy.toGradePoint(score);
    }


    public double creditPoints(String courseId, double score) {
        double credit = courseDao.findById(courseId).map(Course::getCredit).orElse(0.0);
        return toGradePoint(score) * credit;
    }


    public double gpa(String studentId) {
        List<Grade> grades = getByStudent(studentId);
        if (grades.isEmpty()) {
            return 0.0;
        }
        double totalCredit = 0.0;
        double totalCreditPoints = 0.0;
        for (Grade g : grades) {
            double credit = courseDao.findById(g.getCourseId()).map(Course::getCredit).orElse(0.0);
            totalCredit += credit;
            totalCreditPoints += credit * toGradePoint(g.getScore());
        }
        return totalCredit == 0 ? 0.0 : totalCreditPoints / totalCredit;
    }


    public double averageScore(String studentId) {
        List<Grade> grades = getByStudent(studentId);
        if (grades.isEmpty()) {
            return 0.0;
        }
        return grades.stream().mapToDouble(Grade::getScore).average().orElse(0.0);
    }


    public double earnedCredits(String studentId) {
        return getByStudent(studentId).stream()
                .filter(Grade::isPass)
                .mapToDouble(g -> courseDao.findById(g.getCourseId()).map(Course::getCredit).orElse(0.0))
                .sum();
    }




    public List<String> allSemesters() {
        return getAll().stream()
                .map(Grade::getSemester)
                .filter(s -> s != null && !s.isEmpty())
                .distinct()
                .sorted(SemesterRules.CHRONOLOGICAL)
                .collect(Collectors.toList());
    }


    public Map<String, Double> averageBySemester(String studentId) {
        List<Grade> grades = studentId == null ? getAll() : getByStudent(studentId);
        Map<String, List<Grade>> bySemester = groupByTerm(grades);
        Map<String, Double> result = new LinkedHashMap<>();
        bySemester.forEach((term, rows) -> result.put(term,
                rows.stream().mapToDouble(Grade::getScore).average().orElse(0.0)));
        return result;
    }


    public Map<String, Double> gpaBySemester(String studentId) {
        List<Grade> grades = getByStudent(studentId);
        Map<String, List<Grade>> bySemester = groupByTerm(grades);
        Map<String, Double> result = new LinkedHashMap<>();
        bySemester.forEach((term, rows) -> {
                    double credit = 0.0;
                    double points = 0.0;
                    for (Grade g : rows) {
                        double c = courseDao.findById(g.getCourseId()).map(Course::getCredit).orElse(0.0);
                        credit += c;
                        points += c * toGradePoint(g.getScore());
                    }
                    result.put(term, credit == 0 ? 0.0 : points / credit);
                });
        return result;
    }

    /** Merge short and full labels for the same actual term without changing stored records. */
    private static Map<String, List<Grade>> groupByTerm(List<Grade> grades) {
        Map<SemesterRules.Term, List<Grade>> groups = new TreeMap<>();
        Map<SemesterRules.Term, String> labels = new HashMap<>();
        for (Grade grade : grades) {
            SemesterRules.Term term = SemesterRules.parse(grade.getSemester());
            groups.computeIfAbsent(term, ignored -> new ArrayList<>()).add(grade);
            labels.merge(term, grade.getSemester(), SemesterRules::preferredLabel);
        }
        Map<String, List<Grade>> result = new LinkedHashMap<>();
        groups.forEach((term, rows) -> result.put(labels.get(term), rows));
        return result;
    }


    public double overallImprovement(String studentId) {
        Map<String, Double> bySemester = averageBySemester(studentId);
        if (bySemester.size() < 2) {
            return 0.0;
        }
        List<Double> values = new ArrayList<>(bySemester.values());
        return values.get(values.size() - 1) - values.get(0);
    }


    public double semesterComparison(String studentId, String later, String earlier) {
        Map<String, Double> bySemester = averageBySemester(studentId);
        Double l = valueForTerm(bySemester, later);
        Double e = valueForTerm(bySemester, earlier);
        if (l == null || e == null) {
            return 0.0;
        }
        return l - e;
    }
    private static Double valueForTerm(Map<String, Double> averages, String label) {
        if (label == null) return null;
        SemesterRules.Term term;
        try {
            term = SemesterRules.parse(label);
        } catch (IllegalArgumentException ex) {
            return null;
        }
        return averages.entrySet().stream()
                .filter(entry -> SemesterRules.parse(entry.getKey()).equals(term))
                .map(Map.Entry::getValue).findFirst().orElse(null);
    }
public List<Grade> queryByGroup(String college, String major, String className, String semester) {
        Set<String> ids = studentDao.findAll().stream()
                .filter(s -> eq(college, s.getCollege()))
                .filter(s -> eq(major, s.getMajor()))
                .filter(s -> eq(className, s.getClassName()))
                .map(Student::getId)
                .collect(Collectors.toSet());
        return getAll().stream()
                .filter(g -> ids.contains(g.getStudentId()))
                .filter(g -> eq(semester, g.getSemester()))
                .collect(Collectors.toList());
    }
private static boolean eq(String filter, String value) {
        return filter == null || filter.isEmpty() || filter.equals(value);
    }
public Grade updateGrade(String studentId,String courseId,String semester,double score) {
        return correctGrade(studentId,courseId,semester,score,"Edit score (legacy CUI)");
    }
}
