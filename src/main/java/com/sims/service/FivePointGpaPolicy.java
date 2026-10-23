package com.sims.service;


public class FivePointGpaPolicy implements GpaPolicy {

    @Override
    public double toGradePoint(double score) {
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("Score must be between 0 and 100");
        }
        if (score < 60) {
            return 0.0;
        }
        if (score < 70) {
            return 1.0 + (score - 60) / 10;
        }
        if (score < 80) {
            return 2.0 + (score - 70) / 10;
        }
        if (score < 90) {
            return 3.0 + (score - 80) / 10;
        }
        return 4.0 + (score - 90) / 10;
    }

    @Override
    public String name() {
        return "Five-point GPA";
    }
}
