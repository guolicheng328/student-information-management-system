package com.sims.model;


public class Course {

    private String courseId;
    private String courseName;
    private String teacher;
    private double credit;
    private CourseCategory category;
    private String college;
    private String schedule;
    private String semester;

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
