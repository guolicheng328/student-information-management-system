package com.sims.service;

import com.sims.model.Course;
import com.sims.model.CreditStats;
import com.sims.model.Grade;
import com.sims.model.GroupStats;
import com.sims.model.RewardPunishment;
import com.sims.model.Student;
import com.sims.util.CsvExporter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;


public class ReportService {

    private static final DecimalFormat FMT = new DecimalFormat("#.##");

    private final StudentService studentService;
    private final CourseService courseService;
    private final GradeService gradeService;
    private final EnrollmentService enrollmentService;
    private final RewardPunishmentService rewardPunishmentService;
    private final GpaPolicy gpaPolicy;
    private final ClassInfoService classInfoService;

    public ReportService(StudentService studentService, CourseService courseService,
                         GradeService gradeService, EnrollmentService enrollmentService,
                         RewardPunishmentService rewardPunishmentService, GpaPolicy gpaPolicy,ClassInfoService classInfoService) {
        this.studentService = studentService;
        this.courseService = courseService;
        this.gradeService = gradeService;
        this.enrollmentService = enrollmentService;
        this.rewardPunishmentService = rewardPunishmentService;
        this.gpaPolicy = gpaPolicy;
        this.classInfoService=classInfoService;
    }



    public int studentCount() {
        return studentService.getAll().size();
    }

    public int courseCount() {
        return courseService.getAll().size();
    }

    public int gradeCount() {
        return gradeService.getAll().size();
    }


    public double overallAverageGpa() {
        int count = 0;
        double sum = 0;
        for (Student s : studentService.getAll()) {
            if (!gradeService.getByStudent(s.getId()).isEmpty()) {
                sum += gradeService.gpa(s.getId());
                count++;
            }
        }
        return count == 0 ? 0 : sum / count;
    }


    public double overallAverageScore() {
        List<Grade> grades = gradeService.getAll();
        return grades.isEmpty() ? 0 : grades.stream().mapToDouble(Grade::getScore).average().orElse(0);
    }


    public double overallCompletionRate() {
        List<Student> students = studentService.getAll();
        if (students.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (Student s : students) {
            sum += enrollmentService.creditStats(s.getId()).completionRate();
        }
        return sum / students.size();
    }


    public Map<String, Integer> scoreDistribution() {
        int[] buckets = new int[5]; // <60 / 60-69 / 70-79 / 80-89 / 90-100
        for (Grade g : gradeService.getAll()) {
            double sc = g.getScore();
            if (sc < 60) buckets[0]++;
            else if (sc < 70) buckets[1]++;
            else if (sc < 80) buckets[2]++;
            else if (sc < 90) buckets[3]++;
            else buckets[4]++;
        }
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("<60", buckets[0]);
        m.put("60-69", buckets[1]);
        m.put("70-79", buckets[2]);
        m.put("80-89", buckets[3]);
        m.put("90-100", buckets[4]);
        return m;
    }


    public Map<String, Integer> passFail() {
        int pass = 0;
        int fail = 0;
        for (Grade g : gradeService.getAll()) {
            if (g.isPass()) {
                pass++;
            } else {
                fail++;
            }
        }
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("Passed", pass);
        m.put("Failed", fail);
        return m;
    }



    public List<GroupStats> statsByMajor() {
        return groupBy(Student::getMajor, "Unknown major");
    }

    public List<GroupStats> statsByClass() {
        return groupBy(Student::getClassName, "Unknown class");
    }

    public List<GroupStats> statsByCollege() {
        return groupBy(Student::getCollege, "Unknown college");
    }

    private List<GroupStats> groupBy(Function<Student, String> keyFn, String emptyName) {
        Map<String, List<Student>> groups = new LinkedHashMap<>();
        for (Student s : studentService.getAll()) {
            String key = keyFn.apply(s);
            if (key == null || key.trim().isEmpty()) {
                key = emptyName;
            }
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(s);
        }
        List<GroupStats> result = new ArrayList<>();
        for (Map.Entry<String, List<Student>> e : groups.entrySet()) {
            result.add(computeGroup(e.getKey(), e.getValue()));
        }
        result.sort(Comparator.comparing(GroupStats::getName));
        return result;
    }

    private GroupStats computeGroup(String name, List<Student> students) {
        Set<String> ids = students.stream().map(Student::getId).collect(Collectors.toSet());
        List<Grade> grades = gradeService.getAll().stream()
                .filter(g -> ids.contains(g.getStudentId()))
                .collect(Collectors.toList());

        GroupStats gs = new GroupStats(name);
        gs.setStudentCount(students.size());
        gs.setGradeCount(grades.size());
        if (!grades.isEmpty()) {
            gs.setAverageScore(grades.stream().mapToDouble(Grade::getScore).average().orElse(0));
            double credit = 0;
            double points = 0;
            for (Grade g : grades) {
                double c = courseService.findById(g.getCourseId()).map(Course::getCredit).orElse(0.0);
                credit += c;
                points += c * gpaPolicy.toGradePoint(g.getScore());
            }
            gs.setAverageGpa(credit == 0 ? 0 : points / credit);
            gs.setPassRate((double) grades.stream().filter(Grade::isPass).count() / grades.size());
        }
        return gs;
    }



    public static final String GENDER_MISSING = "Not specified";
    public static final String GENDER_UNKNOWN = "Unknown";

    public static String genderCategory(String value) {
        if (value == null || value.isBlank()) return GENDER_MISSING;
        return switch (value.strip()) {
            case "Male" -> "Male";
            case "Female" -> "Female";
            default -> GENDER_UNKNOWN;
        };
    }

    public Map<String, Integer> studentGenderDistribution() {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("Male", 0);
        m.put("Female", 0);
        m.put(GENDER_MISSING, 0);
        m.put(GENDER_UNKNOWN, 0);
        for (Student s : studentService.getAll()) {
            m.merge(genderCategory(s.getGender()), 1, Integer::sum);
        }
        return m;
    }

    public Map<String, Integer> studentsByMajor() {
        return countBy(studentService.getAll(), Student::getMajor, "Unknown major");
    }

    public Map<String, Integer> studentsByClass() {
        return sortMap(countBy(studentService.getAll(), Student::getClassName, "Unknown class"));
    }

    public Map<String, Integer> studentsByCollegeCount() {
        return countBy(studentService.getAll(), Student::getCollege, "Unknown college");
    }

    public Map<String, Integer> studentsByEnrollmentStatus() {
        return countBy(studentService.getAll(), Student::getEnrollmentStatus, "Unknown");
    }

    public Map<String, Integer> studentsByEthnicity() {
        return countBy(studentService.getAll(), Student::getEthnicity, "Unknown");
    }

    public Map<String, Integer> coursesByCollege() {
        return countByCourse(courseService.getAll(), Course::getCollege, "Unknown college");
    }

    public Map<String, Integer> coursesByCategory() {
        return countByCourse(courseService.getAll(),
                c -> c.getCategory() == null ? "Unknown" : c.getCategory().getLabel(), "Unknown");
    }

    public Map<String, Integer> coursesBySemester() {
        Map<SemesterRules.Term, Integer> counts = new TreeMap<>();
        Map<SemesterRules.Term, String> labels = new HashMap<>();
        Map<String, Integer> invalid = new TreeMap<>();
        for (Course course : courseService.getAll()) {
            String label = nvl(course.getSemester(), "Unknown");
            try {
                SemesterRules.Term term = SemesterRules.parse(label);
                counts.merge(term, 1, Integer::sum);
                labels.merge(term, label, SemesterRules::preferredLabel);
            } catch (IllegalArgumentException ex) {
                invalid.merge(label, 1, Integer::sum);
            }
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        counts.forEach((term, count) -> result.put(labels.get(term), count));
        result.putAll(invalid);
        return result;
    }

    public Map<String, Integer> rewardsByType() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (RewardPunishment r : rewardPunishmentService.getAll()) {
            m.merge(nvl(r.getType(), "Unknown"), 1, Integer::sum);
        }
        return m;
    }

    public Map<String, Integer> rewardsByClass() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (RewardPunishment r : rewardPunishmentService.getAll()) {
            String cn = studentService.findById(r.getStudentId()).map(Student::getClassName).orElse("Unknown");
            m.merge(cn, 1, Integer::sum);
        }
        return sortMap(m);
    }

    public Map<String, Double> creditSummary() {
        double cc = 0, ce = 0, uc = 0, ue = 0;
        for (Student s : studentService.getAll()) {
            CreditStats st = enrollmentService.creditStats(s.getId());
            cc += st.getCompletedCompulsory();
            ce += st.getCompletedElective();
            uc += st.getUncompletedCompulsory();
            ue += st.getUncompletedElective();
        }
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("Completed required", cc);
        m.put("Completed elective", ce);
        m.put("Incomplete required", uc);
        m.put("Incomplete elective", ue);
        return m;
    }

    private static Map<String, Integer> countBy(List<Student> list, Function<Student, String> keyFn, String def) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (Student s : list) {
            m.merge(nvl(keyFn.apply(s), def), 1, Integer::sum);
        }
        return m;
    }

    private static Map<String, Integer> countByCourse(List<Course> list, Function<Course, String> keyFn, String def) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (Course c : list) {
            m.merge(nvl(keyFn.apply(c), def), 1, Integer::sum);
        }
        return m;
    }

    private static Map<String, Integer> sortMap(Map<String, Integer> m) {
        return m.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    private static String nvl(String v, String d) {
        return v == null || v.trim().isEmpty() ? d : v;
    }



    public File exportStudents(File dir) throws IOException {
        return exportStudents(dir,CsvExportService.Mode.RAW);
    }
    public File exportStudents(File dir,CsvExportService.Mode mode) throws IOException {
        File f = new File(dir, "students_export.csv");
        List<String[]> rows = new ArrayList<>();
        for (Student s : studentService.getAll()) {
            rows.add(new String[]{s.getId(), s.getName(), s.getGender(), s.getMajor(),
                    s.getClassName(), s.getCollege(), s.getPhone(), s.getEnrollYear(),s.getEthnicity(),s.getPoliticalStatus(),s.getBirthDate(),s.getEnrollmentStatus()});
        }
        CsvExporter.write(f, new String[]{"Student ID", "Name", "Gender", "Major", "Class", "College", "Contact", "Admission year","Ethnicity","Political status","Date of birth","Enrollment status"}, rows,mode);
        return f;
    }

    public File exportCourses(File dir) throws IOException {
        return exportCourses(dir,CsvExportService.Mode.RAW);
    }
    public File exportCourses(File dir,CsvExportService.Mode mode) throws IOException {
        File f = new File(dir, "courses_export.csv");
        List<String[]> rows = new ArrayList<>();
        for (Course c : courseService.getAll()) {
            rows.add(new String[]{c.getCourseId(), c.getCourseName(), c.getTeacher(),
                    String.valueOf(c.getCredit()),
                    c.getCategory() == null ? "" : c.getCategory().getLabel(),
                    c.getCollege(), c.getSchedule(), c.getSemester()});
        }
        CsvExporter.write(f, new String[]{"Course ID", "Course name", "Instructor", "credits", "Course category", "Teaching college", "Schedule", "Offered semester"}, rows,mode);
        return f;
    }

    public File exportGrades(File dir) throws IOException {
        return exportGrades(dir,CsvExportService.Mode.RAW);
    }
    public File exportGrades(File dir,CsvExportService.Mode mode) throws IOException {
        File f = new File(dir, "grades_export.csv");
        List<String[]> rows = new ArrayList<>();
        for (Grade g : gradeService.getAll()) {
            rows.add(new String[]{g.getStudentId(), g.getCourseId(), g.getSemester(),
                    String.valueOf(g.getScore())});
        }
        CsvExporter.write(f, new String[]{"Student ID", "Course ID", "Semester", "Grade"}, rows,mode);
        return f;
    }

    public File exportEnrollments(File dir) throws IOException {
        return exportEnrollments(dir,CsvExportService.Mode.RAW);
    }
    public File exportEnrollments(File dir,CsvExportService.Mode mode) throws IOException {
        File f = new File(dir, "enrollments_export.csv");
        List<String[]> rows = new ArrayList<>();
        for (com.sims.model.Enrollment e : enrollmentService.getAll()) {
            rows.add(new String[]{e.getStudentId(), e.getCourseId(), e.getSemester(),
                    e.isCompleted() ? "1" : "0"});
        }
        CsvExporter.write(f, new String[]{"Student ID", "Course ID", "Semester", "Completed"}, rows,mode);
        return f;
    }


    public List<File> exportAll(File dir) throws IOException {
        return exportAll(dir,CsvExportService.Mode.RAW);
    }
    public List<File> exportAll(File dir,CsvExportService.Mode mode) throws IOException {
        Path directory=dir.toPath().toAbsolutePath().normalize();
        Files.createDirectories(directory);
        Path staging=Files.createTempDirectory(directory,".sims-export-");
        boolean keepBackups=false;
        try {
            File stageDir=staging.toFile();
            List<File> staged=new ArrayList<>();
            staged.add(exportStudents(stageDir,mode));
            staged.add(exportCourses(stageDir,mode));
            staged.add(exportGrades(stageDir,mode));
            staged.add(exportEnrollments(stageDir,mode));
            List<String[]> rewards=new ArrayList<>();
            for (RewardPunishment r:rewardPunishmentService.getAll()) rewards.add(new String[]{r.getId(),r.getStudentId(),r.getType(),r.getTitle(),r.getLevel(),r.getAmount(),r.getAcademicYear(),r.getDate(),r.getNote()});
            File rewardFile=new File(stageDir,"rewards_export.csv");
            CsvExporter.write(rewardFile,new String[]{"Record ID","Student ID","Type","Title / award","Level","Amount / credits","Academic year","Date","Notes"},rewards,mode);staged.add(rewardFile);
            List<String[]> classes=new ArrayList<>();
            for (com.sims.model.ClassInfo c:classInfoService.getAll()) classes.add(new String[]{c.getClassName(),c.getHeadTeacher(),c.getCounselor(),c.getPhone()});
            File classFile=new File(stageDir,"classes_export.csv");
            CsvExporter.write(classFile,new String[]{"Class name","Homeroom teacher","Counselor","Phone"},classes,mode);staged.add(classFile);
            List<Path> sources=staged.stream().map(File::toPath).toList();
            List<Path> targets=staged.stream().map(file -> directory.resolve(file.getName())).toList();
            CsvExportService.publishBatch(sources,targets);
            return targets.stream().map(Path::toFile).toList();
        } catch (CsvExportService.BatchRollbackException ex) {
            keepBackups=true;
            throw ex;
        } finally {
            if (!keepBackups) cleanupStaging(staging);
        }
    }

    private static void cleanupStaging(Path staging) {
        try (var files=Files.list(staging)) {
            for (Path file:files.toList()) Files.deleteIfExists(file);
            Files.deleteIfExists(staging);
        } catch (IOException ex) {
            staging.toFile().deleteOnExit();
        }
    }

    /** Resolve the actual sanitized destination before writing so the GUI can confirm overwrites. */
    public File transcriptExportFile(String studentId, File dir) {
        Student s = studentService.findById(studentId).orElse(null);
        String safeName = (s == null ? studentId : (studentId + "_" + s.getName())).replaceAll("[^\\p{L}\\p{N}_-]","_");
        return new File(dir, "Transcript_" + safeName + ".csv");
    }


    public File exportTranscript(String studentId, File dir) throws IOException {
        return exportTranscript(studentId,dir,CsvExportService.Mode.RAW);
    }
    public File exportTranscript(String studentId, File dir,CsvExportService.Mode mode) throws IOException {
        return exportTranscriptToFile(studentId,transcriptExportFile(studentId,dir),mode);
    }

    /** The GUI confirms this exact target before dispatching the background export. */
    public File exportTranscriptToFile(String studentId, File f,CsvExportService.Mode mode) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (Grade g : gradeService.getByStudent(studentId)) {
            Course c = courseService.findById(g.getCourseId()).orElse(null);
            double gp = gpaPolicy.toGradePoint(g.getScore());
            double cp = c == null ? 0 : gp * c.getCredit();
            rows.add(new String[]{
                    g.getSemester(),
                    g.getCourseId(),
                    c == null ? g.getCourseId() : c.getCourseName(),
                    c == null ? "" : String.valueOf(c.getCredit()),
                    c == null || c.getCategory() == null ? "" : c.getCategory().getLabel(),
                    String.valueOf(g.getScore()),
                    FMT.format(gp),
                    FMT.format(cp)
            });
        }
        CsvExporter.write(f, new String[]{"Semester", "Course ID", "Course name", "credits", "Category", "Grade", "Grade point", "Credit points"}, rows,mode);
        return f;
    }
}
