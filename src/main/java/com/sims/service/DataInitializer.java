package com.sims.service;

import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.model.Student;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 演示数据初始化：首次运行（数据文件为空）时写入一组示例数据，
 * 使系统开箱即用、无需任何手工配置。
 * 数据规模：3 个专业 × 3 个班 = 9 个班级、90 名学生（2024 级）、10 门课程、若干奖惩记录。
 */
public final class DataInitializer {

    private static final String[] SURNAMES = {
            "王", "李", "张", "刘", "陈", "杨", "黄", "赵", "吴", "周",
            "徐", "孙", "马", "朱", "胡", "郭", "何", "高", "林", "罗",
            "郑", "梁", "谢", "宋", "唐", "许", "韩", "冯", "邓", "曹",
            "彭", "肖", "蒋", "傅", "沈", "曾", "魏", "苏", "卢", "潘",
            "董", "田", "叶", "于", "石", "谭", "龚", "程", "熊", "白",
            "崔", "康", "邱", "秦", "江", "史", "顾", "侯", "邵", "孟",
            "龙", "万", "段", "雷", "钱", "汤", "尹", "黎", "易", "常",
            "武", "乔", "贺", "赖", "文", "蔡", "余", "杜", "范", "方",
            "金", "任", "姜", "袁", "钟", "汪", "廖", "薛", "贾", "夏",
            "姚", "毛", "戴", "严", "邹", "邵", "尹", "杜", "万", "郑",
    };

    private static final String[][] GIVEN = {
            {"浩然", "男"}, {"子涵", "女"}, {"雨欣", "女"}, {"俊杰", "男"}, {"思琪", "女"},
            {"天宇", "男"}, {"雅静", "女"}, {"子墨", "男"}, {"晨曦", "女"}, {"凯文", "男"},
            {"诗涵", "女"}, {"志强", "男"}, {"若曦", "女"}, {"子睿", "男"}, {"雨桐", "女"},
            {"宇航", "男"}, {"嘉怡", "女"}, {"文博", "男"}, {"佳琪", "女"}, {"一诺", "男"},
            {"子轩", "男"}, {"梦瑶", "女"}, {"明哲", "男"}, {"若楠", "女"}, {"志远", "男"},
            {"雅雯", "女"}, {"俊驰", "男"}, {"婉婷", "女"}, {"雨薇", "女"}, {"博文", "男"},
            {"子豪", "男"}, {"思远", "男"}, {"欣怡", "女"}, {"俊熙", "男"}, {"雨欣", "女"},
            {"梓萱", "女"}, {"欣妍", "女"}, {"浩宇", "男"}, {"梦洁", "女"}, {"俊楠", "男"},
            {"佳音", "女"}, {"思彤", "女"}, {"明轩", "男"}, {"语嫣", "女"}, {"泽宇", "男"},
            {"芷若", "女"}, {"浩铭", "男"}, {"嘉俊", "男"}, {"心怡", "女"}, {"宇轩", "男"},
            {"嘉豪", "男"}, {"文轩", "男"}, {"雪琳", "女"}, {"嘉懿", "女"}, {"志伟", "男"},
    };

    private static final String[] MINORITIES = {"回族", "满族", "苗族", "壮族", "土家族", "蒙古族", "彝族", "白族"};

    private DataInitializer() {
    }

    /** 若学生数据为空则写入演示数据 */
    public static void seedIfEmpty(Services services) {
        services.transaction(() -> {
        if (!services.studentService().getAll().isEmpty() || !services.courseService().getAll().isEmpty()
                || !services.gradeService().getAll().isEmpty() || !services.enrollmentService().getAll().isEmpty()
                || !services.classInfoService().getAll().isEmpty() || !services.rewardPunishmentService().getAll().isEmpty()
                || !services.studentService().getDeleteLog().isEmpty() || !services.gradeService().changes(null).isEmpty()) {
            return null;
        }
        seedStudents(services);
        seedClasses(services);
        seedCourses(services);
        seedEnrollmentsAndGrades(services);
        seedRewardPunishments(services);
        return null;
        });
    }

    private static void seedStudents(Services services) {
        // 3 个专业 × 3 个班，每班 10 人 = 90 人（2024 级）
        String[][] classDefs = {
                {"计算机科学与技术", "计科2401", "20240101"},
                {"计算机科学与技术", "计科2402", "20240102"},
                {"计算机科学与技术", "计科2403", "20240103"},
                {"软件工程", "软工2401", "20240104"},
                {"软件工程", "软工2402", "20240105"},
                {"软件工程", "软工2403", "20240106"},
                {"数据科学与大数据技术", "数据2401", "20240107"},
                {"数据科学与大数据技术", "数据2402", "20240108"},
                {"数据科学与大数据技术", "数据2403", "20240109"},
        };
        List<String[]> names = buildNames(classDefs.length * 10);
        int idx = 0;
        for (String[] cd : classDefs) {
            for (int s = 0; s < 10; s++) {
                String[] n = names.get(idx);
                String id = cd[2] + String.format("%02d", s + 1);
                String ethnicity = ethnicityOf(idx);
                String political = politicalOf(idx);
                String birthDate = birthDateOf(idx);
                String status = (idx % 30 == 29) ? "休学" : "在读";
                String phone = String.format("139%08d", 10000000 + idx + 1);
                services.studentService().addStudent(id, n[0], n[1], ethnicity, political, birthDate,
                        cd[0], cd[1], "信息工程学院", phone, "2024", status);
                idx++;
            }
        }
    }

    /** 生成互不重复的姓名（姓 + 名，含性别） */
    private static List<String[]> buildNames(int count) {
        Set<String> used = new HashSet<>();
        List<String[]> result = new ArrayList<>();
        int i = 0;
        while (result.size() < count) {
            String surname = SURNAMES[i % SURNAMES.length];
            String[] g = GIVEN[(i / SURNAMES.length + i * 5 + 3) % GIVEN.length];
            String name = surname + g[0];
            if (used.add(name)) {
                result.add(new String[]{name, g[1]});
            }
            i++;
        }
        return result;
    }

    private static String ethnicityOf(int idx) {
        if (idx % 7 == 3) {
            return MINORITIES[(idx / 7) % MINORITIES.length];
        }
        return "汉族";
    }

    private static String politicalOf(int idx) {
        if (idx % 15 == 7) {
            return "中共党员";
        }
        if (idx % 4 == 1) {
            return "群众";
        }
        return "共青团员";
    }

    private static String birthDateOf(int idx) {
        int year = 2005 + (idx % 2);
        int month = 1 + (idx * 7 + 3) % 12;
        int day = 1 + (idx * 13 + 5) % 28;
        return String.format("%04d-%02d-%02d", year, month, day);
    }

    private static void seedClasses(Services services) {
        String[][] classes = {
                {"计科2401", "王志强", "李明芳"}, {"计科2402", "赵国庆", "孙晓梅"}, {"计科2403", "钱建军", "周丽娟"},
                {"软工2401", "陈国栋", "张丽华"}, {"软工2402", "吴海涛", "郑秀兰"}, {"软工2403", "冯志明", "王翠花"},
                {"数据2401", "刘建国", "王秀英"}, {"数据2402", "黄永强", "杨丽萍"}, {"数据2403", "徐文斌", "刘艳"},
        };
        int i = 0;
        for (String[] c : classes) {
            services.classInfoService().add(c[0], c[1], c[2], String.format("0571-8888%04d", ++i));
        }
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
                .map(Student::getId).collect(Collectors.toList());
        List<Course> courses = services.courseService().getAll();
        Random rnd = new Random(2024L); // 固定种子，结果可复现

        int si = 0;
        for (String studentId : students) {
            for (Course c : courses) {
                services.enrollmentService().enroll(studentId, c.getCourseId(), c.getSemester());
                boolean uncompleted = ("C008".equals(c.getCourseId()) || "C010".equals(c.getCourseId()))
                        && (si % 4 == 0);
                if (!uncompleted) {
                    double score = 55 + rnd.nextInt(44); // 55 ~ 98（含部分不及格，展示及格率）
                    services.enrollmentService().setCompleted(studentId, c.getCourseId(), c.getSemester(), true);
                    services.gradeService().saveGrade(studentId, c.getCourseId(), c.getSemester(), score);
                }
            }
            si++;
        }
        System.out.println(String.format(Locale.ROOT,
                "[SIMS] 演示数据已初始化：%d 名学生、%d 门课程、%d 个班级",
                students.size(), courses.size(), services.classInfoService().getAll().size()));
    }

    private static void seedRewardPunishments(Services services) {
        services.rewardPunishmentService().add("2024010101", "奖学金", "国家奖学金", "国家级",
                "8000元", "2024-2025", "2025-06-30", "学业成绩专业第一");
        services.rewardPunishmentService().add("2024010102", "竞赛获奖", "蓝桥杯程序设计大赛", "省一等奖",
                "", "2024-2025", "2025-04-12", "C/C++ 组");
        services.rewardPunishmentService().add("2024010109", "处分", "严重警告", "校级",
                "", "2024-2025", "2024-12-08", "旷课累计达 10 学时");
        services.rewardPunishmentService().add("2024010401", "奖学金", "校一等奖学金", "校级",
                "3000元", "2024-2025", "2025-06-30", "综合测评优秀");
        services.rewardPunishmentService().add("2024010404", "竞赛获奖", "全国大学生数学建模竞赛", "国家二等奖",
                "", "2024-2025", "2025-09-15", "本科组");
        services.rewardPunishmentService().add("2024010702", "奖学金", "国家励志奖学金", "国家级",
                "5000元", "2024-2025", "2025-06-30", "家庭经济困难且成绩优秀");
        services.rewardPunishmentService().add("2024010705", "处分", "警告", "校级",
                "", "2024-2025", "2025-03-16", "违反宿舍管理规定");
    }
}
