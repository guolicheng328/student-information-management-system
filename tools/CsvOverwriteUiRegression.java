import com.sims.dao.DaoFactory;
import com.sims.model.CourseCategory;
import com.sims.service.Services;
import com.sims.ui.gui.MainFrame;
import com.sims.ui.gui.UiTheme;

import javax.swing.*;
import java.awt.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Clicks real export buttons/dialogs against an isolated Derby fixture and export directories. */
public class CsvOverwriteUiRegression extends Project2UiRegression {
    private record ExportCase(String key,int tab,String button,List<String> names) { }
    private static int passed;

    public static void main(String[] args) {
        try { checkExports();System.exit(0); }
        catch (Throwable ex) { ex.printStackTrace();System.exit(1); }
    }

    private static void checkExports() throws Exception {
        String previous=System.getProperty("sims.exports.dir");
        output=Path.of("verification/csv-overwrite");Files.createDirectories(output);
        Path run=Files.createTempDirectory(Path.of("target"),"csv-overwrite-");
        UiTheme.install();
        try (Services services=new Services(DaoFactory.derby(run.resolve("db")))) {
            services.studentService().addStudent("CSV1","Student,A","Female","Software Engineering","Test class","Test college","123","2024");
            services.courseService().addCourse("C1","CSVCourse","Teacher",3,CourseCategory.COMPULSORY,"Test college","Monday","2026-1");
            services.enrollmentService().enroll("CSV1","C1","2026-1");
            services.gradeService().saveGrade("CSV1","C1","2026-1",88);
            services.rewardPunishmentService().add("CSV1","Scholarship","Export award","University level","100 CNY","2025-2026","2026-01-01","Test");
            services.classInfoService().add("Test class","Homeroom teacher","Counselor","123");
            edt(()->{frame=new MainFrame(services);frame.setLocation(-15000,-15000);frame.setVisible(true);});
            idle();page(7);

            List<ExportCase> cases=List.of(
                    new ExportCase("students",2,"Export students",List.of("students_export.csv")),
                    new ExportCase("courses",2,"Export courses",List.of("courses_export.csv")),
                    new ExportCase("grades",2,"Export grades",List.of("grades_export.csv")),
                    new ExportCase("enrollments",2,"Export enrollments",List.of("enrollments_export.csv")),
                    new ExportCase("transcript",1,"Export transcript CSV",List.of("Transcript_CSV1_Student_A.csv")),
                    new ExportCase("statistics",0,"Export statistics CSV",List.of("statistics_by_major.csv")),
                    new ExportCase("all",2,"Export all data (students / courses / grades / enrollments / awards / classes)",
                            List.of("students_export.csv","courses_export.csv","grades_export.csv","enrollments_export.csv","rewards_export.csv","classes_export.csv")));
            for (ExportCase test:cases) checkCase(test,run.resolve(test.key()));
            check(services.studentService().getAll().size()==1 && services.gradeService().getAll().size()==1,"Exports changed database rows");
            Files.writeString(output.resolve("results.json"),"{\n  \"entry_points\": 7,\n  \"scenarios_per_entry\": 3,\n  \"passed\": "+passed+",\n  \"cancel_preserves\": [\"bytes\", \"lastModifiedTime\"]\n}\n",StandardCharsets.UTF_8);
            check(passed==21,"Missing checks");
            System.out.println("CSV_OVERWRITE_UI_SUCCESS: 21 checks across 7 export entry points; cancellation preserves bytes and mtime");
        } finally {
            edt(()->{for(Window window:Window.getWindows())window.dispose();});
            if(previous==null)System.clearProperty("sims.exports.dir");else System.setProperty("sims.exports.dir",previous);
        }
    }

    private static void checkCase(ExportCase test,Path directory) throws Exception {
        System.setProperty("sims.exports.dir",directory.toString());tab(test.tab());
        for(String name:test.names())check(Files.notExists(directory.resolve(name)),"Fixture is not empty");
        exportButton(panel("ReportPanel"),test.button());notice("Export complete");
        Map<Path,byte[]> expected=new LinkedHashMap<>();
        for(String name:test.names()) {
            Path file=directory.resolve(name);byte[] bytes=Files.readAllBytes(file);
            check(bytes.length>3 && new String(bytes,StandardCharsets.UTF_8).startsWith("\uFEFF"),"Missing BOM/data: "+name);
            expected.put(file,bytes);
        }
        try(var files=Files.list(directory)){check(files.count()==test.names().size(),"Unexpected export file count");}
        pass(test,"first export");

        Map<Path,byte[]> original=writeOriginals(expected.keySet());
        exportButton(panel("ReportPanel"),test.button());JDialog confirmation=dialog("Confirm overwrite");
        checkListedTargets(confirmation,expected.keySet());assertContents(original);
        if(test.key().equals("students"))image(confirmation.getContentPane(),"single-confirmation");
        if(test.key().equals("all"))image(confirmation.getContentPane(),"all-confirmation");
        confirm("Confirm overwrite",true);notice("Export complete");assertContents(expected);
        pass(test,"confirmed overwrite");

        original=writeOriginals(expected.keySet());
        Map<Path,FileTime> modified=new LinkedHashMap<>();
        for(Path file:original.keySet())modified.put(file,Files.getLastModifiedTime(file));
        exportButton(panel("ReportPanel"),test.button());dialog("Confirm overwrite");confirm("Confirm overwrite",false);
        assertContents(original);
        for(var entry:modified.entrySet())check(Files.getLastModifiedTime(entry.getKey()).equals(entry.getValue()),"Cancel touched mtime: "+entry.getKey());
        edt(()->{for(Window window:Window.getWindows())check(!(window instanceof JDialog d && d.isVisible() && "Export complete".equals(d.getTitle())),"Cancel showed success");});
        pass(test,"cancel preserves bytes and mtime");
    }

    private static Map<Path,byte[]> writeOriginals(java.util.Set<Path> paths) throws Exception {
        Map<Path,byte[]> originals=new LinkedHashMap<>();
        for(Path file:paths) {
            byte[] bytes=("Original file must survive cancellation: "+file.getFileName()+"\r\nKeep the original file\u0000").getBytes(StandardCharsets.UTF_8);
            Files.write(file,bytes);Files.setLastModifiedTime(file,FileTime.fromMillis(1609459200000L));originals.put(file,bytes);
        }
        return originals;
    }

    private static void assertContents(Map<Path,byte[]> contents) throws Exception {
        for(var entry:contents.entrySet())check(java.util.Arrays.equals(entry.getValue(),Files.readAllBytes(entry.getKey())),"Unexpected contents: "+entry.getKey());
    }

    private static void checkListedTargets(JDialog dialog,java.util.Set<Path> files) throws Exception {
        edt(()->{
            JOptionPane pane=(JOptionPane)components(dialog).stream().filter(JOptionPane.class::isInstance).findFirst().orElseThrow();
            String message=pane.getMessage().toString();
            for(Path file:files)check(message.contains(file.toFile().getAbsolutePath()),"Prompt missed target: "+file);
        });
    }

    private static void pass(ExportCase test,String scenario) { passed++;System.out.println("PASS "+test.key()+": "+scenario); }
}
