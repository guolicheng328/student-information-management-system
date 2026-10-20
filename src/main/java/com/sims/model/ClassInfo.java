package com.sims.model;

/**
 * 班级实体：班级名称（主键）、班主任、辅导员、联系电话。
 * 用于「班级概览」模块。
 */
public class ClassInfo {

    private String className;   // 班级名称（主键，如"计科2301"）
    private String headTeacher; // 班主任
    private String counselor;   // 辅导员
    private String phone;       // 联系电话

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
        return className + "（班主任：" + headTeacher + "）";
    }
}
