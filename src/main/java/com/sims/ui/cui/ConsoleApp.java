package com.sims.ui.cui;

import com.sims.model.ClassInfo;
import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.model.CreditStats;
import com.sims.model.DeleteRecord;
import com.sims.model.Enrollment;
import com.sims.model.Grade;
import com.sims.model.RewardPunishment;
import com.sims.model.Student;
import com.sims.service.Services;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * CUI（命令行）控制台入口 —— Project 1 的 1.3 Software CUI Implementation。
 * 所有查询均采用「学院 → 专业 → 班级 级联编号菜单 + 模块搜索点」的方式，不再使用打字搜索。
 */
public class ConsoleApp {

    private static final String LINE = "==========================================";
    private static final String[] GENDERS = {"男", "女"};
    private static final String[] STATUSES = {"在读", "休学", "毕业"};
    private static final String[] POLITICAL = {"共青团员", "群众", "中共党员", "其他"};

    private final Services services;
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleApp(Services services) {
        this.services = services;
        this.scanner = new Scanner(System.in, "UTF-8");
        this.out = System.out;
    }

    public void run() {
        try { runSession(); } catch (EndOfInput ex) { out.println("\n输入结束，已退出系统。"); }
    }
    private void runSession() {
        out.println(LINE);
        out.println("  学生信息管理系统（CUI 控制台版）");
        out.println("  COMP603/ENSE600 · Project 1（CUI）");
        out.println(LINE);
        while (true) {
            out.println("\n主菜单：");
            out.println("  1. 学生管理    2. 成绩管理    3. 课程管理    4. 学生课程");
            out.println("  5. 奖惩信息    6. 班级概览    0. 退出");
            int choice = readInt("请选择：");
            switch (choice) {
                case 1: studentMenu(); break;
                case 2: gradeMenu(); break;
                case 3: courseMenu(); break;
                case 4: enrollmentMenu(); break;
                case 5: rewardMenu(); break;
                case 6: classOverview(); break;
                case 0:
                    out.println("已退出系统。");
                    return;
                default:
                    out.println("无效选项，请重新输入。");
            }
        }
    }

    // ================= 级联下拉选择工具 =================

    /** 编号选择菜单：0 = 全部（allowAll=true）或 返回（allowAll=false），返回 "" */
    private String selectOption(String label, List<String> options, boolean allowAll) {
        if (options.isEmpty()) {
            out.println("（无" + label + "数据）");
            return "";
        }
        out.println("请选择" + label + "（0=" + (allowAll ? "全部" : "返回") + "）：");
        for (int i = 0; i < options.size(); i++) {
            out.printf("  %d. %s%n", i + 1, options.get(i));
        }
        int c = readInt("请选择：");
        if (c == 0) {
            return "";
        }
        if (c < 1 || c > options.size()) {
            out.println("无效选项" + (allowAll ? "，按全部处理" : ""));
            return "";
        }
        return options.get(c - 1);
    }

    /** 单选（必选）菜单 */
    private String selectFrom(String label, String[] options) {
        out.println("请选择" + label + "：");
        for (int i = 0; i < options.length; i++) {
            out.printf("  %d. %s%n", i + 1, options[i]);
        }
        int c = readInt("请选择：");
        if (c < 1 || c > options.length) {
            out.println("无效选项，使用 " + options[0]);
            return options[0];
        }
        return options[c - 1];
    }

    /** 级联选择：学院 → 专业 → 班级，返回 {college, major, className}（空=全部） */
    private String[] selectScope() {
        String college = selectOption("学院", services.studentService().allColleges(), true);
        String major = selectOption("专业", services.studentService().allMajors(college), true);
        String className = selectOption("班级", services.studentService().allClasses(college, major), true);
        return new String[]{college, major, className};
    }

    /** 级联选择后，再从编号名单中选出一个学生，返回学号；取消返回 null */
    private String selectStudentId() {
        String[] scope = selectScope();
        List<Student> students = services.studentService().filterByGroup(scope[0], scope[1], scope[2]);
        if (students.isEmpty()) {
            out.println("该范围内没有学生");
            return null;
        }
        out.println("请选择学生（0=返回）：");
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            out.printf("  %d. %s %s（%s）%n", i + 1, s.getId(), s.getName(), s.getClassName());
        }
        int c = readInt("请选择：");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > students.size()) {
            out.println("无效选项");
            return null;
        }
        return students.get(c - 1).getId();
    }

    private String selectSemester(boolean allowAll) {
        List<String> sems = services.courseService().allSemesters();
        if (sems.isEmpty()) {
            sems = services.gradeService().allSemesters();
        }
        return selectOption("学期", sems, allowAll);
    }

    private String selectCourseId() {
        List<Course> courses = services.courseService().getAll();
        if (courses.isEmpty()) {
            out.println("暂无课程");
            return null;
        }
        out.println("请选择课程（0=返回）：");
        for (int i = 0; i < courses.size(); i++) {
            Course c = courses.get(i);
            out.printf("  %d. %s %s（%.1f学分）%n", i + 1, c.getCourseId(), c.getCourseName(), c.getCredit());
        }
        int c = readInt("请选择：");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > courses.size()) {
            out.println("无效选项");
            return null;
        }
        return courses.get(c - 1).getCourseId();
    }

    private Enrollment selectEnrollment(String sid) {
        List<Enrollment> list = services.enrollmentService().getByStudent(sid);
        if (list.isEmpty()) {
            out.println("该生暂无选课记录");
            return null;
        }
        out.println("请选择选课记录（0=返回）：");
        for (int i = 0; i < list.size(); i++) {
            Enrollment e = list.get(i);
            Course c = services.courseService().findById(e.getCourseId()).orElse(null);
            out.printf("  %d. %s %s %s（%s）%n", i + 1, e.getSemester(), e.getCourseId(),
                    c == null ? "?" : c.getCourseName(), e.isCompleted() ? "已修" : "未修");
        }
        int c = readInt("请选择：");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > list.size()) {
            out.println("无效选项");
            return null;
        }
        return list.get(c - 1);
    }

    private RewardPunishment selectReward() {
        List<RewardPunishment> list = services.rewardPunishmentService().getAll();
        if (list.isEmpty()) {
            out.println("暂无奖惩记录");
            return null;
        }
        out.println("请选择奖惩记录（0=返回）：");
        for (int i = 0; i < list.size(); i++) {
            RewardPunishment r = list.get(i);
            out.printf("  %d. %s %s %s（%s）%n", i + 1, r.getId(), r.getType(), r.getTitle(), r.getStudentId());
        }
        int c = readInt("请选择：");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > list.size()) {
            out.println("无效选项");
            return null;
        }
        return list.get(c - 1);
    }

    private String editField(String label, String current) {
        out.print(label + "（当前：" + (current == null || current.isEmpty() ? "空" : current) + "，回车保持不变）：");
        String line = nextInput();
        return line.isEmpty() ? current : line;
    }

    private boolean confirm(String msg) {
        out.print(msg + "（输入 y 确认）：");
        String line = nextInput();
        return "y".equalsIgnoreCase(line) || "yes".equalsIgnoreCase(line);
    }

    // ================= 学生管理 =================

    private void studentMenu() {
        while (true) {
            out.println("\n【学生管理】");
            out.println("  1. 查询学生    2. 增加学生信息    3. 修改学生信息    4. 删除学生信息    5. 删除记录    6. 统计概览    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: queryStudents(); break;
                case 2: addStudent(); break;
                case 3: editStudent(); break;
                case 4: deleteStudent(); break;
                case 5: showDeleteLog(); break;
                case 6: studentStats(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void queryStudents() {
        String[] scope = selectScope();
        List<Student> list = services.studentService().filterByGroup(scope[0], scope[1], scope[2]);
        printStudents(list);
    }

    private void printStudents(List<Student> list) {
        out.printf("%-12s %-6s %-4s %-4s %-6s %-10s %-12s %-16s %-10s %-6s%n",
                "学号", "姓名", "性别", "民族", "政治面貌", "出生日期", "班级", "专业", "学院", "学籍状态");
        out.println(LINE);
        for (Student s : list) {
            out.printf("%-12s %-6s %-4s %-4s %-6s %-10s %-12s %-16s %-10s %-6s%n",
                    s.getId(), s.getName(), s.getGender(), s.getEthnicity(), s.getPoliticalStatus(),
                    s.getBirthDate(), s.getClassName(), s.getMajor(), s.getCollege(), s.getEnrollmentStatus());
        }
        out.println("共 " + list.size() + " 名学生");
    }

    private void addStudent() {
        out.println("—— 增加学生信息（输入 * 取消）——");
        String id = readLine("学号：");
        if (isCancel(id)) return;
        String name = readLine("姓名：");
        if (isCancel(name)) return;
        String gender = selectFrom("性别", GENDERS);
        String ethnicity = readLine("民族：");
        if (isCancel(ethnicity)) return;
        String political = selectFrom("政治面貌", POLITICAL);
        String birthDate = readLine("出生日期（如 2005-03-12）：");
        if (isCancel(birthDate)) return;
        String major = readLine("专业：");
        String className = readLine("班级：");
        String college = readLine("学院：");
        String phone = readLine("联系方式：");
        String year = readLine("入学年份：");
        String status = selectFrom("学籍状态", STATUSES);
        try {
            services.studentService().addStudent(id, name, gender, ethnicity, political, birthDate,
                    major, className, college, phone, year, status);
            out.println("✔ 已添加学生 " + name + "（" + id + "）");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void editStudent() {
        String id = selectStudentId();
        if (id == null) return;
        Student s = services.studentService().findById(id).orElse(null);
        if (s == null) {
            out.println("✘ 学生不存在");
            return;
        }
        out.println("—— 修改学生信息（回车保持原值，输入 * 取消）——");
        String name = editField("姓名", s.getName());
        if (isCancel(name)) return;
        String gender = editField("性别", s.getGender());
        String ethnicity = editField("民族", s.getEthnicity());
        String political = editField("政治面貌", s.getPoliticalStatus());
        String birthDate = editField("出生日期", s.getBirthDate());
        String major = editField("专业", s.getMajor());
        String className = editField("班级", s.getClassName());
        String college = editField("学院", s.getCollege());
        String phone = editField("联系方式", s.getPhone());
        String year = editField("入学年份", s.getEnrollYear());
        String status = editField("学籍状态", s.getEnrollmentStatus());
        try {
            services.studentService().updateStudent(id, name, gender, ethnicity, political, birthDate,
                    major, className, college, phone, year, status);
            out.println("✔ 已修改学生 " + name);
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteStudent() {
        String id = selectStudentId();
        if (id == null) return;
        String reason = readLine("删除原因（判定，如：转学/退学/毕业/违规违纪）：");
        if (isCancel(reason)) return;
        try {
            services.studentService().deleteStudent(id, reason);
            out.println("✔ 已删除学号 " + id + "，原因：" + reason + "（成绩/选课/奖惩已级联删除）");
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

    // ================= 成绩管理 =================

    private void gradeMenu() {
        while (true) {
            out.println("\n【成绩管理】");
            out.println("  1. 查询成绩    2. 成绩明细    3. 录入成绩    4. 修改成绩");
            out.println("  5. 删除成绩    6. 学期对比    7. 成绩总体涨幅    8. 绩点折算表    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: queryGrades(); break;
                case 2: gradeDetails(); break;
                case 3: saveGrade(); break;
                case 4: editGrade(); break;
                case 5: deleteGrade(); break;
                case 6: semesterCompare(); break;
                case 7: overallImprovement(); break;
                case 8: gpaTable(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void queryGrades() {
        String[] scope = selectScope();
        String semester = selectSemester(true);
        List<Grade> grades = services.gradeService().queryByGroup(scope[0], scope[1], scope[2], semester);
        printGrades(grades);
    }

    private void printGrades(List<Grade> grades) {
        out.printf("%-12s %-6s %-16s %-6s %-8s %-6s %-8s%n", "学号", "课程号", "课程名", "学分", "成绩", "绩点", "学分绩点");
        out.println("---------------------------------------------------------------");
        for (Grade g : grades) {
            Course c = services.courseService().findById(g.getCourseId()).orElse(null);
            double gp = services.gradeService().toGradePoint(g.getScore());
            double cp = c == null ? 0 : gp * c.getCredit();
            out.printf("%-12s %-6s %-16s %-6.1f %-8.1f %-6.2f %-8.2f%n",
                    g.getStudentId(), g.getCourseId(), c == null ? "?" : c.getCourseName(),
                    c == null ? 0 : c.getCredit(), g.getScore(), gp, cp);
        }
        out.println("共 " + grades.size() + " 条成绩");
    }

    private void gradeDetails() {
        String sid = selectStudentId();
        if (sid == null) return;
        String semester = selectSemester(true);
        List<Grade> grades = services.gradeService().getByStudent(sid);
        if (!semester.isEmpty()) {
            String s2 = semester;
            grades = grades.stream().filter(g -> g.getSemester().equals(s2)).collect(java.util.stream.Collectors.toList());
        }
        if (grades.isEmpty()) {
            out.println("该生暂无成绩。");
            return;
        }
        printGrades(grades);
        out.printf("GPA：%.2f    平均分：%.2f    已获学分：%.1f%n",
                services.gradeService().gpa(sid),
                services.gradeService().averageScore(sid),
                services.gradeService().earnedCredits(sid));
    }

    private void saveGrade() {
        out.println("—— 录入成绩（重复录入即覆盖更新）——");
        String sid = selectStudentId();
        if (sid == null) return;
        String cid = selectCourseId();
        if (cid == null) return;
        String semester = selectSemester(false);
        if (semester.isEmpty()) {
            out.println("已取消");
            return;
        }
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

    private void editGrade() {
        String sid = selectStudentId();
        if (sid == null) return;
        List<Grade> grades = services.gradeService().getByStudent(sid);
        if (grades.isEmpty()) {
            out.println("该生暂无成绩");
            return;
        }
        out.println("请选择要修改的成绩记录（0=返回）：");
        for (int i = 0; i < grades.size(); i++) {
            Grade g = grades.get(i);
            Course c = services.courseService().findById(g.getCourseId()).orElse(null);
            out.printf("  %d. %s %s %s = %.1f%n", i + 1, g.getSemester(), g.getCourseId(),
                    c == null ? "?" : c.getCourseName(), g.getScore());
        }
        int c = readInt("请选择：");
        if (c == 0) return;
        if (c < 1 || c > grades.size()) {
            out.println("无效选项");
            return;
        }
        Grade g = grades.get(c - 1);
        String scoreText = readLine("新成绩（0-100，原 " + g.getScore() + "）：");
        if (isCancel(scoreText)) return;
        try {
            double score = Double.parseDouble(scoreText);
            services.gradeService().updateGrade(g.getStudentId(), g.getCourseId(), g.getSemester(), score);
            out.println("✔ 已修改成绩");
        } catch (NumberFormatException e) {
            out.println("✘ 成绩必须是数字。");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteGrade() {
        String sid = selectStudentId();
        if (sid == null) return;
        List<Grade> grades = services.gradeService().getByStudent(sid);
        if (grades.isEmpty()) {
            out.println("该生暂无成绩");
            return;
        }
        out.println("请选择要删除的成绩记录（0=返回）：");
        for (int i = 0; i < grades.size(); i++) {
            Grade g = grades.get(i);
            Course c = services.courseService().findById(g.getCourseId()).orElse(null);
            out.printf("  %d. %s %s %s = %.1f%n", i + 1, g.getSemester(), g.getCourseId(),
                    c == null ? "?" : c.getCourseName(), g.getScore());
        }
        int c = readInt("请选择：");
        if (c == 0) return;
        if (c < 1 || c > grades.size()) {
            out.println("无效选项");
            return;
        }
        Grade g = grades.get(c - 1);
        if (confirm("确定删除该成绩记录？")) {
            services.gradeService().deleteGrade(g.getStudentId(), g.getCourseId(), g.getSemester());
            out.println("✔ 已删除成绩");
        }
    }

    private void semesterCompare() {
        String sid = selectStudentId();
        if (sid == null) return;
        Map<String, Double> map = services.gradeService().averageBySemester(sid);
        if (map.isEmpty()) {
            out.println("暂无成绩数据。");
            return;
        }
        out.println("各学期平均分：");
        map.forEach((sem, avg) -> out.printf("  %-14s %.2f 分%n", sem, avg));
        out.printf("成绩总体涨幅：%+.2f 分%n", services.gradeService().overallImprovement(sid));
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

    // ================= 课程管理 =================

    private void courseMenu() {
        while (true) {
            out.println("\n【课程管理】");
            out.println("  1. 查询课程表    2. 学期课表    3. 新增课程    4. 修改课程    5. 删除课程    6. 课程统计    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: queryCourses(); break;
                case 2: semesterSchedule(); break;
                case 3: addCourse(); break;
                case 4: editCourse(); break;
                case 5: deleteCourse(); break;
                case 6: courseStats(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void queryCourses() {
        String college = selectOption("授课学院", services.courseService().allColleges(), true);
        String semester = selectSemester(true);
        List<Course> list = services.courseService().queryByCollegeAndSemester(college, semester);
        printCourses(list);
    }

    private void printCourses(List<Course> list) {
        out.printf("%-6s %-16s %-8s %-6s %-6s %-14s %-12s %-12s%n",
                "编号", "课程名称", "老师", "学分", "类别", "授课学院", "上课日期", "学期");
        out.println("-------------------------------------------------------------------------");
        for (Course c : list) {
            out.printf("%-6s %-16s %-8s %-6.1f %-6s %-14s %-12s %-12s%n",
                    c.getCourseId(), c.getCourseName(), c.getTeacher(), c.getCredit(),
                    c.getCategory() == null ? "" : c.getCategory().getLabel(),
                    c.getCollege(), c.getSchedule(), c.getSemester());
        }
        out.println("共 " + list.size() + " 门课程");
    }

    private void semesterSchedule() {
        String sem = selectSemester(false);
        if (sem.isEmpty()) {
            out.println("已取消");
            return;
        }
        out.println("—— 学期课表：" + sem + " ——");
        printCourses(services.courseService().getSemesterSchedule(sem));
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

    private void editCourse() {
        String cid = selectCourseId();
        if (cid == null) return;
        Course c = services.courseService().findById(cid).orElse(null);
        if (c == null) {
            out.println("✘ 课程不存在");
            return;
        }
        out.println("—— 修改课程（回车保持原值）——");
        String name = editField("课程名称", c.getCourseName());
        String teacher = editField("授课老师", c.getTeacher());
        String creditText = editField("学分", String.valueOf(c.getCredit()));
        String catText = editField("课程类别(必修课/选修课)", c.getCategory() == null ? "" : c.getCategory().getLabel());
        String college = editField("授课学院", c.getCollege());
        String schedule = editField("上课日期", c.getSchedule());
        String semester = editField("开课学期", c.getSemester());
        try {
            double credit = Double.parseDouble(creditText);
            CourseCategory cat = CourseCategory.fromLabel(catText);
            services.courseService().updateCourse(cid, name, teacher, credit, cat, college, schedule, semester);
            out.println("✔ 已修改课程 " + name);
        } catch (NumberFormatException e) {
            out.println("✘ 学分必须是数字。");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteCourse() {
        String cid = selectCourseId();
        if (cid == null) return;
        if (confirm("确定删除课程？相关成绩与选课记录将一并删除。")) {
            try {
                services.courseService().deleteCourse(cid);
                out.println("✔ 已删除课程");
            } catch (IllegalArgumentException e) {
                out.println("✘ " + e.getMessage());
            }
        }
    }

    // ================= 学生课程 =================

    private void enrollmentMenu() {
        while (true) {
            out.println("\n【学生课程】");
            out.println("  1. 查询选课    2. 学分概览    3. 选课登记    4. 切换已修/未修    5. 取消选课    6. 学分统计    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: queryEnrollments(); break;
                case 2: creditOverview(); break;
                case 3: enroll(); break;
                case 4: toggleCompleted(); break;
                case 5: unenroll(); break;
                case 6: enrollmentStats(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void queryEnrollments() {
        String[] scope = selectScope();
        String semester = selectSemester(true);
        List<Enrollment> list = services.enrollmentService().queryByGroup(scope[0], scope[1], scope[2], semester);
        printEnrollments(list);
    }

    private void printEnrollments(List<Enrollment> list) {
        out.printf("%-12s %-12s %-6s %-16s %-6s %-6s%n", "学号", "学期", "课程号", "课程名", "学分", "状态");
        out.println("----------------------------------------------------------------");
        for (Enrollment e : list) {
            Course c = services.courseService().findById(e.getCourseId()).orElse(null);
            out.printf("%-12s %-12s %-6s %-16s %-6.1f %-6s%n",
                    e.getStudentId(), e.getSemester(), e.getCourseId(),
                    c == null ? "?" : c.getCourseName(),
                    c == null ? 0 : c.getCredit(),
                    e.isCompleted() ? "已修" : "未修");
        }
        out.println("共 " + list.size() + " 条选课记录");
    }

    private void creditOverview() {
        String sid = selectStudentId();
        if (sid == null) return;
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
        String sid = selectStudentId();
        if (sid == null) return;
        String cid = selectCourseId();
        if (cid == null) return;
        String semester = selectSemester(false);
        if (semester.isEmpty()) {
            out.println("已取消");
            return;
        }
        try {
            services.enrollmentService().enroll(sid, cid, semester);
            out.println("✔ 已登记选课（默认未修，可在“切换已修/未修”中更新）");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void toggleCompleted() {
        String sid = selectStudentId();
        if (sid == null) return;
        Enrollment e = selectEnrollment(sid);
        if (e == null) return;
        services.enrollmentService().setCompleted(sid, e.getCourseId(), e.getSemester(), !e.isCompleted());
        out.println("✔ 已更新为：" + (!e.isCompleted() ? "已修" : "未修"));
    }

    private void unenroll() {
        String sid = selectStudentId();
        if (sid == null) return;
        Enrollment e = selectEnrollment(sid);
        if (e == null) return;
        if (confirm("确定取消该选课记录？")) {
            services.enrollmentService().deleteEnrollment(sid, e.getCourseId(), e.getSemester());
            out.println("✔ 已取消选课");
        }
    }

    // ================= 奖惩信息 =================

    private void rewardMenu() {
        while (true) {
            out.println("\n【奖惩信息】");
            out.println("  1. 查询奖惩    2. 新增奖惩记录    3. 修改奖惩记录    4. 删除奖惩记录    5. 奖惩统计    0. 返回");
            int c = readInt("请选择：");
            switch (c) {
                case 1: queryRewards(); break;
                case 2: addReward(); break;
                case 3: editReward(); break;
                case 4: deleteReward(); break;
                case 5: rewardStats(); break;
                case 0: return;
                default: out.println("无效选项。");
            }
        }
    }

    private void queryRewards() {
        String[] scope = selectScope();
        String type = selectOption("类型", services.rewardPunishmentService().allTypes(), true);
        String year = selectOption("学年", services.rewardPunishmentService().allAcademicYears(), true);
        List<RewardPunishment> list = services.rewardPunishmentService()
                .queryByGroup(scope[0], scope[1], scope[2], type, year);
        printRewards(list);
    }

    private void printRewards(List<RewardPunishment> list) {
        out.printf("%-6s %-12s %-6s %-16s %-8s %-10s %-12s %-12s%n",
                "编号", "学号", "类型", "名称/奖项", "等级", "金额/学分", "学年", "日期");
        out.println("-------------------------------------------------------------------------");
        for (RewardPunishment r : list) {
            out.printf("%-6s %-12s %-6s %-16s %-8s %-10s %-12s %-12s%n",
                    r.getId(), r.getStudentId(), r.getType(), r.getTitle(), r.getLevel(),
                    r.getAmount(), r.getAcademicYear(), r.getDate());
        }
        out.println("共 " + list.size() + " 条记录");
    }

    private void addReward() {
        out.println("—— 新增奖惩记录（输入 * 取消）——");
        String sid = selectStudentId();
        if (sid == null) return;
        String type = selectFrom("类型", new String[]{"奖学金", "竞赛获奖", "处分"});
        String title = readLine("名称/奖项：");
        if (isCancel(title)) return;
        String level = readLine("等级（可空）：");
        String amount = readLine("金额或学分（可空）：");
        String year = readLine("学年（如 2024-2025）：");
        String date = readLine("日期（如 2024-12-01）：");
        String note = readLine("事由/备注（可空）：");
        try {
            services.rewardPunishmentService().add(sid, type, title, level, amount, year, date, note);
            out.println("✔ 已新增奖惩记录");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void editReward() {
        RewardPunishment r = selectReward();
        if (r == null) return;
        out.println("—— 修改奖惩记录（回车保持原值）——");
        String studentId = editField("学号", r.getStudentId());
        String type = editField("类型(处分/奖学金/竞赛获奖)", r.getType());
        String title = editField("名称/奖项", r.getTitle());
        String level = editField("等级", r.getLevel());
        String amount = editField("金额/学分", r.getAmount());
        String year = editField("学年", r.getAcademicYear());
        String date = editField("日期", r.getDate());
        String note = editField("事由/备注", r.getNote());
        try {
            services.rewardPunishmentService().update(r.getId(), studentId, type, title, level, amount, year, date, note);
            out.println("✔ 已修改奖惩记录");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteReward() {
        RewardPunishment r = selectReward();
        if (r == null) return;
        if (confirm("确定删除该奖惩记录？")) {
            services.rewardPunishmentService().delete(r.getId());
            out.println("✔ 已删除奖惩记录");
        }
    }

    // ================= 班级概览 =================

    private void classOverview() {
        List<String> classNames = services.classInfoService().allClassNames();
        if (classNames.isEmpty()) {
            out.println("暂无班级数据");
            return;
        }
        String className = selectOption("班级", classNames, false);
        if (className.isEmpty()) {
            return;
        }
        ClassInfo info = services.classInfoService().findByClassName(className).orElse(null);
        if (info == null) {
            out.println("✘ 班级不存在");
            return;
        }
        out.println("\n班级：" + info.getClassName());
        out.println("班主任：" + info.getHeadTeacher());
        out.println("辅导员：" + info.getCounselor());
        out.println("联系电话：" + info.getPhone());
        List<Student> roster = services.classInfoService().roster(className);
        out.println("\n学生名单：");
        out.printf("%-12s %-6s %-4s %-6s %-12s%n", "学号", "姓名", "性别", "班级", "联系方式");
        out.println("---------------------------------------------");
        for (Student s : roster) {
            out.printf("%-12s %-6s %-4s %-6s %-12s%n",
                    s.getId(), s.getName(), s.getGender(), s.getClassName(), s.getPhone());
        }
        out.println("共 " + roster.size() + " 名学生");
    }

    // ================= 统计（文本版，与 GUI 图表对应） =================

    private void studentStats() {
        out.println("—— 学生统计 ——");
        printDistribution("性别分布", services.reportService().studentGenderDistribution());
        printDistribution("专业分布", services.reportService().studentsByMajor());
        printDistribution("学籍状态分布", services.reportService().studentsByEnrollmentStatus());
    }

    private void courseStats() {
        out.println("—— 课程统计 ——");
        printDistribution("各学院课程数", services.reportService().coursesByCollege());
        printDistribution("课程类别分布", services.reportService().coursesByCategory());
        printDistribution("各学期课程数", services.reportService().coursesBySemester());
    }

    private void enrollmentStats() {
        out.println("—— 学分统计（全系合计）——");
        printDoubleDistribution("学分构成", services.reportService().creditSummary());
    }

    private void rewardStats() {
        out.println("—— 奖惩统计 ——");
        printDistribution("奖惩类型分布", services.reportService().rewardsByType());
        printDistribution("各班级奖惩数", services.reportService().rewardsByClass());
    }

    private void printDistribution(String title, Map<String, Integer> data) {
        int total = data.values().stream().mapToInt(Integer::intValue).sum();
        out.println("  " + title + "：");
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            double pct = total == 0 ? 0 : e.getValue() * 100.0 / total;
            out.printf("    %-16s %4d（%.1f%%）%n", e.getKey(), e.getValue(), pct);
        }
    }

    private void printDoubleDistribution(String title, Map<String, Double> data) {
        out.println("  " + title + "：");
        for (Map.Entry<String, Double> e : data.entrySet()) {
            out.printf("    %-16s %.1f 学分%n", e.getKey(), e.getValue());
        }
    }

    // ================= 输入工具 =================

    private int readInt(String prompt) {
        while (true) {
            out.print(prompt);
            String line = nextInput();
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
        return nextInput();
    }

    private boolean isCancel(String s) {
        return "*".equals(s);
    }
    private static final class EndOfInput extends RuntimeException { }
    private String nextInput() {
        if (!scanner.hasNextLine()) throw new EndOfInput();
        return scanner.nextLine().trim();
    }
}
