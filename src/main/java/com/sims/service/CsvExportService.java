package com.sims.service;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Comma-separated display export, distinct from the pipe-separated A1 persistence format. */
public final class CsvExportService {
    public enum Mode { RAW, EXCEL_SAFE }
    private CsvExportService() { }
    public static void write(Path path,List<List<String>> rows) {
        write(path, rows, Mode.RAW);
    }
    public static void write(Path path,List<List<String>> rows,Mode mode) {
        Path target=path.toAbsolutePath().normalize();
        Path data=com.sims.util.DataDir.dataDir().toPath().toAbsolutePath().normalize();
        Path db=Path.of(System.getProperty("sims.db",data.resolve("derby-project2").toString())).toAbsolutePath().normalize();
        if (target.startsWith(data) || target.startsWith(db)) throw new IllegalArgumentException("请选择数据目录以外的导出位置");
        StringBuilder content=new StringBuilder("\uFEFF");
        for (var row:rows) {
            content.append(String.join(",",row.stream().map(v -> quote(prepare(v,mode))).toList()));
            content.append("\r\n");
        }
        try { Files.writeString(target,content,StandardCharsets.UTF_8); }
        catch (java.io.IOException ex) { throw new IllegalStateException("无法导出文件："+ex.getMessage(),ex); }
    }

    private static String prepare(String value,Mode mode) {
        String text=java.util.Objects.toString(value, "");
        return mode==Mode.EXCEL_SAFE && isFormulaLike(text) ? "\t"+text : text;
    }

    private static boolean isFormulaLike(String value) {
        int i=0;
        while (i<value.length()) {
            char c=value.charAt(i);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.isISOControl(c)) { i++; continue; }
            if ((c=='+' || c=='-') && isNumber(value.substring(i))) return false;
            return switch (c) {
                case '=', '+', '-', '@', '\uFF1D', '\uFF0B', '\uFF0D', '\uFF20' -> true;
                default -> false;
            };
        }
        return false;
    }

    private static boolean isNumber(String value) {
        try { new java.math.BigDecimal(value.trim()); return true; }
        catch (NumberFormatException ex) { return false; }
    }

    private static String quote(String value) { return "\""+value.replace("\"","\"\"")+"\""; }
}
