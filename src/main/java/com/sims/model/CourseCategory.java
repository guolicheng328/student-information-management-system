package com.sims.model;

/**
 * 课程类别枚举：必修课 / 选修课
 */
public enum CourseCategory {
    COMPULSORY("必修课"),
    ELECTIVE("选修课");

    private final String label;

    CourseCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 由中文标签解析枚举，未识别时返回 null（供 UI / CUI 使用） */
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
