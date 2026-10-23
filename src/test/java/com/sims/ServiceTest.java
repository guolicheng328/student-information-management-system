package com.sims;

import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.model.CreditStats;
import com.sims.model.Enrollment;
import com.sims.model.Grade;
import com.sims.service.Services;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;


public class ServiceTest {

    private String tempDir;

    @Before
    public void setUp() throws Exception {
        tempDir = Files.createTempDirectory("sims-test").toString();
        System.setProperty("sims.data.dir", tempDir);
    }

    @After
    public void tearDown() {
        deleteRecursively(new File(tempDir));
        System.clearProperty("sims.data.dir");
    }

    private void deleteRecursively(File f) {
        if (f == null || !f.exists()) {
            return;
        }
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) {
                deleteRecursively(c);
            }
        }
        f.delete();
    }



    @Test
    public void addStudentThenDuplicateIdRejected() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "Zhang Wei", "Male", "Computer Science and Technology", "CS2301", "College of Information Engineering", "13800000001", "2023");
        assertEquals(1, s.studentService().getAll().size());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> s.studentService().addStudent("2023010101", "Li Na", "Female", "Software Engineering", "SE2301", "College of Information Engineering", "13800000002", "2023"));
        assertTrue(ex.getMessage().contains("already exists"));
        assertEquals(1, s.studentService().getAll().size());
    }

    @Test
    public void deleteStudentRequiresReason() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "Zhang Wei", "Male", "Computer Science and Technology", "CS2301", "College of Information Engineering", "13800000001", "2023");
        assertThrows(IllegalArgumentException.class,
                () -> s.studentService().deleteStudent("2023010101", "  "));
        assertEquals(1, s.studentService().getAll().size());
    }

    @Test
    public void deleteStudentCascadesGradesAndEnrollments() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "Zhang Wei", "Male", "Computer Science and Technology", "CS2301", "College of Information Engineering", "13800000001", "2023");
        s.courseService().addCourse("C001", "Advanced Mathematics A", "Zhang Jianguo", 5.0, CourseCategory.COMPULSORY, "College of Science", "Monday periods 1–2", "2024-2025-1");
        s.enrollmentService().enroll("2023010101", "C001", "2024-2025-1");
        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 88);

        s.studentService().deleteStudent("2023010101", "Transfer");

        assertEquals(0, s.studentService().getAll().size());
        assertEquals(0, s.gradeService().getByStudent("2023010101").size());
        assertEquals(0, s.enrollmentService().getByStudent("2023010101").size());
        assertEquals(1, s.studentService().getDeleteLog().size());
        assertEquals("Transfer", s.studentService().getDeleteLog().get(0).getReason());
    }



    @Test
    public void saveGradeValidatesAndUpserts() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "Zhang Wei", "Male", "Computer Science and Technology", "CS2301", "College of Information Engineering", "13800000001", "2023");
        s.courseService().addCourse("C001", "Advanced Mathematics A", "Zhang Jianguo", 5.0, CourseCategory.COMPULSORY, "College of Science", "Monday periods 1–2", "2024-2025-1");


        assertThrows(IllegalArgumentException.class,
                () -> s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 120));
        assertEquals(0, s.gradeService().getByStudent("2023010101").size());


        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 88);

        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 95);
        Grade g = s.gradeService().getByStudent("2023010101").get(0);
        assertEquals(95.0, g.getScore(), 1e-9);
        assertEquals(1, s.gradeService().getByStudent("2023010101").size());
    }

    @Test
    public void gpaIsCreditWeighted() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "Zhang Wei", "Male", "Computer Science and Technology", "CS2301", "College of Information Engineering", "13800000001", "2023");
        s.courseService().addCourse("C001", "Advanced Mathematics A", "Zhang Jianguo", 5.0, CourseCategory.COMPULSORY, "College of Science", "Monday periods 1–2", "2024-2025-1");
        s.courseService().addCourse("C002", "College English I", "Li Huimin", 4.0, CourseCategory.COMPULSORY, "School of Foreign Languages", "Wednesday periods 3–4", "2024-2025-1");


        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 100);
        s.gradeService().saveGrade("2023010101", "C002", "2024-2025-1", 60);
        double expectedGpa = (5.0 * 5 + 1.0 * 4) / 9.0;
        assertEquals(expectedGpa, s.gradeService().gpa("2023010101"), 1e-9);
    }

    @Test
    public void semesterAverageAndImprovementComputed() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "Zhang Wei", "Male", "Computer Science and Technology", "CS2301", "College of Information Engineering", "13800000001", "2023");
        s.courseService().addCourse("C001", "Advanced Mathematics A", "Zhang Jianguo", 5.0, CourseCategory.COMPULSORY, "College of Science", "Monday periods 1–2", "2024-2025-1");
        s.courseService().addCourse("C006", "Data Structures", "Wang Chen", 3.5, CourseCategory.COMPULSORY, "College of Information Engineering", "Wednesday periods 1–2", "2024-2025-2");

        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 70);
        s.gradeService().saveGrade("2023010101", "C006", "2024-2025-2", 90);

        assertEquals(70.0, s.gradeService().averageBySemester("2023010101").get("2024-2025-1"), 1e-9);
        assertEquals(90.0, s.gradeService().averageBySemester("2023010101").get("2024-2025-2"), 1e-9);
        assertEquals(20.0, s.gradeService().overallImprovement("2023010101"), 1e-9);
    }



    @Test
    public void creditStatsSplitsByCategoryAndStatus() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "Zhang Wei", "Male", "Computer Science and Technology", "CS2301", "College of Information Engineering", "13800000001", "2023");
        s.courseService().addCourse("C001", "Advanced Mathematics A", "Zhang Jianguo", 5.0, CourseCategory.COMPULSORY, "College of Science", "Monday periods 1–2", "2024-2025-1");
        s.courseService().addCourse("C007", "Principles of Economics", "Zhou Li", 2.0, CourseCategory.ELECTIVE, "College of Economics and Management", "Friday periods 3–4", "2024-2025-2");


        s.enrollmentService().enroll("2023010101", "C001", "2024-2025-1");
        s.enrollmentService().setCompleted("2023010101", "C001", "2024-2025-1", true);
        s.enrollmentService().enroll("2023010101", "C007", "2024-2025-2");

        CreditStats stats = s.enrollmentService().creditStats("2023010101");
        assertEquals(5.0, stats.getCompletedCompulsory(), 1e-9);
        assertEquals(0.0, stats.getCompletedElective(), 1e-9);
        assertEquals(0.0, stats.getUncompletedCompulsory(), 1e-9);
        assertEquals(2.0, stats.getUncompletedElective(), 1e-9);
        assertEquals(7.0, stats.planTotal(), 1e-9);
        assertEquals(5.0 / 7.0, stats.completionRate(), 1e-9);


        Enrollment e = s.enrollmentService().getByStudent("2023010101").stream()
                .filter(x -> x.getCourseId().equals("C001")).findFirst().orElse(null);
        assertTrue(e != null && e.isCompleted());
        assertFalse(s.enrollmentService().getByStudent("2023010101").stream()
                .anyMatch(x -> x.getCourseId().equals("C007") && x.isCompleted()));
    }
}
