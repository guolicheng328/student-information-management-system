package com.sims;
import com.sims.service.CsvExportService;
import com.sims.dao.DaoFactory;
import com.sims.service.Services;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.List;
import static org.junit.Assert.*;

public class CsvExportTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Before public void configure() { System.setProperty("sims.data.dir",temp.getRoot().toPath().resolve("data").toString()); }
    @After public void restore() { System.clearProperty("sims.data.dir"); }
    @Test public void displayExportWritesUnicodeHeaderQuotesAndAllDisplayedRows() throws Exception {
        Path file=temp.getRoot().toPath().resolve("export.csv");
        CsvExportService.write(file,List.of(List.of("Student ID","Name"),List.of("0001","Zhang,\"Xiao\"")));
        String text=Files.readString(file);
        assertTrue(text.startsWith("\uFEFF\"Student ID\",\"Name\"\r\n"));
        assertTrue(text.contains("\"0001\",\"Zhang,\"\"Xiao\"\"\""));
    }
    @Test public void excelSafeExportPrefixesFormulaLikeTextButRawExportPreservesIt() throws Exception {
        List<List<String>> rows=List.of(List.of("Content"),List.of("=1+1"),List.of("+1+1"),List.of("-1+1"),List.of("@SUM(1,1)"),List.of("  =1+1"),List.of("\u00a0=1+1"),List.of("＝1+1"),List.of("-12.5"));
        Path safe=temp.getRoot().toPath().resolve("safe.csv");
        Path raw=temp.getRoot().toPath().resolve("raw.csv");
        CsvExportService.write(safe,rows,CsvExportService.Mode.EXCEL_SAFE);
        CsvExportService.write(raw,rows,CsvExportService.Mode.RAW);
        String safeText=Files.readString(safe),rawText=Files.readString(raw);
        assertTrue(safeText.contains("\"\t=1+1\""));
        assertTrue(safeText.contains("\"\t+1+1\""));
        assertTrue(safeText.contains("\"\t-1+1\""));
        assertTrue(safeText.contains("\"\t@SUM(1,1)\""));
        assertTrue(safeText.contains("\"\t  =1+1\""));
        assertTrue(safeText.contains("\"\t\u00a0=1+1\""));
        assertTrue(safeText.contains("\"\t＝1+1\""));
        assertTrue(safeText.contains("\"-12.5\""));
        assertTrue(rawText.contains("\"=1+1\""));
        assertTrue(rawText.contains("\"+1+1\""));
        assertTrue(rawText.contains("\"-1+1\""));
        assertTrue(rawText.contains("\"@SUM(1,1)\""));
        assertTrue(rawText.contains("\"  =1+1\""));
    }
    @Test public void exportCannotOverwriteLivePersistenceFiles() {
        Path file=Path.of(System.getProperty("sims.data.dir"),"students.csv");
        assertThrows(IllegalArgumentException.class,() -> CsvExportService.write(file,List.of(List.of("bad"))));
        assertFalse(Files.exists(file));
    }
    @Test public void confirmedTranscriptTargetStaysTheWriteTargetIfStudentNameChanges() throws Exception {
        try (Services services=new Services(DaoFactory.file())) {
            services.studentService().addStudent("S1","Original name","Female","Software Engineering","Class 1","College of Information Engineering","","2025");
            java.io.File directory=temp.newFolder("transcripts");
            java.io.File confirmed=services.reportService().transcriptExportFile("S1",directory);
            services.studentService().updateStudent("S1","New name","Female","Software Engineering","Class 1","College of Information Engineering","","2025");
            java.io.File written=services.reportService().exportTranscriptToFile("S1",confirmed,CsvExportService.Mode.RAW);
            assertEquals(confirmed,written);
            assertTrue(confirmed.isFile());
            assertFalse(services.reportService().transcriptExportFile("S1",directory).isFile());
        }
    }
    @Test public void damagedFileIsReportedWithoutSilentlyReplacingItsContents() throws Exception {
        try (Services s=new Services(DaoFactory.file())) {
            Path file=Path.of(System.getProperty("sims.data.dir"),"students.csv"); Files.createDirectories(file.getParent());
            String bad="Student ID|Name|Gender|Major|Class|College|Contact|Admission year\nS1|Missing fields\n";
            Files.writeString(file,bad);
            assertThrows(IllegalStateException.class,() -> s.studentService().addStudent("S2","Name","","","","","",""));
            assertEquals(bad,Files.readString(file));
        }
    }
}
