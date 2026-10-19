package com.sims.model;

/**
 * 成绩记录：某学生某学期某课程的百分制成绩。
 * 绩点与学分绩点折算规则集中在 {@link com.sims.service.GpaPolicy}，本实体仅承载原始数据。
 */
public class Grade {

    private String studentId;   // 学号
    private String courseId;    // 课程编号
    private String semester;    // 学期
    private double score;       // 百分制成绩（0-100）

    public Grade() {
    }

    public Grade(String studentId, String courseId, String semester, double score) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.semester = semester;
        this.score = score;
    }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public boolean isPass() {
        return score >= 60;
    }

    @Override
    public String toString() {
        return studentId + " " + courseId + " " + semester + " " + score;
    }
}
