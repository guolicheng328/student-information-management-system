package com.sims.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * CSV 导出工具：把内存中的表格数据写出为 UTF-8（带 BOM，便于 Excel 直接打开）的 CSV 文件。
 * 分隔符与系统内数据文件保持一致（竖线 |），避免中文字段中的逗号导致错位。
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    /**
     * 写出一个 CSV 文件。
     *
     * @param file   目标文件（父目录不存在时自动创建）
     * @param header 表头
     * @param rows   数据行（每行字段数应与表头一致）
     */
    public static void write(File file, String[] header, List<String[]> rows) throws IOException {
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (BufferedWriter w = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            w.write('\uFEFF'); // BOM：Excel 识别 UTF-8 中文
            w.write(join(header));
            w.newLine();
            for (String[] row : rows) {
                w.write(join(row));
                w.newLine();
            }
        }
    }

    private static String join(String[] parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(parts[i] == null ? "" : parts[i]);
        }
        return sb.toString();
    }
}
