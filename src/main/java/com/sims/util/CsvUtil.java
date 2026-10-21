package com.sims.util;

import java.util.ArrayList;
import java.util.List;

/**
 * CSV 工具：使用竖线 | 作为分隔符，避免中文字段中的逗号造成解析错位。
 */
public final class CsvUtil {

    private static final String SEP = "\\|";

    private CsvUtil() {
    }

    public static String join(Object... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(parts[i] == null ? "" : parts[i].toString());
        }
        return sb.toString();
    }

    public static List<String> split(String line) {
        List<String> result = new ArrayList<>();
        if (line == null || line.isEmpty()) {
            return result;
        }
        for (String part : line.split(SEP, -1)) {
            result.add(part.trim());
        }
        return result;
    }
}
