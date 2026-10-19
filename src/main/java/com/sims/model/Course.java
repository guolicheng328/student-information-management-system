package com.sims.model;

/**
 * 课程实体：课程名称、授课老师、学分、上课日期、课程类别、授课学院、开课学期。
 */
public class Course {

    private String courseId;      // 课程编号
    private String courseName;    // 课程名称
    private String teacher;       // 授课老师
    private double credit;        // 学分
    private CourseCategory category; // 课程类别（必修课/选修课）
    private String college;       // 授课学院
    private String schedule;      // 上课日期/节次，如 "周一 1-2节"
    private String semester;      // 开课学期，如 "2025-2026-1"

    public Course() {
    }

    public Course(String courseId, String courseName, String teacher, double credit,
                  CourseCategory category, String college, String schedule, String semester) {
        this.courseId = courseId;
        this.courseName = courseName;
        this.teacher = teacher;
        this.credit = credit;
        this.category = category;
        this.college = college;
        this.schedule = schedule;
        this.semester = semester;
    }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getTeacher() { return teacher; }
    public void setTeacher(String teacher) { this.teacher = teacher; }

    public double getCredit() { return credit; }
    public void setCredit(double credit) { this.credit = credit; }

    public CourseCategory getCategory() { return category; }
    public void setCategory(CourseCategory category) { this.category = category; }

    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = college; }

    public String getSchedule() { return schedule; }
    public void setSchedule(String schedule) { this.schedule = schedule; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public boolean isCompulsory() {
        return category == CourseCategory.COMPULSORY;
    }

    @Override
    public String toString() {
        return courseName + "(" + courseId + ")";
    }
}
