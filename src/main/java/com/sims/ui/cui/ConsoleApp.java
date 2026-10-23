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


public class ConsoleApp {

    private static final String LINE = "==========================================";
    private static final String[] GENDERS = {"Male", "Female"};
    private static final String[] STATUSES = {"Enrolled", "On leave", "Graduated"};
    private static final String[] POLITICAL = {"Youth League member", "Unaffiliated", "CPC member", "Other"};

    private final Services services;
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleApp(Services services) {
        this.services = services;
        this.scanner = new Scanner(System.in, "UTF-8");
        this.out = System.out;
    }

    public void run() {
        try { runSession(); } catch (EndOfInput ex) { out.println("\nInput ended; exiting."); }
    }
    private void runSession() {
        out.println(LINE);
        out.println("  Student Information Management System (console)");
        out.println("  COMP603/ENSE600 · Project 1(CUI)");
        out.println(LINE);
        while (true) {
            out.println("\nMain menu:");
            out.println("  1. Students    2. Grades    3. Courses    4. Enrollments");
            out.println("  5. Awards and actions    6. Classes    0. Exit");
            int choice = readInt("Choose: ");
            switch (choice) {
                case 1: studentMenu(); break;
                case 2: gradeMenu(); break;
                case 3: courseMenu(); break;
                case 4: enrollmentMenu(); break;
                case 5: rewardMenu(); break;
                case 6: classOverview(); break;
                case 0:
                    out.println("Exited.");
                    return;
                default:
                    out.println("Invalid option; try again.");
            }
        }
    }




    private String selectOption(String label, List<String> options, boolean allowAll) {
        if (options.isEmpty()) {
            out.println(" (no " + label + " records)");
            return "";
        }
        out.println("Choose" + label + "(0=" + (allowAll ? "All" : "Back") + "):");
        for (int i = 0; i < options.size(); i++) {
            out.printf("  %d. %s%n", i + 1, options.get(i));
        }
        int c = readInt("Choose: ");
        if (c == 0) {
            return "";
        }
        if (c < 1 || c > options.size()) {
            out.println("Invalid option" + (allowAll ? "; treating as all" : ""));
            return "";
        }
        return options.get(c - 1);
    }


    private String selectFrom(String label, String[] options) {
        out.println("Choose" + label + ":");
        for (int i = 0; i < options.length; i++) {
            out.printf("  %d. %s%n", i + 1, options[i]);
        }
        int c = readInt("Choose: ");
        if (c < 1 || c > options.length) {
            out.println("Invalid option; using " + options[0]);
            return options[0];
        }
        return options[c - 1];
    }


    private String[] selectScope() {
        String college = selectOption("College", services.studentService().allColleges(), true);
        String major = selectOption("Major", services.studentService().allMajors(college), true);
        String className = selectOption("Class", services.studentService().allClasses(college, major), true);
        return new String[]{college, major, className};
    }


    private String selectStudentId() {
        String[] scope = selectScope();
        List<Student> students = services.studentService().filterByGroup(scope[0], scope[1], scope[2]);
        if (students.isEmpty()) {
            out.println("No students in this scope");
            return null;
        }
        out.println("Choose a student (0=Back): ");
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            out.printf("  %d. %s %s(%s)%n", i + 1, s.getId(), s.getName(), s.getClassName());
        }
        int c = readInt("Choose: ");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > students.size()) {
            out.println("Invalid option");
            return null;
        }
        return students.get(c - 1).getId();
    }

    private String selectSemester(boolean allowAll) {
        List<String> sems = services.courseService().allSemesters();
        if (sems.isEmpty()) {
            sems = services.gradeService().allSemesters();
        }
        return selectOption("Semester", sems, allowAll);
    }

    private String selectCourseId() {
        List<Course> courses = services.courseService().getAll();
        if (courses.isEmpty()) {
            out.println("No courses");
            return null;
        }
        out.println("Choose a course (0=Back): ");
        for (int i = 0; i < courses.size(); i++) {
            Course c = courses.get(i);
            out.printf("  %d. %s %s (%.1f credits)%n", i + 1, c.getCourseId(), c.getCourseName(), c.getCredit());
        }
        int c = readInt("Choose: ");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > courses.size()) {
            out.println("Invalid option");
            return null;
        }
        return courses.get(c - 1).getCourseId();
    }

    private Enrollment selectEnrollment(String sid) {
        List<Enrollment> list = services.enrollmentService().getByStudent(sid);
        if (list.isEmpty()) {
            out.println("This student has no enrollments");
            return null;
        }
        out.println("Choose an enrollment (0=Back): ");
        for (int i = 0; i < list.size(); i++) {
            Enrollment e = list.get(i);
            Course c = services.courseService().findById(e.getCourseId()).orElse(null);
            out.printf("  %d. %s %s %s(%s)%n", i + 1, e.getSemester(), e.getCourseId(),
                    c == null ? "?" : c.getCourseName(), e.isCompleted() ? "Completed" : "Not completed");
        }
        int c = readInt("Choose: ");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > list.size()) {
            out.println("Invalid option");
            return null;
        }
        return list.get(c - 1);
    }

    private RewardPunishment selectReward() {
        List<RewardPunishment> list = services.rewardPunishmentService().getAll();
        if (list.isEmpty()) {
            out.println("No award / action records");
            return null;
        }
        out.println("Choose a record (0=Back): ");
        for (int i = 0; i < list.size(); i++) {
            RewardPunishment r = list.get(i);
            out.printf("  %d. %s %s %s(%s)%n", i + 1, r.getId(), r.getType(), r.getTitle(), r.getStudentId());
        }
        int c = readInt("Choose: ");
        if (c == 0) {
            return null;
        }
        if (c < 1 || c > list.size()) {
            out.println("Invalid option");
            return null;
        }
        return list.get(c - 1);
    }

    private String editField(String label, String current) {
        out.print(label + " (current: " + (current == null || current.isEmpty() ? "Empty" : current) + ", press Enter to keep): ");
        String line = nextInput();
        return line.isEmpty() ? current : line;
    }

    private boolean confirm(String msg) {
        out.print(msg + " (enter y to confirm): ");
        String line = nextInput();
        return "y".equalsIgnoreCase(line) || "yes".equalsIgnoreCase(line);
    }



    private void studentMenu() {
        while (true) {
            out.println("\n[Students]");
            out.println("  1. List students    2. Add student    3. Edit student    4. Delete student    5. Deletion log    6. Statistics    0. Back");
            int c = readInt("Choose: ");
            switch (c) {
                case 1: queryStudents(); break;
                case 2: addStudent(); break;
                case 3: editStudent(); break;
                case 4: deleteStudent(); break;
                case 5: showDeleteLog(); break;
                case 6: studentStats(); break;
                case 0: return;
                default: out.println("Invalid option.");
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
                "Student ID", "Name", "Gender", "Ethnicity", "Political status", "Date of birth", "Class", "Major", "College", "Enrollment status");
        out.println(LINE);
        for (Student s : list) {
            out.printf("%-12s %-6s %-4s %-4s %-6s %-10s %-12s %-16s %-10s %-6s%n",
                    s.getId(), s.getName(), s.getGender(), s.getEthnicity(), s.getPoliticalStatus(),
                    s.getBirthDate(), s.getClassName(), s.getMajor(), s.getCollege(), s.getEnrollmentStatus());
        }
        out.println("Total " + list.size() + " students");
    }

    private void addStudent() {
        out.println("-- Add student (* cancels) --");
        String id = readLine("Student ID: ");
        if (isCancel(id)) return;
        String name = readLine("Name: ");
        if (isCancel(name)) return;
        String gender = selectFrom("Gender", GENDERS);
        String ethnicity = readLine("Ethnicity: ");
        if (isCancel(ethnicity)) return;
        String political = selectFrom("Political status", POLITICAL);
        String birthDate = readLine("Date of birth (YYYY-MM-DD): ");
        if (isCancel(birthDate)) return;
        String major = readLine("Major:");
        String className = readLine("Class:");
        String college = readLine("College:");
        String phone = readLine("Contact: ");
        String year = readLine("Admission year: ");
        String status = selectFrom("Enrollment status", STATUSES);
        try {
            services.studentService().addStudent(id, name, gender, ethnicity, political, birthDate,
                    major, className, college, phone, year, status);
            out.println("✔ Added student " + name + "(" + id + ")");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void editStudent() {
        String id = selectStudentId();
        if (id == null) return;
        Student s = services.studentService().findById(id).orElse(null);
        if (s == null) {
            out.println("✘ Student not found");
            return;
        }
        out.println("-- Edit student (Enter keeps value; * cancels) --");
        String name = editField("Name", s.getName());
        if (isCancel(name)) return;
        String gender = editField("Gender", s.getGender());
        String ethnicity = editField("Ethnicity", s.getEthnicity());
        String political = editField("Political status", s.getPoliticalStatus());
        String birthDate = editField("Date of birth", s.getBirthDate());
        String major = editField("Major", s.getMajor());
        String className = editField("Class", s.getClassName());
        String college = editField("College", s.getCollege());
        String phone = editField("Contact", s.getPhone());
        String year = editField("Admission year", s.getEnrollYear());
        String status = editField("Enrollment status", s.getEnrollmentStatus());
        try {
            services.studentService().updateStudent(id, name, gender, ethnicity, political, birthDate,
                    major, className, college, phone, year, status);
            out.println("✔ Student updated: " + name);
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteStudent() {
        String id = selectStudentId();
        if (id == null) return;
        String reason = readLine("Deletion reason (for example transfer / withdrawal / graduation): ");
        if (isCancel(reason)) return;
        try {
            services.studentService().deleteStudent(id, reason);
            out.println("✔ Deleted student ID " + id + "; reason: " + reason + " (related grades, enrollments, and records deleted)");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void showDeleteLog() {
        List<DeleteRecord> logs = services.studentService().getDeleteLog();
        out.printf("%-12s %-8s %-24s %-20s%n", "Student ID", "Name", "Deletion reason", "Deleted at");
        out.println("----------------------------------------------------------------");
        for (DeleteRecord r : logs) {
            out.printf("%-12s %-8s %-24s %-20s%n", r.getStudentId(), r.getStudentName(), r.getReason(), r.getTime());
        }
        if (logs.isEmpty()) {
            out.println("No deletion records");
        }
    }



    private void gradeMenu() {
        while (true) {
            out.println("\n[Grades]");
            out.println("  1. List grades    2. Grade details    3. Enter grade    4. Edit grade");
            out.println("  5. Delete grade    6. Compare semesters    7. Overall score change    8. GPA scale    0. Back");
            int c = readInt("Choose: ");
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
                default: out.println("Invalid option.");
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
        out.printf("%-12s %-6s %-16s %-6s %-8s %-6s %-8s%n", "Student ID", "Course ID", "Course name", "credits", "Grade", "Grade point", "Credit points");
        out.println("---------------------------------------------------------------");
        for (Grade g : grades) {
            Course c = services.courseService().findById(g.getCourseId()).orElse(null);
            double gp = services.gradeService().toGradePoint(g.getScore());
            double cp = c == null ? 0 : gp * c.getCredit();
            out.printf("%-12s %-6s %-16s %-6.1f %-8.1f %-6.2f %-8.2f%n",
                    g.getStudentId(), g.getCourseId(), c == null ? "?" : c.getCourseName(),
                    c == null ? 0 : c.getCredit(), g.getScore(), gp, cp);
        }
        out.println("Total " + grades.size() + " grades");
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
            out.println("This student has no grades.");
            return;
        }
        printGrades(grades);
        out.printf("GPA: %.2f    Average score: %.2f    Earned credits: %.1f%n",
                services.gradeService().gpa(sid),
                services.gradeService().averageScore(sid),
                services.gradeService().earnedCredits(sid));
    }

    private void saveGrade() {
        out.println("-- Enter grade (same key updates existing grade) --");
        String sid = selectStudentId();
        if (sid == null) return;
        String cid = selectCourseId();
        if (cid == null) return;
        String semester = selectSemester(false);
        if (semester.isEmpty()) {
            out.println("Cancelled");
            return;
        }
        String scoreText = readLine("Score (0–100): ");
        if (isCancel(scoreText)) return;
        try {
            double score = Double.parseDouble(scoreText);
            Grade g = services.gradeService().saveGrade(sid, cid, semester, score);
            out.printf("✔ Saved grade: %s / %s / %s = %.1f points, GPA %.2f%n",
                    g.getStudentId(), g.getCourseId(), g.getSemester(), g.getScore(),
                    services.gradeService().toGradePoint(g.getScore()));
        } catch (NumberFormatException e) {
            out.println("✘ Score must be numeric.");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void editGrade() {
        String sid = selectStudentId();
        if (sid == null) return;
        List<Grade> grades = services.gradeService().getByStudent(sid);
        if (grades.isEmpty()) {
            out.println("This student has no grades");
            return;
        }
        out.println("Choose a grade to edit (0=Back): ");
        for (int i = 0; i < grades.size(); i++) {
            Grade g = grades.get(i);
            Course c = services.courseService().findById(g.getCourseId()).orElse(null);
            out.printf("  %d. %s %s %s = %.1f%n", i + 1, g.getSemester(), g.getCourseId(),
                    c == null ? "?" : c.getCourseName(), g.getScore());
        }
        int c = readInt("Choose: ");
        if (c == 0) return;
        if (c < 1 || c > grades.size()) {
            out.println("Invalid option");
            return;
        }
        Grade g = grades.get(c - 1);
        String scoreText = readLine("New score (0–100, previous " + g.getScore() + "):");
        if (isCancel(scoreText)) return;
        try {
            double score = Double.parseDouble(scoreText);
            services.gradeService().updateGrade(g.getStudentId(), g.getCourseId(), g.getSemester(), score);
            out.println("✔ Grade updated");
        } catch (NumberFormatException e) {
            out.println("✘ Score must be numeric.");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteGrade() {
        String sid = selectStudentId();
        if (sid == null) return;
        List<Grade> grades = services.gradeService().getByStudent(sid);
        if (grades.isEmpty()) {
            out.println("This student has no grades");
            return;
        }
        out.println("Choose a grade to delete (0=Back): ");
        for (int i = 0; i < grades.size(); i++) {
            Grade g = grades.get(i);
            Course c = services.courseService().findById(g.getCourseId()).orElse(null);
            out.printf("  %d. %s %s %s = %.1f%n", i + 1, g.getSemester(), g.getCourseId(),
                    c == null ? "?" : c.getCourseName(), g.getScore());
        }
        int c = readInt("Choose: ");
        if (c == 0) return;
        if (c < 1 || c > grades.size()) {
            out.println("Invalid option");
            return;
        }
        Grade g = grades.get(c - 1);
        if (confirm("Delete this grade record?")) {
            services.gradeService().deleteGrade(g.getStudentId(), g.getCourseId(), g.getSemester());
            out.println("✔ Grade deleted");
        }
    }

    private void semesterCompare() {
        String sid = selectStudentId();
        if (sid == null) return;
        Map<String, Double> map = services.gradeService().averageBySemester(sid);
        if (map.isEmpty()) {
            out.println("No grade data.");
            return;
        }
        out.println("Average score by semester: ");
        map.forEach((sem, avg) -> out.printf("  %-14s %.2f points%n", sem, avg));
        out.printf("Overall grade change: %+.2f points%n", services.gradeService().overallImprovement(sid));
    }

    private void overallImprovement() {
        Map<String, Double> map = services.gradeService().averageBySemester(null);
        if (map.size() < 2) {
            out.println("At least two semesters are required to calculate overall change.");
            return;
        }
        map.forEach((sem, avg) -> out.printf("  %-14s %.2f points%n", sem, avg));
        out.printf("Overall change: %+.2f points (last semester average - first semester average)%n",
                services.gradeService().overallImprovement(null));
    }

    private void gpaTable() {
        out.println("Five-point GPA scale (score → GPA):");
        for (double s : new double[]{100, 95, 90, 85, 80, 75, 70, 65, 60, 59, 50}) {
            out.printf("  %.0f points → %.2f GPA%n", s, services.gradeService().toGradePoint(s));
        }
        out.println("Scale: 90–100 → 4.0–5.0; 80–89 → 3.0–3.9; 70–79 → 2.0–2.9; 60–69 → 1.0–1.9; below 60 → 0");
    }



    private void courseMenu() {
        while (true) {
            out.println("\n[Courses]");
            out.println("  1. List courses    2. Semester timetable    3. Add course    4. Edit course    5. Delete course    6. Statistics    0. Back");
            int c = readInt("Choose: ");
            switch (c) {
                case 1: queryCourses(); break;
                case 2: semesterSchedule(); break;
                case 3: addCourse(); break;
                case 4: editCourse(); break;
                case 5: deleteCourse(); break;
                case 6: courseStats(); break;
                case 0: return;
                default: out.println("Invalid option.");
            }
        }
    }

    private void queryCourses() {
        String college = selectOption("Teaching college", services.courseService().allColleges(), true);
        String semester = selectSemester(true);
        List<Course> list = services.courseService().queryByCollegeAndSemester(college, semester);
        printCourses(list);
    }

    private void printCourses(List<Course> list) {
        out.printf("%-6s %-16s %-8s %-6s %-6s %-14s %-12s %-12s%n",
                "Record ID", "Course name", "Teacher", "credits", "Category", "Teaching college", "Schedule", "Semester");
        out.println("-------------------------------------------------------------------------");
        for (Course c : list) {
            out.printf("%-6s %-16s %-8s %-6.1f %-6s %-14s %-12s %-12s%n",
                    c.getCourseId(), c.getCourseName(), c.getTeacher(), c.getCredit(),
                    c.getCategory() == null ? "" : c.getCategory().getLabel(),
                    c.getCollege(), c.getSchedule(), c.getSemester());
        }
        out.println("Total " + list.size() + " courses");
    }

    private void semesterSchedule() {
        String sem = selectSemester(false);
        if (sem.isEmpty()) {
            out.println("Cancelled");
            return;
        }
        out.println("-- Semester timetable: " + sem + " ——");
        printCourses(services.courseService().getSemesterSchedule(sem));
    }

    private void addCourse() {
        out.println("-- Add course (* cancels) --");
        String id = readLine("Course ID: ");
        if (isCancel(id)) return;
        String name = readLine("Course name: ");
        if (isCancel(name)) return;
        String teacher = readLine("Instructor: ");
        String creditText = readLine("Credits: ");
        if (isCancel(creditText)) return;
        String catText = readLine("Category (Required / Elective): ");
        if (isCancel(catText)) return;
        String college = readLine("Teaching college: ");
        String schedule = readLine("Schedule (for example Monday periods 1–2): ");
        String semester = readLine("Offered semester: ");
        try {
            double credit = Double.parseDouble(creditText);
            CourseCategory cat = CourseCategory.fromLabel(catText);
            services.courseService().addCourse(id, name, teacher, credit, cat, college, schedule, semester);
            out.println("✔ Added course " + name);
        } catch (NumberFormatException e) {
            out.println("✘ Credits must be numeric.");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void editCourse() {
        String cid = selectCourseId();
        if (cid == null) return;
        Course c = services.courseService().findById(cid).orElse(null);
        if (c == null) {
            out.println("✘ Course not found");
            return;
        }
        out.println("-- Edit course (Enter keeps current value) --");
        String name = editField("Course name", c.getCourseName());
        String teacher = editField("Instructor", c.getTeacher());
        String creditText = editField("credits", String.valueOf(c.getCredit()));
        String catText = editField("Category (Required / Elective)", c.getCategory() == null ? "" : c.getCategory().getLabel());
        String college = editField("Teaching college", c.getCollege());
        String schedule = editField("Schedule", c.getSchedule());
        String semester = editField("Offered semester", c.getSemester());
        try {
            double credit = Double.parseDouble(creditText);
            CourseCategory cat = CourseCategory.fromLabel(catText);
            services.courseService().updateCourse(cid, name, teacher, credit, cat, college, schedule, semester);
            out.println("✔ Course updated: " + name);
        } catch (NumberFormatException e) {
            out.println("✘ Credits must be numeric.");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteCourse() {
        String cid = selectCourseId();
        if (cid == null) return;
        if (confirm("Delete this course? Related grades and enrollments will also be deleted.")) {
            try {
                services.courseService().deleteCourse(cid);
                out.println("✔ Course deleted");
            } catch (IllegalArgumentException e) {
                out.println("✘ " + e.getMessage());
            }
        }
    }



    private void enrollmentMenu() {
        while (true) {
            out.println("\n[Enrollments]");
            out.println("  1. List enrollments    2. Credit overview    3. Enroll    4. Toggle completion    5. Cancel enrollment    6. Credit statistics    0. Back");
            int c = readInt("Choose: ");
            switch (c) {
                case 1: queryEnrollments(); break;
                case 2: creditOverview(); break;
                case 3: enroll(); break;
                case 4: toggleCompleted(); break;
                case 5: unenroll(); break;
                case 6: enrollmentStats(); break;
                case 0: return;
                default: out.println("Invalid option.");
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
        out.printf("%-12s %-12s %-6s %-16s %-6s %-6s%n", "Student ID", "Semester", "Course ID", "Course name", "credits", "Status");
        out.println("----------------------------------------------------------------");
        for (Enrollment e : list) {
            Course c = services.courseService().findById(e.getCourseId()).orElse(null);
            out.printf("%-12s %-12s %-6s %-16s %-6.1f %-6s%n",
                    e.getStudentId(), e.getSemester(), e.getCourseId(),
                    c == null ? "?" : c.getCourseName(),
                    c == null ? 0 : c.getCredit(),
                    e.isCompleted() ? "Completed" : "Not completed");
        }
        out.println("Total " + list.size() + " enrollments");
    }

    private void creditOverview() {
        String sid = selectStudentId();
        if (sid == null) return;
        CreditStats stats = services.enrollmentService().creditStats(sid);
        out.println("Overall credit plan:");
        out.printf("  %-8s %-10s %-10s %-10s%n", "Category", "Completed credits", "Remaining credits", "Planned credits");
        out.printf("  %-8s %-10.1f %-10.1f %-10.1f%n", "Required", stats.getCompletedCompulsory(),
                stats.getUncompletedCompulsory(), stats.planCompulsory());
        out.printf("  %-8s %-10.1f %-10.1f %-10.1f%n", "Elective", stats.getCompletedElective(),
                stats.getUncompletedElective(), stats.planElective());
        out.printf("  %-8s %-10.1f %-10.1f %-10.1f%n", "Total", stats.completedTotal(),
                stats.uncompletedTotal(), stats.planTotal());
        out.printf("Credit completion rate: %.1f%%%n", stats.completionRate() * 100);
    }

    private void enroll() {
        String sid = selectStudentId();
        if (sid == null) return;
        String cid = selectCourseId();
        if (cid == null) return;
        String semester = selectSemester(false);
        if (semester.isEmpty()) {
            out.println("Cancelled");
            return;
        }
        try {
            services.enrollmentService().enroll(sid, cid, semester);
            out.println("✔ Enrolled (initially incomplete; use Toggle completion to update)");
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
        out.println("✔ Updated to: " + (!e.isCompleted() ? "Completed" : "Not completed"));
    }

    private void unenroll() {
        String sid = selectStudentId();
        if (sid == null) return;
        Enrollment e = selectEnrollment(sid);
        if (e == null) return;
        if (confirm("Cancel this enrollment?")) {
            services.enrollmentService().deleteEnrollment(sid, e.getCourseId(), e.getSemester());
            out.println("✔ Enrollment cancelled");
        }
    }



    private void rewardMenu() {
        while (true) {
            out.println("\n[Awards and actions]");
            out.println("  1. List records    2. Add record    3. Edit record    4. Delete record    5. Statistics    0. Back");
            int c = readInt("Choose: ");
            switch (c) {
                case 1: queryRewards(); break;
                case 2: addReward(); break;
                case 3: editReward(); break;
                case 4: deleteReward(); break;
                case 5: rewardStats(); break;
                case 0: return;
                default: out.println("Invalid option.");
            }
        }
    }

    private void queryRewards() {
        String[] scope = selectScope();
        String type = selectOption("Type", services.rewardPunishmentService().allTypes(), true);
        String year = selectOption("Academic year", services.rewardPunishmentService().allAcademicYears(), true);
        List<RewardPunishment> list = services.rewardPunishmentService()
                .queryByGroup(scope[0], scope[1], scope[2], type, year);
        printRewards(list);
    }

    private void printRewards(List<RewardPunishment> list) {
        out.printf("%-6s %-12s %-6s %-16s %-8s %-10s %-12s %-12s%n",
                "Record ID", "Student ID", "Type", "Title / award", "Level", "Amount / credits", "Academic year", "Date");
        out.println("-------------------------------------------------------------------------");
        for (RewardPunishment r : list) {
            out.printf("%-6s %-12s %-6s %-16s %-8s %-10s %-12s %-12s%n",
                    r.getId(), r.getStudentId(), r.getType(), r.getTitle(), r.getLevel(),
                    r.getAmount(), r.getAcademicYear(), r.getDate());
        }
        out.println("Total " + list.size() + " records");
    }

    private void addReward() {
        out.println("-- Add award / action (* cancels) --");
        String sid = selectStudentId();
        if (sid == null) return;
        String type = selectFrom("Type", new String[]{"Scholarship", "Competition award", "Disciplinary action"});
        String title = readLine("Award / action name: ");
        if (isCancel(title)) return;
        String level = readLine("Level (optional): ");
        String amount = readLine("Amount or credits (optional): ");
        String year = readLine("Academic year (for example 2024-2025): ");
        String date = readLine("Date (YYYY-MM-DD): ");
        String note = readLine("Reason / notes (optional): ");
        try {
            services.rewardPunishmentService().add(sid, type, title, level, amount, year, date, note);
            out.println("✔ Record added");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void editReward() {
        RewardPunishment r = selectReward();
        if (r == null) return;
        out.println("-- Edit award / action (Enter keeps current value) --");
        String studentId = editField("Student ID", r.getStudentId());
        String type = editField("Type (Disciplinary action / Scholarship / Competition award)", r.getType());
        String title = editField("Title / award", r.getTitle());
        String level = editField("Level", r.getLevel());
        String amount = editField("Amount / credits", r.getAmount());
        String year = editField("Academic year", r.getAcademicYear());
        String date = editField("Date", r.getDate());
        String note = editField("Reason / notes", r.getNote());
        try {
            services.rewardPunishmentService().update(r.getId(), studentId, type, title, level, amount, year, date, note);
            out.println("✔ Record updated");
        } catch (IllegalArgumentException e) {
            out.println("✘ " + e.getMessage());
        }
    }

    private void deleteReward() {
        RewardPunishment r = selectReward();
        if (r == null) return;
        if (confirm("Delete this award / discipline record?")) {
            services.rewardPunishmentService().delete(r.getId());
            out.println("✔ Record deleted");
        }
    }



    private void classOverview() {
        List<String> classNames = services.classInfoService().allClassNames();
        if (classNames.isEmpty()) {
            out.println("No class data");
            return;
        }
        String className = selectOption("Class", classNames, false);
        if (className.isEmpty()) {
            return;
        }
        ClassInfo info = services.classInfoService().findByClassName(className).orElse(null);
        if (info == null) {
            out.println("✘ Class not found");
            return;
        }
        out.println("\nClass:" + info.getClassName());
        out.println("Homeroom teacher: " + info.getHeadTeacher());
        out.println("Counselor: " + info.getCounselor());
        out.println("Phone: " + info.getPhone());
        List<Student> roster = services.classInfoService().roster(className);
        out.println("\nStudents:");
        out.printf("%-12s %-6s %-4s %-6s %-12s%n", "Student ID", "Name", "Gender", "Class", "Contact");
        out.println("---------------------------------------------");
        for (Student s : roster) {
            out.printf("%-12s %-6s %-4s %-6s %-12s%n",
                    s.getId(), s.getName(), s.getGender(), s.getClassName(), s.getPhone());
        }
        out.println("Total " + roster.size() + " students");
    }



    private void studentStats() {
        out.println("-- Student statistics --");
        printDistribution("Gender distribution", services.reportService().studentGenderDistribution());
        printDistribution("Students by major", services.reportService().studentsByMajor());
        printDistribution("Enrollment status", services.reportService().studentsByEnrollmentStatus());
    }

    private void courseStats() {
        out.println("-- Course statistics --");
        printDistribution("Courses by college", services.reportService().coursesByCollege());
        printDistribution("Course categories", services.reportService().coursesByCategory());
        printDistribution("Courses by semester", services.reportService().coursesBySemester());
    }

    private void enrollmentStats() {
        out.println("-- Credit statistics (all students) --");
        printDoubleDistribution("Credit composition", services.reportService().creditSummary());
    }

    private void rewardStats() {
        out.println("-- Award and action statistics --");
        printDistribution("Award and discipline types", services.reportService().rewardsByType());
        printDistribution("Awards and actions by class", services.reportService().rewardsByClass());
    }

    private void printDistribution(String title, Map<String, Integer> data) {
        int total = data.values().stream().mapToInt(Integer::intValue).sum();
        out.println("  " + title + ":");
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            double pct = total == 0 ? 0 : e.getValue() * 100.0 / total;
            out.printf("    %-16s %4d(%.1f%%)%n", e.getKey(), e.getValue(), pct);
        }
    }

    private void printDoubleDistribution(String title, Map<String, Double> data) {
        out.println("  " + title + ":");
        for (Map.Entry<String, Double> e : data.entrySet()) {
            out.printf("    %-16s %.1f credits%n", e.getKey(), e.getValue());
        }
    }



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
                out.println("✘ Enter a number.");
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
