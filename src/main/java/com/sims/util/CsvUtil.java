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
            String value=parts[i]==null?"":parts[i].toString();
            if (value.indexOf('|')>=0 || value.indexOf('"')>=0 || value.indexOf('\n')>=0 || value.indexOf('\r')>=0)
                sb.append('"').append(value.replace("\"","\"\"")).append('"');
            else sb.append(value);
        }
        return sb.toString();
    }

    public static List<String> split(String line) {
        List<String> result = new ArrayList<>();
        if (line == null || line.isEmpty()) {
            return result;
        }
        StringBuilder cell=new StringBuilder(); boolean quoted=false,wasQuoted=false;
        for (int i=0;i<line.length();i++) {
            char c=line.charAt(i);
            if (quoted) {
                if (c=='"' && i+1<line.length() && line.charAt(i+1)=='"') { cell.append('"'); i++; }
                else if (c=='"') quoted=false;
                else cell.append(c);
            } else if (c=='"' && cell.length()==0) { quoted=true; wasQuoted=true; }
            else if (c=='|') { result.add(wasQuoted?cell.toString():cell.toString().trim()); cell.setLength(0); wasQuoted=false; }
            else cell.append(c);
        }
        if (quoted) throw new IllegalArgumentException("CSV引号未闭合");
        result.add(wasQuoted?cell.toString():cell.toString().trim());
        return result;
    }

    public static List<String> records(List<String> physicalLines) {
        List<String> result=new ArrayList<>(); StringBuilder record=new StringBuilder();
        for (String line:physicalLines) {
            if (record.length()>0) record.append('\n'); record.append(line);
            try { split(record.toString()); result.add(record.toString()); record.setLength(0); }
            catch (IllegalArgumentException unfinished) { }
        }
        if (record.length()>0) throw new IllegalArgumentException("CSV文件末尾存在未闭合引号");
        return result;
    }
}
