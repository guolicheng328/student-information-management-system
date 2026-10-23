package com.sims.model;

/** Counts are recomputed at deletion time; the actual delete remains transactional. */
public record DeletionImpact(int grades, int enrollments) {
    public String describe() { return "Will delete " + grades + " grades and " + enrollments + " enrollments."; }
}
