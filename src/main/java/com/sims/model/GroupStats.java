package com.sims.model;

/**
 * 分组统计结果（用于统计报表与仪表盘）：按专业/班级/学院等维度汇总
 * 学生人数、成绩条数、平均分、加权 GPA、及格率。
 */
public class GroupStats {

    private String name;          // 分组名称（专业名/班级名/学院名）
    private int studentCount;     // 学生人数
    private int gradeCount;       // 成绩条数
    private double averageScore;  // 平均分
    private double averageGpa;    // 加权 GPA
    private double passRate;      // 及格率（0-1）

    public GroupStats() {
    }

    public GroupStats(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getStudentCount() { return studentCount; }
    public void setStudentCount(int v) { this.studentCount = v; }

    public int getGradeCount() { return gradeCount; }
    public void setGradeCount(int v) { this.gradeCount = v; }

    public double getAverageScore() { return averageScore; }
    public void setAverageScore(double v) { this.averageScore = v; }

    public double getAverageGpa() { return averageGpa; }
    public void setAverageGpa(double v) { this.averageGpa = v; }

    public double getPassRate() { return passRate; }
    public void setPassRate(double v) { this.passRate = v; }
}
