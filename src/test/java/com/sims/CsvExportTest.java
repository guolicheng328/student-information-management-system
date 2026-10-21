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
        CsvExportService.write(file,List.of(List.of("学号","姓名"),List.of("0001","张,\"晓\"")));
        String text=Files.readString(file);
        assertTrue(text.startsWith("\uFEFF\"学号\",\"姓名\"\r\n"));
        assertTrue(text.contains("\"0001\",\"张,\"\"晓\"\"\""));
    }
    @Test public void exportCannotOverwriteLivePersistenceFiles() {
        Path file=Path.of(System.getProperty("sims.data.dir"),"students.csv");
        assertThrows(IllegalArgumentException.class,() -> CsvExportService.write(file,List.of(List.of("bad"))));
        assertFalse(Files.exists(file));
    }
    @Test public void damagedFileIsReportedWithoutSilentlyReplacingItsContents() throws Exception {
        try (Services s=new Services(DaoFactory.file())) {
            Path file=Path.of(System.getProperty("sims.data.dir"),"students.csv"); Files.createDirectories(file.getParent());
            String bad="学号|姓名|性别|专业|班级|学院|联系方式|入学年份\nS1|少了字段\n";
            Files.writeString(file,bad);
            assertThrows(IllegalStateException.class,() -> s.studentService().addStudent("S2","名字","","","","","",""));
            assertEquals(bad,Files.readString(file));
        }
    }
}
