package com.sims.model;


public class Student extends Person {

    private String gender;
    private String major;
    private String className;
    private String college;
    private String phone;
    private String enrollYear;
    private String ethnicity;
    private String politicalStatus;
    private String birthDate;
    private String enrollmentStatus;

    public Student() {
    }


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
        return "Student";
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
