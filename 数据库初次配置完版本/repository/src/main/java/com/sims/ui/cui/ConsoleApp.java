package com.sims.ui.cui;

import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.model.CreditStats;
import com.sims.model.DeleteRecord;
import com.sims.model.Enrollment;
import com.sims.model.Grade;
import com.sims.model.Student;
import com.sims.service.Services;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * CUI（命令行）控制台入口 —— 覆盖 Project 1 的 1.3 Software CUI Implementation。
 * 与 GUI 共用同一套 Service/DAO 层，体现“同一业务逻辑、多界面”的分层设计。
 * 任意层级输入 0 返回上级 / 退出，非法输入均有提示，不抛异常。
 */
public class ConsoleApp {

    private static final String LINE = "==========================================";

    private final Services services;
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleApp(Services services) {
        this.services = services;
        this.scanner = new Scanner(System.in, "UTF-8");
        this.out = System.out;
    }

    public void run() {
        out.println(LINE);
        out.println("  学生信息管理系统（CUI 控制台版）");
        out.println("  COMP603/ENSE600 · 1.3 初步实现");
        out.println(LINE);
        while (true) {
            out.println("\n主菜单：");
            out.println("  1. 学生管理    2. 成绩管理    3. 课程管理    4. 学生课程    0. 退出");
            int choice = readInt("请选择：");
            switch (choice) {
                case 1: studentMenu(); break;
                case 2: gradeMenu(); break;
                case 3: courseMenu(); break;
                case 4: enrollmentMenu(); break;
                case 0:
                    out.println("已退出系统。");
                    return;
                default:
                    out.println("无效选项，请重新输入。");
            }
        }
    }

    // ============ 学生管理 ============

    private void studentMenu() {
        while (true) {
            out.println("\n【学生管理】");
            out.println("  1. 查看全部    2. 增加学生信息    3. 删除学生信息    4. 搜索    5. 删除记录    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: listStudents(""); break;
                case 2: addStudent(); break;
                case 3: deleteStudent(); break;
                case 4: {
                    String kw = readLine("输入姓名/学号关键字：");
                    listStudents(kw);
                    break;
                }
                case 5: showDeleteLog(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void listStudents(String keyword) {
        List<Student> list = services.studentService().search(keyword);
        out.printf("%-12s %-8s %-4s %-16s %-10s %-12s%n", "学号", "姓名", "性别", "专业", "班级", "学院");
        out.println("----------------------------------------------------------------");
        for (Student s : list) {
            out.printf("%-12s %-8s %-4s %-16s %-10s %-12s%n",
                    s.getId(), s.getName(), s.getGender(), s.getMajor(), s.getClassName(), s.getCollege());
        }
        out.println("共 " + list.size() + " 名学生");
    }

    private void addStudent() {
        out.println("—— 增加学生信息（输入 * 取消）——");
        String id = readLine("学号：");
        if (isCancel(id)) return;
        String name = readLine("姓名：");
        if (isCancel(name)) return;
        String gender = readLine("性别（男/女）：");
        String major = readLine("专业：");
        String clazz = readLine("班级：");
        String college = readLine("学院：");
        String phone = readLine("联系方式：");
        String year = readLine("入学年份：");
        try {
            services.studentService().addStudent(id, name, gender, major, clazz, college, phone, year);
            out.println("✔ 已添加学生 " + name + "（" + id + "）");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteStudent() {
        out.println("—— 删除学生信息 ——");
        String id = readLine("学号（输入 * 取消）：");
        if (isCancel(id)) return;
        String reason = readLine("删除原因（判定，如：转学/退学/毕业/违规违纪 等）：");
        if (isCancel(reason)) return;
        try {
            services.studentService().deleteStudent(id, reason);
            out.println("✔ 已删除学号 " + id + "，原因：" + reason + "（其成绩与选课记录已级联删除）");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void showDeleteLog() {
        List<DeleteRecord> logs = services.studentService().getDeleteLog();
        out.printf("%-12s %-8s %-24s %-20s%n", "学号", "姓名", "删除原因", "删除时间");
        out.println("----------------------------------------------------------------");
        for (DeleteRecord r : logs) {
            out.printf("%-12s %-8s %-24s %-20s%n", r.getStudentId(), r.getStudentName(), r.getReason(), r.getTime());
        }
        if (logs.isEmpty()) {
            out.println("暂无删除记录");
        }
    }

    // ============ 成绩管理 ============

    private void gradeMenu() {
        while (true) {
            out.println("\n【成绩管理】");
            out.println("  1. 成绩明细    2. 录入成绩    3. 学期对比    4. 成绩总体涨幅    5. 绩点折算表    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: gradeDetails(); break;
                case 2: saveGrade(); break;
                case 3: semesterCompare(); break;
                case 4: overallImprovement(); break;
                case 5: gpaTable(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void gradeDetails() {
        String sid = readLine("学号：");
        if (isCancel(sid)) return;
        List<Grade> grades = services.gradeService().getByStudent(sid);
        if (grades.isEmpty()) {
            out.println("该生暂无成绩。");
            return;
        }
        out.printf("%-14s %-8s %-16s %-6s %-8s %-6s %-8s%n", "学期", "课程号", "课程名", "学分", "成绩", "绩点", "学分绩点");
        out.println("----------------------------------------------------------------------");
        for (Grade g : grades) {
            Course c = services.courseService().findById(g.getCourseId()).orElse(null);
            double gp = services.gradeService().toGradePoint(g.getScore());
            double cp = c == null ? 0 : gp * c.getCredit();
            out.printf("%-14s %-8s %-16s %-6.1f %-8.1f %-6.2f %-8.2f%n",
                    g.getSemester(), g.getCourseId(), c == null ? "?" : c.getCourseName(),
                    c == null ? 0 : c.getCredit(), g.getScore(), gp, cp);
        }
        out.printf("GPA：%.2f    平均分：%.2f    已获学分：%.1f%n",
                services.gradeService().gpa(sid),
                services.gradeService().averageScore(sid),
                services.gradeService().earnedCredits(sid));
    }

    private void saveGrade() {
        out.println("—— 录入成绩（重复录入即覆盖更新，输入 * 取消）——");
        String sid = readLine("学号：");
        if (isCancel(sid)) return;
        String cid = readLine("课程编号：");
        if (isCancel(cid)) return;
        String semester = readLine("学期（如 2025-2026-1）：");
        if (isCancel(semester)) return;
        String scoreText = readLine("成绩（0-100）：");
        if (isCancel(scoreText)) return;
        try {
            double score = Double.parseDouble(scoreText);
            Grade g = services.gradeService().saveGrade(sid, cid, semester, score);
            out.printf("✔ 已保存成绩：%s / %s / %s = %.1f 分，绩点 %.2f%n",
                    g.getStudentId(), g.getCourseId(), g.getSemester(), g.getScore(),
                    services.gradeService().toGradePoint(g.getScore()));
        } catch (NumberFormatException e) {
            out.println("✘ 成绩必须是数字。");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void semesterCompare() {
        String sid = readLine("学号（输入 * 表示总体）：");
        Map<String, Double> map = isCancel(sid)
                ? services.gradeService().averageBySemester(null)
                : services.gradeService().averageBySemester(sid);
        if (map.isEmpty()) {
            out.println("暂无成绩数据。");
            return;
        }
        out.println("各学期平均分：");
        map.forEach((sem, avg) -> out.printf("  %-14s %.2f 分%n", sem, avg));
        double imp = isCancel(sid)
                ? services.gradeService().overallImprovement(null)
                : services.gradeService().overallImprovement(sid);
        out.printf("成绩总体涨幅：%+.2f 分%n", imp);
    }

    private void overallImprovement() {
        Map<String, Double> map = services.gradeService().averageBySemester(null);
        if (map.size() < 2) {
            out.println("需要至少两个学期的数据才能计算总体涨幅。");
            return;
        }
        map.forEach((sem, avg) -> out.printf("  %-14s %.2f 分%n", sem, avg));
        out.printf("总体涨幅：%+.2f 分（末学期均分 − 首学期均分）%n",
                services.gradeService().overallImprovement(null));
    }

    private void gpaTable() {
        out.println("五分制绩点折算表（成绩 → 绩点）：");
        for (double s : new double[]{100, 95, 90, 85, 80, 75, 70, 65, 60, 59, 50}) {
            out.printf("  %.0f 分 → %.2f 绩点%n", s, services.gradeService().toGradePoint(s));
        }
        out.println("规则：90-100 → 4.0-5.0；80-89 → 3.0-3.9；70-79 → 2.0-2.9；60-69 → 1.0-1.9；<60 → 0");
    }

    // ============ 课程管理 ============

    private void courseMenu() {
        while (true) {
            out.println("\n【课程管理】");
            out.println("  1. 课程明细（总体概览）    2. 学期课表    3. 新增课程    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: listCourses(null, null); break;
                case 2: semesterSchedule(); break;
                case 3: addCourse(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void listCourses(String semester, CourseCategory category) {
        List<Course> list = services.courseService().filter(semester, category, "");
        out.printf("%-6s %-16s %-10s %-6s %-6s %-16s %-12s %-12s%n",
                "编号", "课程名称", "老师", "学分", "类别", "授课学院", "上课日期", "学期");
        out.println("----------------------------------------------------------------------------------------");
        for (Course c : list) {
            out.printf("%-6s %-16s %-10s %-6.1f %-6s %-16s %-12s %-12s%n",
                    c.getCourseId(), c.getCourseName(), c.getTeacher(), c.getCredit(),
                    c.getCategory() == null ? "" : c.getCategory().getLabel(),
                    c.getCollege(), c.getSchedule(), c.getSemester());
        }
        out.println("共 " + list.size() + " 门课程");
    }

    private void semesterSchedule() {
        List<String> sems = services.courseService().allSemesters();
        if (sems.isEmpty()) {
            out.println("暂无课程数据。");
            return;
        }
        out.println("可选学期：" + String.join("、", sems));
        String sem = readLine("学期编号：");
        if (isCancel(sem)) return;
        if (!sems.contains(sem)) {
            out.println("✘ 不存在的学期编号。");
            return;
        }
        out.println("—— 学期课表：" + sem + " ——");
        listCourses(sem, null);
    }

    private void addCourse() {
        out.println("—— 新增课程（输入 * 取消）——");
        String id = readLine("课程编号：");
        if (isCancel(id)) return;
        String name = readLine("课程名称：");
        if (isCancel(name)) return;
        String teacher = readLine("授课老师：");
        String creditText = readLine("学分：");
        if (isCancel(creditText)) return;
        String catText = readLine("课程类别（必修课/选修课）：");
        if (isCancel(catText)) return;
        String college = readLine("授课学院：");
        String schedule = readLine("上课日期（如 周一 1-2节）：");
        String semester = readLine("开课学期：");
        try {
            double credit = Double.parseDouble(creditText);
            CourseCategory cat = CourseCategory.fromLabel(catText);
            services.courseService().addCourse(id, name, teacher, credit, cat, college, schedule, semester);
            out.println("✔ 已添加课程 " + name);
        } catch (NumberFormatException e) {
            out.println("✘ 学分必须是数字。");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    // ============ 学生课程 ============

    private void enrollmentMenu() {
        while (true) {
            out.println("\n【学生课程】");
            out.println("  1. 学分总体概览/安排表    2. 选课登记    3. 切换已修/未修    4. 选课明细    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: creditOverview(); break;
                case 2: enroll(); break;
                case 3: toggleCompleted(); break;
                case 4: enrollments(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void creditOverview() {
        String sid = readLine("学号：");
        if (isCancel(sid)) return;
        CreditStats stats = services.enrollmentService().creditStats(sid);
        out.println("学分总体安排表：");
        out.printf("  %-8s %-10s %-10s %-10s%n", "类别", "已修学分", "未修学分", "计划学分");
        out.printf("  %-8s %-10.1f %-10.1f %-10.1f%n", "必修课", stats.getCompletedCompulsory(),
                stats.getUncompletedCompulsory(), stats.planCompulsory());
        out.printf("  %-8s %-10.1f %-10.1f %-10.1f%n", "选修课", stats.getCompletedElective(),
                stats.getUncompletedElective(), stats.planElective());
        out.printf("  %-8s %-10.1f %-10.1f %-10.1f%n", "合计", stats.completedTotal(),
                stats.uncompletedTotal(), stats.planTotal());
        out.printf("学分完成率：%.1f%%%n", stats.completionRate() * 100);
    }

    private void enroll() {
        String sid = readLine("学号（输入 * 取消）：");
        if (isCancel(sid)) return;
        String cid = readLine("课程编号：");
        if (isCancel(cid)) return;
        String semester = readLine("修读学期：");
        if (isCancel(semester)) return;
        try {
            services.enrollmentService().enroll(sid, cid, semester);
            out.println("✔ 已登记选课（默认未修，可在“切换已修/未修”中更新）");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void toggleCompleted() {
        String sid = readLine("学号（输入 * 取消）：");
        if (isCancel(sid)) return;
        String cid = readLine("课程编号：");
        if (isCancel(cid)) return;
        String semester = readLine("学期：");
        if (isCancel(semester)) return;
        try {
            Enrollment e = services.enrollmentService().getByStudent(sid).stream()
                    .filter(x -> x.getCourseId().equals(cid) && x.getSemester().equals(semester))
                    .findFirst().orElse(null);
            if (e == null) {
                out.println("✘ 未找到该选课记录，请先选课登记。");
                return;
            }
            services.enrollmentService().setCompleted(sid, cid, semester, !e.isCompleted());
            out.println("✔ 已更新为：" + (!e.isCompleted() ? "已修" : "未修"));
        } catch (IllegalArgumentException ex) {
            out.println("✘ " + ex.getMessage());
        }
    }

    private void enrollments() {
        String sid = readLine("学号：");
        if (isCancel(sid)) return;
        List<Enrollment> list = services.enrollmentService().getByStudent(sid);
        if (list.isEmpty()) {
            out.println("该生暂无选课记录。");
            return;
        }
        out.printf("%-14s %-6s %-16s %-6s %-6s %-6s%n", "学期", "课程号", "课程名", "学分", "类别", "状态");
        out.println("----------------------------------------------------------------");
        for (Enrollment e : list) {
            Course c = services.courseService().findById(e.getCourseId()).orElse(null);
            out.printf("%-14s %-6s %-16s %-6.1f %-6s %-6s%n",
                    e.getSemester(), e.getCourseId(),
                    c == null ? "?" : c.getCourseName(),
                    c == null ? 0 : c.getCredit(),
                    c == null || c.getCategory() == null ? "" : c.getCategory().getLabel(),
                    e.isCompleted() ? "已修" : "未修");
        }
    }

    // ============ 输入工具 ============

    private int readInt(String prompt) {
        while (true) {
            out.print(prompt);
            if (!scanner.hasNextLine()) return 0;
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                out.println("✘ 请输入数字。");
            }
        }
    }

    private String readLine(String prompt) {
        out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    private boolean isCancel(String s) {
        return "*".equals(s);
    }
}
