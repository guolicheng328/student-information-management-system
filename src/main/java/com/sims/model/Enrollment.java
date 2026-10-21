package com.sims.model;

/**
 * 学生选课记录：学生与课程在某一学期的关联，以及该课程是否已修（完成）。
 * 用于“学生课程”模块统计已修/未修学分。
 */
public class Enrollment {

    private String studentId;   // 学号
    private String courseId;    // 课程编号
    private String semester;    // 修读学期
    private boolean completed;  // 是否已修（true=已修，false=未修/在修）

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
        return studentId + " " + courseId + " " + semester + " " + (completed ? "已修" : "未修");
    }
}
