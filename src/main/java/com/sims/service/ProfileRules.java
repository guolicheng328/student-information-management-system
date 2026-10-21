package com.sims.service;

import com.sims.model.RewardPunishment;

import java.math.BigDecimal;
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
    public static String rewardAmount(String type,String raw) {
        String value=raw==null?"":raw.trim();
        if (value.isEmpty()) return "";
        if (RewardPunishment.TYPE_PUNISHMENT.equals(type))
            throw new FieldValidationException("金额/学分","处分记录不适用金额/学分，请留空");

        String unit;
        if (RewardPunishment.TYPE_SCHOLARSHIP.equals(type)) unit="元";
        else if (RewardPunishment.TYPE_COMPETITION.equals(type)) unit="学分";
        else throw new IllegalArgumentException("无法识别奖惩类型，不能校验金额/学分");

        if (value.endsWith("元") || value.endsWith("学分")) {
            String enteredUnit=value.endsWith("元")?"元":"学分";
            if (!unit.equals(enteredUnit)) throw amountError(type,"单位与奖惩类型不匹配");
            value=value.substring(0,value.length()-enteredUnit.length()).trim();
        }
        if (value.startsWith("-")) throw amountError(type,"不能为负数");
        if (!value.matches("[0-9]+(?:\\.[0-9]{1,2})?"))
            throw amountError(type,"须为数字且最多保留两位小数");
        BigDecimal number=new BigDecimal(value);
        if (number.signum()==0) throw amountError(type,"填写的数值须大于0；没有金额或学分时请留空");
        return number.stripTrailingZeros().toPlainString()+unit;
    }
    private static FieldValidationException amountError(String type,String reason) {
        String kind=RewardPunishment.TYPE_SCHOLARSHIP.equals(type)?"奖学金金额":"竞赛学分";
        return new FieldValidationException("金额/学分",kind+reason+"；可留空，例如"+
                (RewardPunishment.TYPE_SCHOLARSHIP.equals(type)?"8000元":"2学分"));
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
