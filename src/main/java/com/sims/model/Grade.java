package com.sims.model;


public class Grade {

    private String studentId;
    private String courseId;
    private String semester;
    private double score;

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
