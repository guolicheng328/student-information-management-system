package com.sims;

import com.sims.dao.DaoFactory;
import com.sims.dao.jdbc.PersistenceException;
import com.sims.model.*;
import com.sims.service.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import static org.junit.Assert.*;

/** Real regressions specific to the newly supplied Project 1, rather than the earlier four-module draft. */
public class Project2ExtensionTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path directory;
    private Services s;
    private DaoFactory f;
    @Before public void open() { directory=temp.getRoot().toPath().resolve("db"); reopen(); }
    private void reopen() { f=DaoFactory.derby(directory);s=new Services(f); }
    @After public void close() { s.close(); }
    private void student() { s.studentService().addStudent("S1","Student Li","Female","Hui","Youth League member","2005-01-02","Software Engineering","SE Class 1","College of Information Engineering","123","2024","Enrolled"); }
    private void fixture() {
        student();s.courseService().addCourse("C1","Java","Teacher",4,CourseCategory.COMPULSORY,"College of Information Engineering","Monday","2024-2025-1");
        s.enrollmentService().enroll("S1","C1","2024-2025-1");s.gradeService().saveGrade("S1","C1","2024-2025-1",88);
        s.rewardPunishmentService().add("S1","Scholarship","University Scholarship","University level","1000 CNY","2024-2025","2025-06-01","Original note");
    }
    @Test public void twelveStudentFieldsSurviveCreateUpdateAndReopen() {
        student();s.studentService().updateStudent("S1","Student Li Updated","Female","Miao","Unaffiliated","2005-02-03","Computer Science","CS Class 2","New college","456","2025","On leave");
        s.close();reopen();Student value=s.studentService().findById("S1").orElseThrow();
        assertEquals("Miao",value.getEthnicity());assertEquals("Unaffiliated",value.getPoliticalStatus());assertEquals("2005-02-03",value.getBirthDate());
        assertEquals("On leave",value.getEnrollmentStatus());assertEquals("CS Class 2",value.getClassName());
    }
    @Test public void legacyEditSignatureDoesNotEraseNewPersonalFields() {
        student();s.studentService().updateStudent("S1","Rename","Female","Computer Science","Class 2","College","456","2024");
        Student value=s.studentService().findById("S1").orElseThrow();assertEquals("Hui",value.getEthnicity());assertEquals("Enrolled",value.getEnrollmentStatus());
    }
    @Test public void rewardCrudAndMultilineNotesPersist() {
        student();RewardPunishment record=s.rewardPunishmentService().add("S1","Competition award","Competition","Provincial level","2 credits","2024-2025","2025-01-01","Description");
        s.rewardPunishmentService().update(record.getId(),"S1","Scholarship","New award","University level","1000 CNY","2025-2026","2026-01-01","Review | contains comma,\nSecond line");
        s.close();reopen();RewardPunishment read=s.rewardPunishmentService().findById(record.getId()).orElseThrow();
        assertEquals("Review | contains comma,\nSecond line",read.getNote());assertEquals("Scholarship",read.getType());
        s.rewardPunishmentService().delete(read.getId());s.close();reopen();assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void invalidRewardTypeOrStudentCannotBeStored() {
        student();assertThrows(IllegalArgumentException.class,()->s.rewardPunishmentService().add("S1","Other","Title","","","","",""));
        assertThrows(IllegalArgumentException.class,()->s.rewardPunishmentService().add("missing","Disciplinary action","Warning","","","","",""));
        assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void classCrudAndRosterFollowStudentChanges() {
        student();s.classInfoService().add("SE Class 1","Homeroom teacher","Counselor","123");s.classInfoService().update("SE Class 1","New homeroom teacher","New counselor","456");
        s.close();reopen();assertEquals("New counselor",s.classInfoService().findByClassName("SE Class 1").orElseThrow().getCounselor());
        assertEquals("S1",s.classInfoService().roster("SE Class 1").get(0).getId());s.classInfoService().delete("SE Class 1");
        assertEquals(1,s.studentService().getAll().size());assertTrue(s.classInfoService().getAll().isEmpty());
    }
    @Test public void allNewDaoUpdateMethodsNeverInsertMissingRows() {
        assertFalse(f.studentDao().update(new Student("none","Name","","","","","","")));
        assertFalse(f.courseDao().update(new Course("none","Course","",1,CourseCategory.ELECTIVE,"","","2026-1")));
        assertFalse(f.gradeDao().update(new Grade("none","none","2026-1",70)));
        assertFalse(f.enrollmentDao().update(new Enrollment("none","none","2026-1",false)));
        assertFalse(f.classInfoDao().update(new ClassInfo("none","","","")));
        assertFalse(f.rewardPunishmentDao().update(new RewardPunishment("none","none","Disciplinary action","Title","","","","","")));
        assertTrue(f.studentDao().findAll().isEmpty());
    }
    @Test public void studentCascadeIncludesRewardsAndRetainsCorrectionHistory() {
        fixture();s.gradeService().correctGrade("S1","C1","2024-2025-1",92,"Check exam");
        s.studentService().deleteStudent("S1","Transfer");s.close();reopen();
        assertTrue(s.rewardPunishmentService().getAll().isEmpty());assertTrue(s.gradeService().getAll().isEmpty());assertTrue(s.enrollmentService().getAll().isEmpty());
        assertEquals(1,s.studentService().getDeleteLog().size());assertEquals(1,s.gradeService().changes("S1").size());
    }
    @Test public void failedDeletionAuditRollsBackEveryModuleIncludingRewards() throws Exception {
        fixture();try (Connection c=DriverManager.getConnection("jdbc:derby:"+directory.toAbsolutePath());Statement st=c.createStatement()) { st.executeUpdate("DROP TABLE delete_log"); }
        assertThrows(PersistenceException.class,()->s.studentService().deleteStudent("S1","Transfer"));
        assertTrue(s.studentService().findById("S1").isPresent());assertEquals(1,s.rewardPunishmentService().getAll().size());
        assertEquals(1,s.gradeService().getAll().size());assertEquals(1,s.enrollmentService().getAll().size());
    }
    @Test public void fullProjectOneImportKeepsAllSixBusinessTablesAndFields() {
        var counts=CsvImportService.importInto(f,Path.of("sample-csv"));s.close();reopen();
        assertEquals(90,counts.students());assertEquals(9,counts.classes());assertEquals(7,counts.rewards());assertEquals(854,counts.grades());assertEquals(900,counts.enrollments());
        assertEquals("Han",s.studentService().findById("2024010101").orElseThrow().getEthnicity());
        assertEquals(7,s.rewardPunishmentService().getAll().size());assertEquals(9,s.classInfoService().getAll().size());
    }
    @Test public void malformedNewModuleAbortsImportInsteadOfLeavingCoreTables() throws Exception {
        Path source=temp.newFolder("bad-source").toPath();
        for (String name:List.of("students.csv","courses.csv","grades.csv","enrollments.csv","classes.csv","reward_punishments.csv")) Files.copy(Path.of("sample-csv",name),source.resolve(name));
        Files.writeString(source.resolve("reward_punishments.csv"),"ID|Student ID|Type|Award / action|Level|Amount / credits|Academic year|Date|Reason / notes\nRP1|missing|Disciplinary action|Warning|||||Test\n");
        assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(f,source));
        assertTrue(s.studentService().getAll().isEmpty());assertTrue(s.classInfoService().getAll().isEmpty());assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void reportExportContainsExpandedFieldsAndAllSixTables() throws Exception {
        fixture();s.classInfoService().add("SE Class 1","Homeroom teacher","Counselor","123");
        Path exports=temp.newFolder("exports").toPath();var files=s.reportService().exportAll(exports.toFile());assertEquals(6,files.size());
        String csv=Files.readString(exports.resolve("students_export.csv"));assertTrue(csv.startsWith("\uFEFF"));assertTrue(csv.contains("\"Ethnicity\""));assertTrue(csv.contains("\"Hui\""));
        assertEquals(2,Files.readAllLines(exports.resolve("rewards_export.csv")).size());
        try (var contents=Files.list(exports)) { assertEquals(6,contents.count()); }
    }
    @Test public void batchExportRejectsInvalidDestinationBeforeReplacingAnyFile() throws Exception {
        fixture();
        Path exports=temp.newFolder("invalid-exports").toPath();
        Path students=exports.resolve("students_export.csv");
        Files.writeString(students,"original students");
        Files.createDirectory(exports.resolve("grades_export.csv"));
        assertThrows(java.io.IOException.class,() -> s.reportService().exportAll(exports.toFile()));
        assertEquals("original students",Files.readString(students));
        assertFalse(Files.exists(exports.resolve("courses_export.csv")));
        assertFalse(Files.exists(exports.resolve("enrollments_export.csv")));
        try (var contents=Files.list(exports)) { assertEquals(2,contents.count()); }
    }
    @Test public void targetContainingOnlyClassMetadataIsProtectedFromImportAndDemo() {
        s.classInfoService().add("Existing class","Teacher","Counselor","123");
        assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(f,Path.of("sample-csv")));
        DataInitializer.seedIfEmpty(s);assertTrue(s.studentService().getAll().isEmpty());assertEquals(1,s.classInfoService().getAll().size());
    }
}
