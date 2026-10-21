package com.sims.service;

import com.sims.dao.CourseDao;
import com.sims.dao.DaoFactory;
import com.sims.dao.GradeDao;
import com.sims.dao.StudentDao;
import com.sims.model.Course;
import com.sims.model.Grade;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import com.sims.model.Student;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 成绩管理服务：成绩明细维护、绩点/学分折算、学期均分与涨幅统计。
 */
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

    // ============ 基础维护 ============

    /** 全部成绩记录 */
    public List<Grade> getAll() {
        return gradeDao.findAll();
    }

    /** 某学生的成绩明细 */
    public List<Grade> getByStudent(String studentId) {
        return gradeDao.byStudent(studentId,null);
    }

    /** 某学生某学期的成绩明细 */
    public List<Grade> getByStudentAndSemester(String studentId, String semester) {
        return gradeDao.byStudent(studentId,semester);
    }

    /**
     * 录入/更新成绩（同一学生同一课程同一学期唯一，重复录入即覆盖更新）。
     *
     * @throws IllegalArgumentException 学生/课程不存在、成绩越界、学期为空
     */
    public Grade saveGrade(String studentId, String courseId, String semester, double score) {
        return saveWithReason(studentId,courseId,semester,score,"重新录入成绩");
    }

    public Grade correctGrade(String studentId,String courseId,String semester,double score,String reason) {
        return factory.transaction(() -> {
            if (gradeDao.find(studentId,courseId,semester).isEmpty()) throw new IllegalArgumentException("原成绩不存在");
            if (reason==null || reason.isBlank() || reason.trim().length()>2048)
                throw new IllegalArgumentException("请填写1至2048个字符的更正原因");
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
            throw new IllegalArgumentException("学号 " + studentId + " 不存在");
        }
        if (courseDao.findById(courseId).isEmpty()) {
            throw new IllegalArgumentException("课程编号 " + courseId + " 不存在");
        }
        if (semester == null || semester.trim().isEmpty()) {
            throw new IllegalArgumentException("学期不能为空");
        }
        if (!Double.isFinite(score) || score < 0 || score > 100) {
            throw new IllegalArgumentException("成绩必须在 0-100 之间");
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

    /** 级联删除某学生全部成绩 */
    public void deleteByStudent(String studentId) {
        List<Grade> grades = getByStudent(studentId);
        grades.forEach(g -> gradeDao.delete(g.getStudentId(), g.getCourseId(), g.getSemester()));
    }

    // ============ 绩点 / 学分折算 ============

    /** 百分制 → 绩点 */
    public double toGradePoint(double score) {
        return gpaPolicy.toGradePoint(score);
    }

    /** 单门课程学分绩点 = 绩点 × 学分 */
    public double creditPoints(String courseId, double score) {
        double credit = courseDao.findById(courseId).map(Course::getCredit).orElse(0.0);
        return toGradePoint(score) * credit;
    }

    /**
     * 加权平均绩点 GPA = Σ(学分绩点) / Σ(学分)（仅统计有成绩的课程）。
     */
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

    /** 平均分（算术平均，含不及格） */
    public double averageScore(String studentId) {
        List<Grade> grades = getByStudent(studentId);
        if (grades.isEmpty()) {
            return 0.0;
        }
        return grades.stream().mapToDouble(Grade::getScore).average().orElse(0.0);
    }

    /** 已获得学分（成绩 ≥ 60 的课程学分之和） */
    public double earnedCredits(String studentId) {
        return getByStudent(studentId).stream()
                .filter(Grade::isPass)
                .mapToDouble(g -> courseDao.findById(g.getCourseId()).map(Course::getCredit).orElse(0.0))
                .sum();
    }

    // ============ 统计与图表数据 ============

    /** 全部学期（去重排序） */
    public List<String> allSemesters() {
        return getAll().stream()
                .map(Grade::getSemester)
                .filter(s -> s != null && !s.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /** 各学期平均分；studentId 为 null 时统计全体学生（总体） */
    public Map<String, Double> averageBySemester(String studentId) {
        List<Grade> grades = studentId == null ? getAll() : getByStudent(studentId);
        Map<String, List<Grade>> bySemester = grades.stream()
                .collect(Collectors.groupingBy(Grade::getSemester, LinkedHashMap::new, Collectors.toList()));
        Map<String, Double> result = new LinkedHashMap<>();
        bySemester.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> result.put(e.getKey(),
                        e.getValue().stream().mapToDouble(Grade::getScore).average().orElse(0.0)));
        return result;
    }

    /** 各学期加权 GPA（某学生） */
    public Map<String, Double> gpaBySemester(String studentId) {
        List<Grade> grades = getByStudent(studentId);
        Map<String, List<Grade>> bySemester = grades.stream()
                .collect(Collectors.groupingBy(Grade::getSemester, LinkedHashMap::new, Collectors.toList()));
        Map<String, Double> result = new LinkedHashMap<>();
        bySemester.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> {
                    double credit = 0.0;
                    double points = 0.0;
                    for (Grade g : e.getValue()) {
                        double c = courseDao.findById(g.getCourseId()).map(Course::getCredit).orElse(0.0);
                        credit += c;
                        points += c * toGradePoint(g.getScore());
                    }
                    result.put(e.getKey(), credit == 0 ? 0.0 : points / credit);
                });
        return result;
    }

    /** 成绩总体涨幅：最后一个学期平均分 − 第一个学期平均分（studentId 为 null 表示全体） */
    public double overallImprovement(String studentId) {
        Map<String, Double> bySemester = averageBySemester(studentId);
        if (bySemester.size() < 2) {
            return 0.0;
        }
        List<Double> values = new ArrayList<>(bySemester.values());
        return values.get(values.size() - 1) - values.get(0);
    }

    /** 学期对比：两学期平均分之差（后学期 − 前学期） */
    public double semesterComparison(String studentId, String later, String earlier) {
        Map<String, Double> bySemester = averageBySemester(studentId);
        Double l = bySemester.get(later);
        Double e = bySemester.get(earlier);
        if (l == null || e == null) {
            return 0.0;
        }
        return l - e;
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
        return correctGrade(studentId,courseId,semester,score,"修改成绩（原CUI接口）");
    }
}
