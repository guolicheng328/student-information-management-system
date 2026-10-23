package com.sims.model;


public class Enrollment {

    private String studentId;
    private String courseId;
    private String semester;
    private boolean completed;

    public Enrollment() {
    }

    public Enrollment(String studentId, String courseId, String semester, boolean completed) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.semester = semester;
        this.completed = completed;
    }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    @Override
    public String toString() {
        return studentId + " " + courseId + " " + semester + " " + (completed ? "Completed" : "Not completed");
    }
}
