package com.sims.model;

/** Counts are recomputed at deletion time; the actual delete remains transactional. */
public record DeletionImpact(int grades, int enrollments) {
    public String describe() { return "将删除 " + grades + " 条成绩和 " + enrollments + " 条选课记录。"; }
}
