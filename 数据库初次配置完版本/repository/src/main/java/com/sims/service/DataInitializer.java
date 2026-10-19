package com.sims.service;

import com.sims.model.Course;
import com.sims.model.CourseCategory;

import java.util.List;
import java.util.Locale;

/**
 * 演示数据初始化：首次运行（数据文件为空）时写入一组示例数据，
 * 使系统开箱即用、无需任何手工配置。
 */
public final class DataInitializer {

    private DataInitializer() {
    }

    /** 若学生数据为空则写入演示数据 */
    public static void seedIfEmpty(Services services) {
        services.transaction(() -> {
        if (!services.studentService().getAll().isEmpty()
                || !services.courseService().getAll().isEmpty()
                || !services.gradeService().getAll().isEmpty()
                || !services.enrollmentService().getAll().isEmpty()
                || !services.studentService().getDeleteLog().isEmpty()) {
            return null;
        }
        seedStudents(services);
        seedCourses(services);
        seedEnrollmentsAndGrades(services);
        return null;
        });
    }

    private static void seedStudents(Services services) {
        services.studentService().addStudent("2023010101", "张伟", "男", "计算机科学与技术", "计科2301", "信息工程学院", "13800000001", "2023");
        services.studentService().addStudent("2023010102", "李娜", "女", "计算机科学与技术", "计科2301", "信息工程学院", "13800000002", "2023");
        services.studentService().addStudent("2023010103", "王芳", "女", "软件工程", "软工2301", "信息工程学院", "13800000003", "2023");
        services.studentService().addStudent("2023010104", "刘洋", "男", "软件工程", "软工2301", "信息工程学院", "13800000004", "2023");
        services.studentService().addStudent("2023010105", "陈静", "女", "数据科学与大数据技术", "数据2301", "信息工程学院", "13800000005", "2023");
        services.studentService().addStudent("2023010106", "赵磊", "男", "数据科学与大数据技术", "数据2301", "信息工程学院", "13800000006", "2023");
    }

    private static void seedCourses(Services services) {
        add(services, "C001", "高等数学A", "张建国", 5.0, CourseCategory.COMPULSORY, "理学院", "周一 1-2节", "2024-2025-1");
        add(services, "C002", "大学英语(一)", "李慧敏", 4.0, CourseCategory.COMPULSORY, "外国语学院", "周三 3-4节", "2024-2025-1");
        add(services, "C003", "程序设计基础", "王晨", 3.0, CourseCategory.COMPULSORY, "信息工程学院", "周五 1-2节", "2024-2025-1");
        add(services, "C004", "线性代数", "张建国", 2.5, CourseCategory.COMPULSORY, "理学院", "周四 5-6节", "2024-2025-2");
        add(services, "C005", "大学物理B", "陈志强", 4.0, CourseCategory.COMPULSORY, "理学院", "周二 3-4节", "2024-2025-2");
        add(services, "C006", "数据结构", "王晨", 3.5, CourseCategory.COMPULSORY, "信息工程学院", "周三 1-2节", "2024-2025-2");
        add(services, "C007", "经济学原理", "周丽", 2.0, CourseCategory.ELECTIVE, "经济与管理学院", "周五 3-4节", "2024-2025-2");
        add(services, "C008", "数字图像处理", "刘博", 2.5, CourseCategory.ELECTIVE, "信息工程学院", "周四 7-8节", "2025-2026-1");
        add(services, "C009", "数据库原理", "刘博", 3.0, CourseCategory.COMPULSORY, "信息工程学院", "周一 3-4节", "2025-2026-1");
        add(services, "C010", "软件工程", "王晨", 2.5, CourseCategory.COMPULSORY, "信息工程学院", "周二 5-6节", "2025-2026-1");
    }

    private static void add(Services services, String id, String name, String teacher, double credit,
                            CourseCategory category, String college, String schedule, String semester) {
        services.courseService().addCourse(id, name, teacher, credit, category, college, schedule, semester);
    }

    /** 为每个学生登记全部课程并录入成绩；个别课程保持“未修”以展示学分统计 */
    private static void seedEnrollmentsAndGrades(Services services) {
        List<String> students = services.studentService().getAll().stream()
                .map(s -> s.getId()).collect(java.util.stream.Collectors.toList());
        List<Course> courses = services.courseService().getAll();

        // 成绩模板：每个学生 × 每门课程（C008 数字图像处理留作“未修”示例）
        double[][] scoreTable = {
                {88, 79, 91, 85, 76, 82, 90, 0, 86, 0},   // 张伟
                {92, 85, 78, 88, 81, 79, 86, 0, 90, 0},   // 李娜
                {75, 82, 86, 70, 88, 84, 79, 0, 77, 0},   // 王芳
                {68, 74, 81, 76, 72, 88, 85, 0, 80, 0},   // 刘洋
                {90, 88, 95, 92, 87, 90, 83, 0, 93, 0},   // 陈静
                {81, 77, 83, 74, 79, 76, 72, 0, 84, 0}    // 赵磊
        };

        for (int si = 0; si < students.size(); si++) {
            String studentId = students.get(si);
            for (int ci = 0; ci < courses.size(); ci++) {
                Course c = courses.get(ci);
                double score = scoreTable[si][ci];
                // 登记选课
                services.enrollmentService().enroll(studentId, c.getCourseId(), c.getSemester());
                if (score > 0) {
                    // 已修：标记完成并录入成绩
                    services.enrollmentService().setCompleted(studentId, c.getCourseId(), c.getSemester(), true);
                    services.gradeService().saveGrade(studentId, c.getCourseId(), c.getSemester(), score);
                }
                // score == 0 → 保持未修（如 C008 数字图像处理、C010 软件工程）
            }
        }
        System.out.println(String.format(Locale.ROOT,
                "[SIMS] 演示数据已初始化：%d 名学生、%d 门课程", students.size(), courses.size()));
    }
}
