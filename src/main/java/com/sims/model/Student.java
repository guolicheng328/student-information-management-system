package com.sims.model;

/**
 * 学生实体 —— 继承 {@link Person}，封装学生基础信息。
 * 新增字段：民族、政治面貌、出生日期、学籍状态（在读/休学/毕业）。
 */
public class Student extends Person {

    private String gender;          // 性别
    private String major;           // 专业
    private String className;       // 班级
    private String college;         // 所属学院
    private String phone;           // 联系方式
    private String enrollYear;      // 入学年份
    private String ethnicity;       // 民族
    private String politicalStatus; // 政治面貌
    private String birthDate;       // 出生日期
    private String enrollmentStatus; // 学籍状态（在读/休学/毕业）

    public Student() {
    }

    /** 兼容旧调用（GUI/测试），新字段默认为空 */
    public Student(String id, String name, String gender, String major,
                   String className, String college, String phone, String enrollYear) {
        this(id, name, gender, "", "", "", major, className, college, phone, enrollYear, "");
    }

    public Student(String id, String name, String gender, String ethnicity, String politicalStatus,
                   String birthDate, String major, String className, String college, String phone,
                   String enrollYear, String enrollmentStatus) {
        super(id, name);
        this.gender = gender;
        this.ethnicity = ethnicity;
        this.politicalStatus = politicalStatus;
        this.birthDate = birthDate;
        this.major = major;
        this.className = className;
        this.college = college;
        this.phone = phone;
        this.enrollYear = enrollYear;
        this.enrollmentStatus = enrollmentStatus;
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

    public String getEthnicity() { return ethnicity; }
    public void setEthnicity(String ethnicity) { this.ethnicity = ethnicity; }

    public String getPoliticalStatus() { return politicalStatus; }
    public void setPoliticalStatus(String politicalStatus) { this.politicalStatus = politicalStatus; }

    public String getBirthDate() { return birthDate; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }

    public String getEnrollmentStatus() { return enrollmentStatus; }
    public void setEnrollmentStatus(String enrollmentStatus) { this.enrollmentStatus = enrollmentStatus; }

    @Override
    public String toString() {
        return name + "(" + id + ")";
    }
}
