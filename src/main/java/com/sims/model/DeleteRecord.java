package com.sims.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


public class DeleteRecord {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String studentId;
    private String studentName;
    private String reason;
    private String time;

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
