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


public final class DataInitializer {

    private static final String[] SURNAMES = {
            "Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia", "Miller", "Davis", "Rodriguez", "Martinez", "Hernandez", "Lopez", "Gonzalez", "Wilson", "Anderson", "Thomas", "Taylor", "Moore", "Jackson", "Martin", "Lee", "Perez", "Thompson", "White", "Harris", "Sanchez", "Clark", "Ramirez", "Lewis", "Robinson", "Walker", "Young", "Allen", "King", "Wright", "Scott", "Torres", "Nguyen", "Hill", "Flores", "Green", "Adams", "Nelson", "Baker", "Hall", "Rivera", "Campbell", "Mitchell", "Carter", "Roberts", "Gomez", "Phillips", "Evans", "Turner", "Diaz", "Parker", "Cruz", "Edwards", "Collins", "Reyes", "Stewart", "Morris", "Morales", "Murphy", "Cook", "Rogers", "Gutierrez", "Ortiz", "Morgan", "Cooper", "Peterson", "Bailey", "Reed", "Kelly", "Howard", "Ramos", "Kim", "Cox", "Ward", "Richardson", "Watson", "Brooks", "Chavez", "Wood", "James", "Bennett", "Gray", "Mendoza", "Ruiz", "Hughes", "Price", "Alvarez", "Castillo", "Sanders", "Patel", "Myers", "Long", "Ross"
    };

    private static final String[][] GIVEN = {
            {"Ethan", "Male"}, {"Olivia", "Female"}, {"Ava", "Female"}, {"Liam", "Male"}, {"Emma", "Female"}, {"Noah", "Male"}, {"Sophia", "Female"}, {"Mason", "Male"}, {"Mia", "Female"}, {"Lucas", "Male"}, {"Isabella", "Female"}, {"James", "Male"}, {"Amelia", "Female"}, {"Benjamin", "Male"}, {"Charlotte", "Female"}, {"Henry", "Male"}, {"Harper", "Female"}, {"Daniel", "Male"}, {"Ella", "Female"}, {"Jack", "Male"}, {"Oliver", "Male"}, {"Grace", "Female"}, {"Leo", "Male"}, {"Chloe", "Female"}, {"William", "Male"}, {"Lily", "Female"}, {"Alexander", "Male"}, {"Aria", "Female"}, {"Zoe", "Female"}, {"Samuel", "Male"}, {"Michael", "Male"}, {"David", "Male"}, {"Nora", "Female"}, {"Ryan", "Male"}, {"Lucy", "Female"}, {"Hannah", "Female"}, {"Scarlett", "Female"}, {"Logan", "Male"}, {"Claire", "Female"}, {"Isaac", "Male"}, {"Audrey", "Female"}, {"Stella", "Female"}, {"Jacob", "Male"}, {"Violet", "Female"}, {"Owen", "Male"}, {"Hazel", "Female"}, {"Nathan", "Male"}, {"Caleb", "Male"}, {"Ruby", "Female"}, {"Elijah", "Male"}, {"Thomas", "Male"}, {"Dylan", "Male"}, {"Eleanor", "Female"}, {"Alice", "Female"}, {"Julian", "Male"}
    };

    private static final String[] MINORITIES = {"Hui", "Manchu", "Miao", "Zhuang", "Tujia", "Mongolian", "Yi", "Bai"};

    private DataInitializer() {
    }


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

        String[][] classDefs = {
                {"Computer Science and Technology", "CS2401", "20240101"},
                {"Computer Science and Technology", "CS2402", "20240102"},
                {"Computer Science and Technology", "CS2403", "20240103"},
                {"Software Engineering", "SE2401", "20240104"},
                {"Software Engineering", "SE2402", "20240105"},
                {"Software Engineering", "SE2403", "20240106"},
                {"Data Science and Big Data Technology", "DS2401", "20240107"},
                {"Data Science and Big Data Technology", "DS2402", "20240108"},
                {"Data Science and Big Data Technology", "DS2403", "20240109"},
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
                String status = (idx % 30 == 29) ? "On leave" : "Enrolled";
                String phone = String.format("139%08d", 10000000 + idx + 1);
                services.studentService().addStudent(id, n[0], n[1], ethnicity, political, birthDate,
                        cd[0], cd[1], "College of Information Engineering", phone, "2024", status);
                idx++;
            }
        }
    }


    private static List<String[]> buildNames(int count) {
        Set<String> used = new HashSet<>();
        List<String[]> result = new ArrayList<>();
        int i = 0;
        while (result.size() < count) {
            String surname = SURNAMES[i % SURNAMES.length];
            String[] g = GIVEN[(i * 5 + 3) % GIVEN.length];
            String name = g[0] + " " + surname;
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
        return "Han";
    }

    private static String politicalOf(int idx) {
        if (idx % 15 == 7) {
            return "CPC member";
        }
        if (idx % 4 == 1) {
            return "Unaffiliated";
        }
        return "Youth League member";
    }

    private static String birthDateOf(int idx) {
        int year = 2005 + (idx % 2);
        int month = 1 + (idx * 7 + 3) % 12;
        int day = 1 + (idx * 13 + 5) % 28;
        return String.format("%04d-%02d-%02d", year, month, day);
    }

    private static void seedClasses(Services services) {
        String[][] classes = {
                {"CS2401", "Wang Zhiqiang", "Li Mingfang"}, {"CS2402", "Zhao Guoqing", "Sun Xiaomei"}, {"CS2403", "Qian Jianjun", "Zhou Lijuan"},
                {"SE2401", "Chen Guodong", "Zhang Lihua"}, {"SE2402", "Wu Haitao", "Zheng Xiulan"}, {"SE2403", "Feng Zhiming", "Wang Cuihua"},
                {"DS2401", "Liu Jianguo", "Wang Xiuying"}, {"DS2402", "Huang Yongqiang", "Yang Liping"}, {"DS2403", "Xu Wenbin", "Liu Yan"},
        };
        int i = 0;
        for (String[] c : classes) {
            services.classInfoService().add(c[0], c[1], c[2], String.format("0571-8888%04d", ++i));
        }
    }

    private static void seedCourses(Services services) {
        add(services, "C001", "Advanced Mathematics A", "Zhang Jianguo", 5.0, CourseCategory.COMPULSORY, "College of Science", "Monday periods 1–2", "2024-2025-1");
        add(services, "C002", "College English I", "Li Huimin", 4.0, CourseCategory.COMPULSORY, "School of Foreign Languages", "Wednesday periods 3–4", "2024-2025-1");
        add(services, "C003", "Programming Fundamentals", "Wang Chen", 3.0, CourseCategory.COMPULSORY, "College of Information Engineering", "Friday periods 1–2", "2024-2025-1");
        add(services, "C004", "Linear Algebra", "Zhang Jianguo", 2.5, CourseCategory.COMPULSORY, "College of Science", "Thursday periods 5–6", "2024-2025-2");
        add(services, "C005", "University Physics B", "Chen Zhiqiang", 4.0, CourseCategory.COMPULSORY, "College of Science", "Tuesday periods 3–4", "2024-2025-2");
        add(services, "C006", "Data Structures", "Wang Chen", 3.5, CourseCategory.COMPULSORY, "College of Information Engineering", "Wednesday periods 1–2", "2024-2025-2");
        add(services, "C007", "Principles of Economics", "Zhou Li", 2.0, CourseCategory.ELECTIVE, "College of Economics and Management", "Friday periods 3–4", "2024-2025-2");
        add(services, "C008", "Digital Image Processing", "Liu Bo", 2.5, CourseCategory.ELECTIVE, "College of Information Engineering", "Thursday periods 7–8", "2025-2026-1");
        add(services, "C009", "Database Principles", "Liu Bo", 3.0, CourseCategory.COMPULSORY, "College of Information Engineering", "Monday periods 3–4", "2025-2026-1");
        add(services, "C010", "Software Engineering", "Wang Chen", 2.5, CourseCategory.COMPULSORY, "College of Information Engineering", "Tuesday periods 5–6", "2025-2026-1");
    }

    private static void add(Services services, String id, String name, String teacher, double credit,
                            CourseCategory category, String college, String schedule, String semester) {
        services.courseService().addCourse(id, name, teacher, credit, category, college, schedule, semester);
    }


    private static void seedEnrollmentsAndGrades(Services services) {
        List<String> students = services.studentService().getAll().stream()
                .map(Student::getId).collect(Collectors.toList());
        List<Course> courses = services.courseService().getAll();
        Random rnd = new Random(2024L);

        int si = 0;
        for (String studentId : students) {
            for (Course c : courses) {
                services.enrollmentService().enroll(studentId, c.getCourseId(), c.getSemester());
                boolean uncompleted = ("C008".equals(c.getCourseId()) || "C010".equals(c.getCourseId()))
                        && (si % 4 == 0);
                if (!uncompleted) {
                    double score = 55 + rnd.nextInt(44);
                    services.enrollmentService().setCompleted(studentId, c.getCourseId(), c.getSemester(), true);
                    services.gradeService().saveGrade(studentId, c.getCourseId(), c.getSemester(), score);
                }
            }
            si++;
        }
        System.out.println(String.format(Locale.ROOT,
                "[SIMS] Demo data initialized: %d students, %d courses, %d classes",
                students.size(), courses.size(), services.classInfoService().getAll().size()));
    }

    private static void seedRewardPunishments(Services services) {
        services.rewardPunishmentService().add("2024010101", "Scholarship", "National Scholarship", "National level",
                "8000 CNY", "2024-2025", "2025-06-30", "Highest academic ranking in the major");
        services.rewardPunishmentService().add("2024010102", "Competition award", "Lanqiao Cup Programming Contest", "Provincial first prize",
                "", "2024-2025", "2025-04-12", "C/C++ division");
        services.rewardPunishmentService().add("2024010109", "Disciplinary action", "Serious warning", "University level",
                "", "2024-2025", "2024-12-08", "Accumulated 10 hours of unexcused absence");
        services.rewardPunishmentService().add("2024010401", "Scholarship", "University First-Class Scholarship", "University level",
                "3000 CNY", "2024-2025", "2025-06-30", "Outstanding comprehensive evaluation");
        services.rewardPunishmentService().add("2024010404", "Competition award", "National Undergraduate Mathematical Contest in Modeling", "National second prize",
                "", "2024-2025", "2025-09-15", "Undergraduate division");
        services.rewardPunishmentService().add("2024010702", "Scholarship", "National Encouragement Scholarship", "National level",
                "5000 CNY", "2024-2025", "2025-06-30", "Excellent grades despite financial hardship");
        services.rewardPunishmentService().add("2024010705", "Disciplinary action", "Warning", "University level",
                "", "2024-2025", "2025-03-16", "Violation of dormitory regulations");
    }
}
