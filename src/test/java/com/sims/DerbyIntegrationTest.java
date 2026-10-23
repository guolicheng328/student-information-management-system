package com.sims;

import com.sims.dao.*;
import com.sims.dao.jdbc.PersistenceException;
import com.sims.model.*;
import com.sims.service.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

/** Actual embedded Derby; explicitly injected factories keep each test isolated. */
public class DerbyIntegrationTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path path;
    private DaoFactory factory;
    private Services services;
    @Before public void open() { path=temp.getRoot().toPath().resolve("Unicode database"); reopen(); }
    private void reopen() { factory=DaoFactory.derby(path); services=new Services(factory); }
    @After public void close() { services.close(); }
    private void student(String id) { services.studentService().addStudent(id,"Lin Xiao","Female","Software Engineering","2601","College of Information Engineering","13800000000","2026"); }
    private void course(String id) { services.courseService().addCourse(id,"Java","Teacher Zhang",4,CourseCategory.COMPULSORY,"College of Information Engineering","Monday periods 1-2","2026-1"); }
    private void fixture() { student("0001"); course("C1"); services.enrollmentService().enroll("0001","C1","2026-1"); services.gradeService().saveGrade("0001","C1","2026-1",88); }

    @Test public void initializesEmptyStoreAndPersistsAllStudentFieldsAcrossReopen() {
        assertTrue(services.studentService().getAll().isEmpty()); student("0001");
        services.close(); reopen();
        Student s=services.studentService().findById("0001").orElseThrow();
        assertEquals("Lin Xiao",s.getName()); assertEquals("Female",s.getGender()); assertEquals("Software Engineering",s.getMajor());
        assertEquals("2601",s.getClassName()); assertEquals("College of Information Engineering",s.getCollege());
        assertEquals("13800000000",s.getPhone()); assertEquals("2026",s.getEnrollYear());
        assertTrue(services.studentService().findById("1").isEmpty());
    }
    @Test public void rejectsDuplicateStudentWhileDaoSaveKeepsUpsertContract() {
        student("0001"); assertThrows(IllegalArgumentException.class,()->student("0001"));
        Student s=services.studentService().findById("0001").orElseThrow(); s.setMajor("Computer Science"); factory.studentDao().save(s);
        assertEquals(1,services.studentService().getAll().size());
        assertEquals("Computer Science",services.studentService().findById("0001").orElseThrow().getMajor());
    }
    @Test public void gradeAndEnrollmentCompositeKeysUpdateWithoutDuplicating() {
        fixture(); services.gradeService().saveGrade("0001","C1","2026-1",95);
        services.enrollmentService().setCompleted("0001","C1","2026-1",true);
        services.close(); reopen();
        assertEquals(1,services.gradeService().getAll().size()); assertEquals(95,services.gradeService().getAll().get(0).getScore(),0);
        assertTrue(factory.enrollmentDao().find("0001","C1","2026-1").orElseThrow().isCompleted());
    }
    @Test public void studentDeletionAtomicallyCascadesAndRetainsAudit() {
        fixture(); services.studentService().deleteStudent("0001","Transfer"); services.close(); reopen();
        assertTrue(services.studentService().getAll().isEmpty()); assertTrue(services.gradeService().getAll().isEmpty());
        assertTrue(services.enrollmentService().getAll().isEmpty()); assertEquals(1,services.courseService().getAll().size());
        DeleteRecord log=services.studentService().getDeleteLog().get(0);
        assertEquals("Transfer",log.getReason()); assertEquals("Lin Xiao",log.getStudentName()); assertFalse(log.getTime().isBlank());
    }
    @Test public void oversizedDeletionReasonIsRejectedBeforeAnyWrite() {
        fixture();
        assertThrows(IllegalArgumentException.class,()->services.studentService().deleteStudent("0001","x".repeat(2049)));
        assertEquals(1,services.studentService().getAll().size()); assertEquals(1,services.gradeService().getAll().size());
        assertEquals(1,services.enrollmentService().getAll().size()); assertTrue(services.studentService().getDeleteLog().isEmpty());
    }
    @Test public void courseDeletionCascadesWithoutDeletingStudent() {
        fixture(); services.courseService().deleteCourse("C1");
        assertTrue(services.courseService().getAll().isEmpty()); assertTrue(services.gradeService().getAll().isEmpty());
        assertTrue(services.enrollmentService().getAll().isEmpty()); assertEquals(1,services.studentService().getAll().size());
    }
    @Test public void foreignKeysRejectOrphansButGradesDoNotRequireEnrollment() {
        student("0001"); course("C1");
        services.gradeService().saveGrade("0001","C1","2026-1",60);
        assertEquals(1,services.gradeService().getAll().size());
        assertThrows(IllegalArgumentException.class,()->factory.gradeDao().save(new Grade("missing","C1","2026-1",90)));
        assertThrows(IllegalArgumentException.class,()->factory.studentDao().delete("0001"));
    }
    @Test public void preservesFivePointGpaAndCreditStatistics() {
        fixture(); services.enrollmentService().setCompleted("0001","C1","2026-1",true);
        assertEquals(3.8,services.gradeService().gpa("0001"),0.00001);
        assertEquals(4,services.enrollmentService().creditStats("0001").getCompletedCompulsory(),0);
        assertEquals(4,services.gradeService().earnedCredits("0001"),0);
    }
    @Test public void rejectsNonFiniteScoresAndCreditsBeforePersistence() {
        fixture();
        for (double v:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,101})
            assertThrows(IllegalArgumentException.class,()->services.gradeService().saveGrade("0001","C1","2026-1",v));
        assertThrows(IllegalArgumentException.class,()->services.courseService().addCourse("bad","bad","",Double.NaN,CourseCategory.ELECTIVE,"","",""));
        assertEquals(88,services.gradeService().getAll().get(0).getScore(),0);
    }
    @Test public void sqlParametersKeepQuotedInputLiteral() {
        student("x' OR '1'='1");
        assertTrue(factory.studentDao().findById("other' OR '1'='1").isEmpty());
        assertTrue(factory.studentDao().findById("x' OR '1'='1").isPresent());
    }
    @Test public void saveAllReplacesRowsWithoutBreakingRetainedForeignKeys() {
        fixture(); student("0002");
        Student kept=factory.studentDao().findById("0001").orElseThrow(); kept.setName("Correction");
        factory.studentDao().saveAll(List.of(kept));
        assertEquals(1,factory.studentDao().findAll().size()); assertEquals("Correction",factory.studentDao().findById("0001").orElseThrow().getName());
        assertEquals(1,factory.gradeDao().findAll().size());
        assertThrows(IllegalArgumentException.class,()->factory.studentDao().saveAll(List.of()));
        assertEquals(1,factory.studentDao().findAll().size());
    }
    @Test public void nestedFailureCannotBeCaughtToCommitPartialData() {
        assertThrows(IllegalStateException.class,()->factory.transaction(()->{
            student("0001");
            try { factory.gradeDao().save(new Grade("missing","missing","T",80)); } catch (IllegalArgumentException expected) { }
            return null;
        }));
        assertTrue(factory.studentDao().findAll().isEmpty());
    }
    @Test public void demoDoesNotRepopulateAfterLastStudentWasDeleted() {
        DataInitializer.seedIfEmpty(services);
        for (Student s:services.studentService().getAll()) services.studentService().deleteStudent(s.getId(),"Clear demo");
        DataInitializer.seedIfEmpty(services);
        assertTrue(services.studentService().getAll().isEmpty()); assertEquals(90,services.studentService().getDeleteLog().size());
    }
    @Test public void csvMigrationPreservesCountsAndRejectsRepeating() {
        var counts=CsvImportService.importInto(factory,Path.of("sample-csv"));
        assertEquals(90,counts.students()); assertEquals(10,counts.courses());
        assertEquals(counts.grades(),factory.gradeDao().findAll().size()); assertEquals(counts.enrollments(),factory.enrollmentDao().findAll().size());
        assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(factory,Path.of("sample-csv")));
        assertEquals(90,factory.studentDao().findAll().size());
    }
    @Test public void csvMigrationRollsBackOnForeignKeyFailure() throws Exception {
        Path source=temp.getRoot().toPath().resolve("bad-source"); Files.createDirectories(source);
        for (String f:List.of("students.csv","courses.csv","enrollments.csv","grades.csv")) Files.copy(Path.of("sample-csv",f),source.resolve(f));
        Files.writeString(source.resolve("grades.csv"),"Student ID|Course ID|Semester|Score\nmissing|C001|2024-2025-1|88\n");
        assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(factory,source));
        assertTrue(factory.studentDao().findAll().isEmpty()); assertTrue(factory.courseDao().findAll().isEmpty()); assertTrue(factory.enrollmentDao().findAll().isEmpty());
    }
    @Test public void csvMigrationRejectsMalformedRowsInsteadOfSkipping() throws Exception {
        Path source=temp.getRoot().toPath().resolve("malformed-source"); Files.createDirectories(source);
        for (String f:List.of("students.csv","courses.csv","enrollments.csv","grades.csv")) Files.copy(Path.of("sample-csv",f),source.resolve(f));
        Files.writeString(source.resolve("students.csv"),"Student ID|Name|Gender|Major|Class|College|Contact|Admission year\nwrong|columns\n");
        assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(factory,source));
        assertTrue(factory.studentDao().findAll().isEmpty());
    }
    @Test public void csvMigrationNamesInvalidCreditAndLeavesSourceAndDatabaseUnchanged() throws Exception {
        Path source=temp.getRoot().toPath().resolve("invalid-credit-source"); Files.createDirectories(source);
        for (String f:List.of("students.csv","courses.csv","enrollments.csv","grades.csv")) Files.copy(Path.of("sample-csv",f),source.resolve(f));
        Path courses=source.resolve("courses.csv");
        String bad="Course ID|Course name|Teacher|Credits|Category|College|Schedule|Semester\n"
                +"C001|Test course|Teacher|abc|Required|College|Monday|2024-2025-1\n";
        Files.writeString(courses,bad);
        IllegalArgumentException ex=assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(factory,source));
        assertTrue(ex.getMessage().contains("courses.csv row 2 CSV record"));
        assertTrue(ex.getMessage().contains("Credits"));
        assertTrue(ex.getMessage().contains("abc"));
        assertEquals(bad,Files.readString(courses));
        assertTrue(factory.studentDao().findAll().isEmpty());
        assertTrue(factory.courseDao().findAll().isEmpty());
    }
}
