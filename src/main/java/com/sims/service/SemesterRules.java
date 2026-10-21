package com.sims.service;

import java.util.regex.Pattern;

/** Accepts the existing short format and the full academic-year format. */
public final class SemesterRules {
    private static final Pattern FORMAT = Pattern.compile("(\\d{4})(?:-(\\d{4}))?-([12])");
    private SemesterRules() { }
    public static String normalize(String text) {
        String value = text == null ? "" : text.trim();
        var match = FORMAT.matcher(value);
        if (!match.matches() || (match.group(2) != null
                && Integer.parseInt(match.group(2)) != Integer.parseInt(match.group(1)) + 1))
            throw new IllegalArgumentException("学期格式应为 2026-2027-1 或 2026-1，学期序号为1或2");
        return value;
    }
}
