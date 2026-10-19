package com.sims.model;

/**
 * 学生实体 —— 继承 {@link Person}，封装学生基础信息。
 */
public class Student extends Person {

    private String gender;      // 性别
    private String major;       // 专业
    private String className;   // 班级
    private String college;     // 所属学院
    private String phone;       // 联系方式
    private String enrollYear;  // 入学年份

    public Student() {
    }

    public Student(String id, String name, String gender, String major,
                   String className, String college, String phone, String enrollYear) {
        super(id, name);
        this.gender = gender;
        this.major = major;
        this.className = className;
        this.college = college;
        this.phone = phone;
        this.enrollYear = enrollYear;
    }

    @Override
    public String getRole() {
        return "学生";
    }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getCollege() { return college; }
    public void setCollege(String college) { this.college = college; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEnrollYear() { return enrollYear; }
    public void setEnrollYear(String enrollYear) { this.enrollYear = enrollYear; }

    @Override
    public String toString() {
        return name + "(" + id + ")";
    }
}
