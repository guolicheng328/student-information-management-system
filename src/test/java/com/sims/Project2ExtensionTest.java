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
    private void student() { s.studentService().addStudent("S1","李同学","女","回族","共青团员","2005-01-02","软件工程","软工1班","信息学院","123","2024","在读"); }
    private void fixture() {
        student();s.courseService().addCourse("C1","Java","老师",4,CourseCategory.COMPULSORY,"信息学院","周一","2024-2025-1");
        s.enrollmentService().enroll("S1","C1","2024-2025-1");s.gradeService().saveGrade("S1","C1","2024-2025-1",88);
        s.rewardPunishmentService().add("S1","奖学金","校奖学金","校级","1000元","2024-2025","2025-06-01","原备注");
    }
    @Test public void twelveStudentFieldsSurviveCreateUpdateAndReopen() {
        student();s.studentService().updateStudent("S1","李同学新","女","苗族","群众","2005-02-03","计算机","计科2班","新学院","456","2025","休学");
        s.close();reopen();Student value=s.studentService().findById("S1").orElseThrow();
        assertEquals("苗族",value.getEthnicity());assertEquals("群众",value.getPoliticalStatus());assertEquals("2005-02-03",value.getBirthDate());
        assertEquals("休学",value.getEnrollmentStatus());assertEquals("计科2班",value.getClassName());
    }
    @Test public void legacyEditSignatureDoesNotEraseNewPersonalFields() {
        student();s.studentService().updateStudent("S1","改名","女","计算机","2班","学院","456","2024");
        Student value=s.studentService().findById("S1").orElseThrow();assertEquals("回族",value.getEthnicity());assertEquals("在读",value.getEnrollmentStatus());
    }
    @Test public void rewardCrudAndMultilineNotesPersist() {
        student();RewardPunishment record=s.rewardPunishmentService().add("S1","竞赛获奖","竞赛","省级","2学分","2024-2025","2025-01-01","说明");
        s.rewardPunishmentService().update(record.getId(),"S1","奖学金","新奖项","校级","1000元","2025-2026","2026-01-01","复核 | 含逗号,\n第二行");
        s.close();reopen();RewardPunishment read=s.rewardPunishmentService().findById(record.getId()).orElseThrow();
        assertEquals("复核 | 含逗号,\n第二行",read.getNote());assertEquals("奖学金",read.getType());
        s.rewardPunishmentService().delete(read.getId());s.close();reopen();assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void invalidRewardTypeOrStudentCannotBeStored() {
        student();assertThrows(IllegalArgumentException.class,()->s.rewardPunishmentService().add("S1","其他","名称","","","","",""));
        assertThrows(IllegalArgumentException.class,()->s.rewardPunishmentService().add("missing","处分","警告","","","","",""));
        assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void classCrudAndRosterFollowStudentChanges() {
        student();s.classInfoService().add("软工1班","班主任","辅导员","123");s.classInfoService().update("软工1班","新班主任","新辅导员","456");
        s.close();reopen();assertEquals("新辅导员",s.classInfoService().findByClassName("软工1班").orElseThrow().getCounselor());
        assertEquals("S1",s.classInfoService().roster("软工1班").get(0).getId());s.classInfoService().delete("软工1班");
        assertEquals(1,s.studentService().getAll().size());assertTrue(s.classInfoService().getAll().isEmpty());
    }
    @Test public void allNewDaoUpdateMethodsNeverInsertMissingRows() {
        assertFalse(f.studentDao().update(new Student("none","名字","","","","","","")));
        assertFalse(f.courseDao().update(new Course("none","课程","",1,CourseCategory.ELECTIVE,"","","2026-1")));
        assertFalse(f.gradeDao().update(new Grade("none","none","2026-1",70)));
        assertFalse(f.enrollmentDao().update(new Enrollment("none","none","2026-1",false)));
        assertFalse(f.classInfoDao().update(new ClassInfo("none","","","")));
        assertFalse(f.rewardPunishmentDao().update(new RewardPunishment("none","none","处分","名称","","","","","")));
        assertTrue(f.studentDao().findAll().isEmpty());
    }
    @Test public void studentCascadeIncludesRewardsAndRetainsCorrectionHistory() {
        fixture();s.gradeService().correctGrade("S1","C1","2024-2025-1",92,"核对试卷");
        s.studentService().deleteStudent("S1","转学");s.close();reopen();
        assertTrue(s.rewardPunishmentService().getAll().isEmpty());assertTrue(s.gradeService().getAll().isEmpty());assertTrue(s.enrollmentService().getAll().isEmpty());
        assertEquals(1,s.studentService().getDeleteLog().size());assertEquals(1,s.gradeService().changes("S1").size());
    }
    @Test public void failedDeletionAuditRollsBackEveryModuleIncludingRewards() throws Exception {
        fixture();try (Connection c=DriverManager.getConnection("jdbc:derby:"+directory.toAbsolutePath());Statement st=c.createStatement()) { st.executeUpdate("DROP TABLE delete_log"); }
        assertThrows(PersistenceException.class,()->s.studentService().deleteStudent("S1","转学"));
        assertTrue(s.studentService().findById("S1").isPresent());assertEquals(1,s.rewardPunishmentService().getAll().size());
        assertEquals(1,s.gradeService().getAll().size());assertEquals(1,s.enrollmentService().getAll().size());
    }
    @Test public void fullProjectOneImportKeepsAllSixBusinessTablesAndFields() {
        var counts=CsvImportService.importInto(f,Path.of("sample-csv"));s.close();reopen();
        assertEquals(90,counts.students());assertEquals(9,counts.classes());assertEquals(7,counts.rewards());assertEquals(854,counts.grades());assertEquals(900,counts.enrollments());
        assertEquals("汉族",s.studentService().findById("2024010101").orElseThrow().getEthnicity());
        assertEquals(7,s.rewardPunishmentService().getAll().size());assertEquals(9,s.classInfoService().getAll().size());
    }
    @Test public void malformedNewModuleAbortsImportInsteadOfLeavingCoreTables() throws Exception {
        Path source=temp.newFolder("bad-source").toPath();
        for (String name:List.of("students.csv","courses.csv","grades.csv","enrollments.csv","classes.csv","reward_punishments.csv")) Files.copy(Path.of("sample-csv",name),source.resolve(name));
        Files.writeString(source.resolve("reward_punishments.csv"),"编号|学号|类型|名称/奖项|等级|金额/学分|学年|日期|事由/备注\nRP1|missing|处分|警告|||||测试\n");
        assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(f,source));
        assertTrue(s.studentService().getAll().isEmpty());assertTrue(s.classInfoService().getAll().isEmpty());assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void reportExportContainsExpandedFieldsAndAllSixTables() throws Exception {
        fixture();s.classInfoService().add("软工1班","班主任","辅导员","123");
        Path exports=temp.newFolder("exports").toPath();var files=s.reportService().exportAll(exports.toFile());assertEquals(6,files.size());
        String csv=Files.readString(exports.resolve("students_export.csv"));assertTrue(csv.startsWith("\uFEFF"));assertTrue(csv.contains("\"民族\""));assertTrue(csv.contains("\"回族\""));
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
        s.classInfoService().add("已有班级","老师","辅导员","123");
        assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(f,Path.of("sample-csv")));
        DataInitializer.seedIfEmpty(s);assertTrue(s.studentService().getAll().isEmpty());assertEquals(1,s.classInfoService().getAll().size());
    }
}
