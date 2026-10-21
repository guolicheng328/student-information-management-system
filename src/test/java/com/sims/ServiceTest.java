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

/**
 * 业务逻辑单元测试：学生 / 成绩 / 选课学分统计。
 * 通过 sims.data.dir 重定向数据目录，保证测试相互隔离、不污染运行数据。
 */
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

    // ---------- 学生管理 ----------

    @Test
    public void addStudentThenDuplicateIdRejected() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        assertEquals(1, s.studentService().getAll().size());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> s.studentService().addStudent("2023010101", "李娜", "女", "软件工程", "软工2301", "信息工程学院", "13800000002", "2023"));
        assertTrue(ex.getMessage().contains("已存在"));
        assertEquals(1, s.studentService().getAll().size());
    }

    @Test
    public void deleteStudentRequiresReason() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        assertThrows(IllegalArgumentException.class,
                () -> s.studentService().deleteStudent("2023010101", "  "));
        assertEquals(1, s.studentService().getAll().size());
    }

    @Test
    public void deleteStudentCascadesGradesAndEnrollments() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        s.courseService().addCourse("C001", "高等数学A", "张建国", 5.0, CourseCategory.COMPULSORY, "理学院", "周一 1-2节", "2024-2025-1");
        s.enrollmentService().enroll("2023010101", "C001", "2024-2025-1");
        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 88);

        s.studentService().deleteStudent("2023010101", "转学");

        assertEquals(0, s.studentService().getAll().size());
        assertEquals(0, s.gradeService().getByStudent("2023010101").size());
        assertEquals(0, s.enrollmentService().getByStudent("2023010101").size());
        assertEquals(1, s.studentService().getDeleteLog().size());
        assertEquals("转学", s.studentService().getDeleteLog().get(0).getReason());
    }

    // ---------- 成绩管理 ----------

    @Test
    public void saveGradeValidatesAndUpserts() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        s.courseService().addCourse("C001", "高等数学A", "张建国", 5.0, CourseCategory.COMPULSORY, "理学院", "周一 1-2节", "2024-2025-1");

        // 越界成绩被拒绝
        assertThrows(IllegalArgumentException.class,
                () -> s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 120));
        assertEquals(0, s.gradeService().getByStudent("2023010101").size());

        // 录入
        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 88);
        // 重复录入即覆盖更新
        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 95);
        Grade g = s.gradeService().getByStudent("2023010101").get(0);
        assertEquals(95.0, g.getScore(), 1e-9);
        assertEquals(1, s.gradeService().getByStudent("2023010101").size());
    }

    @Test
    public void gpaIsCreditWeighted() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        s.courseService().addCourse("C001", "高等数学A", "张建国", 5.0, CourseCategory.COMPULSORY, "理学院", "周一 1-2节", "2024-2025-1");
        s.courseService().addCourse("C002", "大学英语(一)", "李慧敏", 4.0, CourseCategory.COMPULSORY, "外国语学院", "周三 3-4节", "2024-2025-1");

        // 高数 100 分（绩点 5.0 × 5 学分）+ 英语 60 分（绩点 1.0 × 4 学分）
        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 100);
        s.gradeService().saveGrade("2023010101", "C002", "2024-2025-1", 60);
        double expectedGpa = (5.0 * 5 + 1.0 * 4) / 9.0;
        assertEquals(expectedGpa, s.gradeService().gpa("2023010101"), 1e-9);
    }

    @Test
    public void semesterAverageAndImprovementComputed() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        s.courseService().addCourse("C001", "高等数学A", "张建国", 5.0, CourseCategory.COMPULSORY, "理学院", "周一 1-2节", "2024-2025-1");
        s.courseService().addCourse("C006", "数据结构", "王晨", 3.5, CourseCategory.COMPULSORY, "信息工程学院", "周三 1-2节", "2024-2025-2");

        s.gradeService().saveGrade("2023010101", "C001", "2024-2025-1", 70);
        s.gradeService().saveGrade("2023010101", "C006", "2024-2025-2", 90);

        assertEquals(70.0, s.gradeService().averageBySemester("2023010101").get("2024-2025-1"), 1e-9);
        assertEquals(90.0, s.gradeService().averageBySemester("2023010101").get("2024-2025-2"), 1e-9);
        assertEquals(20.0, s.gradeService().overallImprovement("2023010101"), 1e-9);
    }

    // ---------- 学生课程 / 学分统计 ----------

    @Test
    public void creditStatsSplitsByCategoryAndStatus() {
        Services s = Services.get();
        s.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        s.courseService().addCourse("C001", "高等数学A", "张建国", 5.0, CourseCategory.COMPULSORY, "理学院", "周一 1-2节", "2024-2025-1");
        s.courseService().addCourse("C007", "经济学原理", "周丽", 2.0, CourseCategory.ELECTIVE, "经济与管理学院", "周五 3-4节", "2024-2025-2");

        // 必修已修 5 学分；选修登记但未修 2 学分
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

        // 文件持久化：重新读取仍一致
        Enrollment e = s.enrollmentService().getByStudent("2023010101").stream()
                .filter(x -> x.getCourseId().equals("C001")).findFirst().orElse(null);
        assertTrue(e != null && e.isCompleted());
        assertFalse(s.enrollmentService().getByStudent("2023010101").stream()
                .anyMatch(x -> x.getCourseId().equals("C007") && x.isCompleted()));
    }
}
