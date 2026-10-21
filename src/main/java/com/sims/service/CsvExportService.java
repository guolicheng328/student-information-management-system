package com.sims.service;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Comma-separated display export, distinct from the pipe-separated A1 persistence format. */
public final class CsvExportService {
    private CsvExportService() { }
    public static void write(Path path,List<List<String>> rows) {
        Path target=path.toAbsolutePath().normalize();
        Path data=com.sims.util.DataDir.dataDir().toPath().toAbsolutePath().normalize();
        Path db=Path.of(System.getProperty("sims.db",data.resolve("derby-project2").toString())).toAbsolutePath().normalize();
        if (target.startsWith(data) || target.startsWith(db)) throw new IllegalArgumentException("请选择数据目录以外的导出位置");
        StringBuilder content=new StringBuilder("\uFEFF");
        for (var row:rows) {
            content.append(String.join(",",row.stream().map(v -> "\""+java.util.Objects.toString(v, "").replace("\"","\"\"")+"\"").toList()));
            content.append("\r\n");
        }
        try { Files.writeString(target,content,StandardCharsets.UTF_8); }
        catch (java.io.IOException ex) { throw new IllegalStateException("无法导出文件："+ex.getMessage(),ex); }
    }
}
