package com.sims.model;

/**
 * 奖惩记录：记录学生受到的处分、获得的奖学金、竞赛获奖等情况。
 * 通过 type 字段区分三类：处分 / 奖学金 / 竞赛获奖。
 */
public class RewardPunishment {

    public static final String TYPE_PUNISHMENT = "处分";
    public static final String TYPE_SCHOLARSHIP = "奖学金";
    public static final String TYPE_COMPETITION = "竞赛获奖";

    private String id;            // 记录编号（主键）
    private String studentId;     // 学号
    private String type;          // 类型：处分 / 奖学金 / 竞赛获奖
    private String title;         // 名称 / 奖项（如"警告""国家励志奖学金""ACM 省一等奖"）
    private String level;         // 等级（如"校级""一等奖"，可空）
    private String amount;        // 金额或学分（如"5000元""2学分"，可空）
    private String academicYear;  // 学年（如 2024-2025）
    private String date;          // 日期
    private String note;          // 事由 / 备注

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
