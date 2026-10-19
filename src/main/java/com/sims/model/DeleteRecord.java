package com.sims.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 删除记录：学生被删除时的原因（判定）与时间，用于审计追踪。
 */
public class DeleteRecord {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String studentId;   // 被删除学生学号
    private String studentName; // 被删除学生姓名
    private String reason;      // 删除原因（判定）
    private String time;        // 删除时间

    public DeleteRecord() {
    }

    public DeleteRecord(String studentId, String studentName, String reason) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.reason = reason;
        this.time = LocalDateTime.now().format(FMT);
    }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
}
