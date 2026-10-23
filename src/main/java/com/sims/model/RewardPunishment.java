package com.sims.model;


public class RewardPunishment {

    public static final String TYPE_PUNISHMENT = "Disciplinary action";
    public static final String TYPE_SCHOLARSHIP = "Scholarship";
    public static final String TYPE_COMPETITION = "Competition award";

    private String id;
    private String studentId;
    private String type;
    private String title;
    private String level;
    private String amount;
    private String academicYear;
    private String date;
    private String note;

    public RewardPunishment() {
    }

    public RewardPunishment(String id, String studentId, String type, String title, String level,
                            String amount, String academicYear, String date, String note) {
        this.id = id;
        this.studentId = studentId;
        this.type = type;
        this.title = title;
        this.level = level;
        this.amount = amount;
        this.academicYear = academicYear;
        this.date = date;
        this.note = note;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getAmount() { return amount; }
    public void setAmount(String amount) { this.amount = amount; }

    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    @Override
    public String toString() {
        return id + " " + type + " " + title;
    }
}
