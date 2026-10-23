package com.sims;

import com.sims.dao.DaoFactory;
import com.sims.model.*;
import com.sims.service.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import java.util.*;
import static org.junit.Assert.*;

/** The same real use cases must work with both A1 CSV and A2 Derby. */
@RunWith(Parameterized.class)
public class ImprovementTest {
    @Parameterized.Parameters(name="derby={0}") public static List<Object[]> storage() {
        return Arrays.asList(new Object[]{true},new Object[]{false});
    }
    @Parameterized.Parameter public boolean derby;
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Services s;
    private DaoFactory factory;
    @Before public void open() {
        System.setProperty("sims.data.dir",temp.getRoot().toPath().resolve("csv").toString());
        reopen();
    }
    private void reopen() {
        factory=derby?DaoFactory.derby(temp.getRoot().toPath().resolve("db")):DaoFactory.file();
        s=new Services(factory);
    }
    @After public void close() { s.close(); System.clearProperty("sims.data.dir"); }
    private void fixture() {
        s.studentService().addStudent("S1","Lin Xiao","Female","Software Engineering","Class 1","College of Information Engineering","123","2026");
        s.courseService().addCourse("C1","Java","Teacher Wang",4,CourseCategory.COMPULSORY,"College of Information Engineering","Monday","2026-2027-1");
        s.enrollmentService().enroll("S1","C1","2026-2027-1");
        s.gradeService().saveGrade("S1","C1","2026-2027-1",88);
    }
    @Test public void emptyStoreCanCreateFirstSemesterAndPersistWholeWorkflow() {
        assertTrue(s.courseService().allSemesters().isEmpty()); fixture();
        s.studentService().updateStudent("S1","Lin Xiao Updated","Female","Computer Science","Class 2","College of Information Engineering","456","2026");
        s.gradeService().correctGrade("S1","C1","2026-2027-1",92,"Review exam");
        s.close(); reopen();
        assertEquals(List.of("2026-2027-1"),s.courseService().allSemesters());
        assertEquals("Class 2",s.studentService().findById("S1").orElseThrow().getClassName());
        assertEquals(92,s.gradeService().getAll().get(0).getScore(),0);
        assertEquals(1,s.gradeService().changes("S1").size());
        assertEquals(1,s.enrollmentService().getAll().size());
    }
    @Test public void editingStudentKeepsIdAndRejectsMissingOrBlankName() {
        fixture();
        assertThrows(IllegalArgumentException.class,() -> s.studentService().updateStudent("S1"," ","","","","","",""));
        assertThrows(IllegalArgumentException.class,() -> s.studentService().updateStudent("missing","Name","","","","","",""));
        assertEquals("Lin Xiao",s.studentService().findById("S1").orElseThrow().getName());
        assertEquals(1,s.studentService().getAll().size());
    }
    @Test public void referencedCourseAllowsMetadataButProtectsHistoricalCreditCategoryAndSemester() {
        fixture(); double before=s.gradeService().gpa("S1");
        s.courseService().updateCourse("C1","Java Programming","New teacher",4,CourseCategory.COMPULSORY,"College","Tuesday","2026-2027-1");
        assertEquals("New teacher",s.courseService().findById("C1").orElseThrow().getTeacher());
        assertThrows(IllegalArgumentException.class,() -> s.courseService().updateCourse("C1","Java","",5,CourseCategory.COMPULSORY,"","","2026-2027-1"));
        assertThrows(IllegalArgumentException.class,() -> s.courseService().updateCourse("C1","Java","",4,CourseCategory.ELECTIVE,"","","2026-2027-1"));
        assertThrows(IllegalArgumentException.class,() -> s.courseService().updateCourse("C1","Java","",4,CourseCategory.COMPULSORY,"","","2026-2027-2"));
        assertEquals(before,s.gradeService().gpa("S1"),0);
    }
    @Test public void unreferencedCourseCanChangeCreditAndSemester() {
        s.courseService().addCourse("C2","Algorithms","",2,CourseCategory.ELECTIVE,"","","2026-1");
        s.courseService().updateCourse("C2","Algorithms","",3,CourseCategory.COMPULSORY,"","","2026-2");
        assertEquals(3,s.courseService().findById("C2").orElseThrow().getCredit(),0);
        assertEquals(List.of("2026-2"),s.courseService().allSemesters());
    }
    @Test public void correctionRecordsRealOldNewReasonAndSurvivesRestart() {
        fixture(); s.gradeService().correctGrade("S1","C1","2026-2027-1",96,"Review | Extra points");
        s.close(); reopen();
        GradeChange c=s.gradeService().changes("S1").get(0);
        assertEquals(88,c.oldScore(),0); assertEquals(96,c.newScore(),0);
        assertEquals("Review | Extra points",c.reason()); assertFalse(c.changedAt().isBlank());
        assertTrue(s.gradeService().changes("other").isEmpty());
    }
    @Test public void invalidCorrectionCannotChangeScoreOrAudit() {
        fixture();
        for (String reason:List.of("", " ", "x".repeat(2049)))
            assertThrows(IllegalArgumentException.class,() -> s.gradeService().correctGrade("S1","C1","2026-2027-1",90,reason));
        assertThrows(IllegalArgumentException.class,() -> s.gradeService().correctGrade("S1","C1","2026-2027-1",Double.NaN,"Review"));
        assertEquals(88,s.gradeService().getAll().get(0).getScore(),0);
        assertTrue(s.gradeService().changes("S1").isEmpty());
    }
    @Test public void correctingMissingGradeDoesNotCreateOne() {
        fixture();
        assertThrows(IllegalArgumentException.class,() -> s.gradeService().correctGrade("S1","C1","2026-2027-2",80,"Review"));
        assertEquals(1,s.gradeService().getAll().size());
    }
    @Test public void completionAndPassedCreditsRemainExplicitlyDifferent() {
        fixture(); s.enrollmentService().setCompleted("S1","C1","2026-2027-1",true);
        s.gradeService().correctGrade("S1","C1","2026-2027-1",50,"Review");
        assertEquals(4,s.enrollmentService().creditStats("S1").completedTotal(),0);
        assertEquals(0,s.gradeService().earnedCredits("S1"),0);
        s.gradeService().correctGrade("S1","C1","2026-2027-1",70,"Review");
        assertEquals(4,s.gradeService().earnedCredits("S1"),0);
    }
    @Test public void searchTreatsPercentAndQuotesAsLiteralAndSupportsMajorClass() {
        fixture();
        s.studentService().addStudent("S%2","O'Neil","","Mathematics","Special class","","","");
        assertEquals(1,s.studentService().search("%").size());
        assertEquals("S%2",s.studentService().search("O'Neil").get(0).getId());
        assertEquals("S1",s.studentService().search("Software").get(0).getId());
        assertEquals(2,s.studentService().search("").size());
    }
    @Test public void semesterCategoryAndStudentQueriesReturnOnlyMatchingRows() {
        fixture();
        s.courseService().addCourse("C2","Algorithms","Teacher Zhou",2,CourseCategory.ELECTIVE,"","","2026-2027-2");
        s.gradeService().saveGrade("S1","C2","2026-2027-2",70);
        assertEquals("C2",s.courseService().filter("2026-2027-2",CourseCategory.ELECTIVE,"Zhou").get(0).getCourseId());
        assertEquals(1,s.gradeService().getByStudentAndSemester("S1","2026-2027-1").size());
        assertTrue(s.gradeService().getByStudent("missing").isEmpty());
        assertEquals(1,s.enrollmentService().getByStudent("S1").size());
    }
    @Test public void deletionImpactMatchesActualCascadeAndCorrectionEvidenceRemains() {
        fixture(); s.gradeService().correctGrade("S1","C1","2026-2027-1",90,"Review");
        assertEquals(new DeletionImpact(1,1),s.studentService().deletionImpact("S1"));
        assertEquals(new DeletionImpact(1,1),s.courseService().deletionImpact("C1"));
        s.studentService().deleteStudent("S1","Transfer");
        assertTrue(s.gradeService().getAll().isEmpty()); assertTrue(s.enrollmentService().getAll().isEmpty());
        assertEquals(1,s.gradeService().changes("S1").size());
        assertEquals("Transfer",s.studentService().getDeleteLog().get(0).getReason());
    }
    @Test public void invalidSemesterCannotCreateCourseAndValidShortFormatWorks() {
        for (String term:List.of("", "All", "2027-2026-1", "2026-2027-3"))
            assertThrows(IllegalArgumentException.class,() -> s.courseService().addCourse("bad","Course","",2,CourseCategory.ELECTIVE,"","",term));
        assertTrue(s.courseService().getAll().isEmpty());
        assertEquals("2026-1",SemesterRules.normalize(" 2026-1 "));
    }
    @Test public void mixedSemesterFormatsKeepTrendAndImprovementChronological() {
        s.studentService().addStudent("S1","Lin Xiao","Female","Software Engineering","Class 1","College of Information Engineering","123","2025");
        s.courseService().addCourse("C1","First-semester course","",2,CourseCategory.COMPULSORY,"","","2025-2026-1");
        s.courseService().addCourse("C2","Second-semester course","",2,CourseCategory.COMPULSORY,"","","2025-2");
        s.gradeService().saveGrade("S1","C1","2025-2026-1",60);
        s.gradeService().saveGrade("S1","C2","2025-2",90);

        List<String> chronological=List.of("2025-2026-1","2025-2");
        assertEquals(new SemesterRules.Term(2025,2),SemesterRules.parse("2025-2026-2"));
        assertEquals(SemesterRules.parse("2025-2026-2"),SemesterRules.parse("2025-2"));
        assertEquals(chronological,s.gradeService().allSemesters());
        assertEquals(chronological,s.courseService().allSemesters());
        assertEquals(chronological,new ArrayList<>(s.gradeService().averageBySemester("S1").keySet()));
        assertEquals(chronological,new ArrayList<>(s.gradeService().averageBySemester(null).keySet()));
        assertEquals(chronological,new ArrayList<>(s.gradeService().gpaBySemester("S1").keySet()));
        assertEquals(chronological,new ArrayList<>(s.reportService().coursesBySemester().keySet()));
        assertEquals(30,s.gradeService().overallImprovement("S1"),0);
        assertEquals(30,s.gradeService().overallImprovement(null),0);
        assertEquals(30,s.gradeService().semesterComparison("S1","2025-2","2025-2026-1"),0);
    }
    @Test public void equivalentSemesterFormatsContributeToOneTrendPoint() {
        s.studentService().addStudent("S1","Lin Xiao","Female","Software Engineering","Class 1","College of Information Engineering","123","2025");
        s.courseService().addCourse("C1","Course one","",2,CourseCategory.COMPULSORY,"","","2025-2026-1");
        s.courseService().addCourse("C2","Course two","",2,CourseCategory.COMPULSORY,"","","2025-1");
        s.gradeService().saveGrade("S1","C1","2025-2026-1",60);
        s.gradeService().saveGrade("S1","C2","2025-1",100);

        Map<String,Double> averages=s.gradeService().averageBySemester("S1");
        assertEquals(List.of("2025-2026-1"),new ArrayList<>(averages.keySet()));
        assertEquals(80,averages.get("2025-2026-1"),0);
        assertEquals(1,s.gradeService().gpaBySemester("S1").size());
        assertEquals(Map.of("2025-2026-1",2),s.reportService().coursesBySemester());
        assertEquals(0,s.gradeService().overallImprovement("S1"),0);
        assertEquals(0,s.gradeService().semesterComparison("S1","2025-1","2025-2026-1"),0);
    }
    @Test public void nestedFailureCannotBeSwallowedToCommitStudent() {
        assertThrows(IllegalStateException.class,() -> s.transaction(() -> {
            s.studentService().addStudent("partial","Name","","","","","","");
            try { s.transaction(() -> { throw new IllegalArgumentException("fail"); }); }
            catch (IllegalArgumentException expected) { }
            return null;
        }));
        assertTrue(s.studentService().getAll().isEmpty());
    }
}
