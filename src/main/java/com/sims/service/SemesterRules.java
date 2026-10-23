package com.sims.service;

import java.util.Comparator;
import java.util.regex.Pattern;

/** Accepts the existing short format and the full academic-year format. */
public final class SemesterRules {
    private static final Pattern FORMAT = Pattern.compile("(\\d{4})(?:-(\\d{4}))?-([12])");
    public record Term(int startYear, int number) implements Comparable<Term> {
        @Override public int compareTo(Term other) {
            int yearOrder = Integer.compare(startYear, other.startYear);
            return yearOrder != 0 ? yearOrder : Integer.compare(number, other.number);
        }
    }
    /** Valid terms are chronological; malformed legacy labels are kept at the end. */
    public static final Comparator<String> CHRONOLOGICAL = (left, right) -> {
        Term first = parseIfValid(left), second = parseIfValid(right);
        if (first != null && second != null) {
            int order = first.compareTo(second);
            if (order != 0) return order;
            int formatOrder = Integer.compare(right.length(), left.length());
            return formatOrder != 0 ? formatOrder : left.compareTo(right);
        }
        if (first != null) return -1;
        if (second != null) return 1;
        if (left == null) return right == null ? 0 : 1;
        return right == null ? -1 : left.compareTo(right);
    };

    private SemesterRules() { }
    public static String normalize(String text) {
        String value = text == null ? "" : text.trim();
        parse(value);
        return value;
    }
    public static Term parse(String text) {
        String value = text == null ? "" : text.trim();
        var match = FORMAT.matcher(value);
        if (!match.matches() || (match.group(2) != null
                && Integer.parseInt(match.group(2)) != Integer.parseInt(match.group(1)) + 1))
            throw new IllegalArgumentException("Semester must be YYYY-YYYY-1/2 or YYYY-1/2, for example 2026-2027-1");
        return new Term(Integer.parseInt(match.group(1)), Integer.parseInt(match.group(3)));
    }

    /** Prefer the full academic-year label when both formats describe one term. */
    public static String preferredLabel(String current, String candidate) {
        int formatOrder = Integer.compare(current.length(), candidate.length());
        if (formatOrder != 0) return formatOrder > 0 ? current : candidate;
        return current.compareTo(candidate) <= 0 ? current : candidate;
    }

    private static Term parseIfValid(String text) {
        try { return parse(text); }
        catch (IllegalArgumentException ex) { return null; }
    }
}
