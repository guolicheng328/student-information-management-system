package com.sims.model;


public class GroupStats {

    private String name;
    private int studentCount;
    private int gradeCount;
    private double averageScore;
    private double averageGpa;
    private double passRate;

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
