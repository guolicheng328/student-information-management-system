package com.sims.util;
import java.io.*;
import java.util.*;
import com.sims.service.CsvExportService;
/** Standard comma CSV export; UTF-8 BOM, quotes and multiline values are preserved. */
public final class CsvExporter {
    private CsvExporter() { }
    public static void write(File file,String[] header,List<String[]> rows) throws IOException {
        write(file,header,rows,CsvExportService.Mode.RAW);
    }
    public static void write(File file,String[] header,List<String[]> rows,CsvExportService.Mode mode) throws IOException {
        List<List<String>> content=new ArrayList<>(); content.add(Arrays.asList(header));
        for (String[] row:rows) content.add(Arrays.asList(row));
        try {
            if (file.getParentFile()!=null) java.nio.file.Files.createDirectories(file.toPath().toAbsolutePath().getParent());
            CsvExportService.write(file.toPath(),content,mode);
        } catch (RuntimeException ex) { throw new IOException(ex.getMessage(),ex); }
    }
}
