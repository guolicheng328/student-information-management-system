package com.sims.model;


public class ClassInfo {

    private String className;
    private String headTeacher;
    private String counselor;
    private String phone;

    public ClassInfo() {
    }

    public ClassInfo(String className, String headTeacher, String counselor, String phone) {
        this.className = className;
        this.headTeacher = headTeacher;
        this.counselor = counselor;
        this.phone = phone;
    }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getHeadTeacher() { return headTeacher; }
    public void setHeadTeacher(String headTeacher) { this.headTeacher = headTeacher; }

    public String getCounselor() { return counselor; }
    public void setCounselor(String counselor) { this.counselor = counselor; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Override
    public String toString() {
        return className + " (homeroom teacher: " + headTeacher + ")";
    }
}
