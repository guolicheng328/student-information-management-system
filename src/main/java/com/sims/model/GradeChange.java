package com.sims.model;

import java.time.LocalDateTime;

/** Immutable correction evidence, retained even when the student/course is deleted. */
public record GradeChange(String studentId, String courseId, String semester,
        double oldScore, double newScore, String reason, String changedAt) {
    public static GradeChange now(String student, String course, String semester,
            double oldScore, double newScore, String reason) {
        return new GradeChange(student, course, semester, oldScore, newScore,
                reason, LocalDateTime.now().toString());
    }
}
