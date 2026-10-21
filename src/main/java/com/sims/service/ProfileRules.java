package com.sims.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Optional profile fields stay optional; supplied values must use an unambiguous format. */
public final class ProfileRules {
    private ProfileRules() { }
    public static void student(String birthDate,String year) {
        LocalDate birth=date("出生日期",birthDate);
        if (birth!=null && birth.isAfter(LocalDate.now())) throw new FieldValidationException("出生日期","出生日期不能晚于今天");
        if (year!=null && !year.isBlank() && !year.trim().matches("[1-9][0-9]{3}"))
            throw new FieldValidationException("入学年份","入学年份须为四位数字，例如2024；没有信息可留空");
    }
    public static void reward(String academicYear,String date) {
        date("日期",date);
        if (academicYear==null || academicYear.isBlank()) return;
        String value=academicYear.trim();
        if (!value.matches("[1-9][0-9]{3}-[1-9][0-9]{3}")
                || Integer.parseInt(value.substring(5))!=Integer.parseInt(value.substring(0,4))+1)
            throw new FieldValidationException("学年","学年须为连续两年，例如2024-2025；没有信息可留空");
    }
    private static LocalDate date(String field,String raw) {
        if (raw==null || raw.isBlank()) return null;
        try {
            String value=raw.trim();
            if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new DateTimeParseException("format",value,0);
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) { throw new FieldValidationException(field,field+"须为有效的YYYY-MM-DD日期，例如2005-02-03"); }
    }
}
