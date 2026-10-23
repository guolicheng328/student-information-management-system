package com.sims.service;

import com.sims.model.RewardPunishment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Optional profile fields stay optional; supplied values must use an unambiguous format. */
public final class ProfileRules {
    private ProfileRules() { }
    public static void student(String birthDate,String year) {
        LocalDate birth=date("Date of birth",birthDate);
        if (birth!=null && birth.isAfter(LocalDate.now())) throw new FieldValidationException("Date of birth","Date of birth cannot be in the future");
        if (year!=null && !year.isBlank() && !year.trim().matches("[1-9][0-9]{3}"))
            throw new FieldValidationException("Admission year","Admission year must be four digits, for example 2024; leave blank if unknown");
    }
    public static void reward(String academicYear,String date) {
        date("Date",date);
        if (academicYear==null || academicYear.isBlank()) return;
        String value=academicYear.trim();
        if (!value.matches("[1-9][0-9]{3}-[1-9][0-9]{3}")
                || Integer.parseInt(value.substring(5))!=Integer.parseInt(value.substring(0,4))+1)
            throw new FieldValidationException("Academic year","Academic year must contain consecutive years, for example 2024-2025; leave blank if unknown");
    }
    public static String rewardAmount(String type,String raw) {
        String value=raw==null?"":raw.trim();
        if (value.isEmpty()) return "";
        if (RewardPunishment.TYPE_PUNISHMENT.equals(type))
            throw new FieldValidationException("Amount / credits","Leave amount / credits blank for disciplinary actions");

        String unit;
        if (RewardPunishment.TYPE_SCHOLARSHIP.equals(type)) unit="CNY";
        else if (RewardPunishment.TYPE_COMPETITION.equals(type)) unit="credits";
        else throw new IllegalArgumentException("Unknown award / action type; amount / credits cannot be validated");

        if (value.endsWith("CNY") || value.endsWith("credits")) {
            String enteredUnit=value.endsWith("CNY")?"CNY":"credits";
            if (!unit.equals(enteredUnit)) throw amountError(type,"unit does not match the record type");
            value=value.substring(0,value.length()-enteredUnit.length()).trim();
        }
        if (value.startsWith("-")) throw amountError(type,"cannot be negative");
        if (!value.matches("[0-9]+(?:\\.[0-9]{1,2})?"))
            throw amountError(type,"must be numeric with at most two decimal places");
        BigDecimal number=new BigDecimal(value);
        if (number.signum()==0) throw amountError(type,"must be greater than zero; leave blank if there is no amount or credit value");
        return number.stripTrailingZeros().toPlainString()+" "+unit;
    }
    private static FieldValidationException amountError(String type,String reason) {
        String kind=RewardPunishment.TYPE_SCHOLARSHIP.equals(type)?"Scholarship amount ":"Competition credits ";
        return new FieldValidationException("Amount / credits",kind+reason+"; leave blank if unknown, for example "+
                (RewardPunishment.TYPE_SCHOLARSHIP.equals(type)?"8000 CNY":"2 credits"));
    }
    private static LocalDate date(String field,String raw) {
        if (raw==null || raw.isBlank()) return null;
        try {
            String value=raw.trim();
            if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new DateTimeParseException("format",value,0);
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) { throw new FieldValidationException(field,field+" must be a valid YYYY-MM-DD date, for example 2005-02-03"); }
    }
}
