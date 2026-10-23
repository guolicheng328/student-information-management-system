package com.sims.model;


public enum CourseCategory {
    COMPULSORY("Required"),
    ELECTIVE("Elective");

    private final String label;

    CourseCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }


    public static CourseCategory fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (CourseCategory c : values()) {
            if (c.label.equals(label.trim())) {
                return c;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label;
    }
}
