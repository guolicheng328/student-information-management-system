package com.sims.service;

import com.sims.dao.DaoFactory;
import com.sims.dao.DeleteLogDao;
import com.sims.dao.StudentDao;
import com.sims.model.DeleteRecord;
import com.sims.model.Student;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;


public class StudentService {

    private final DaoFactory factory;
    private final StudentDao studentDao;
    private final DeleteLogDao deleteLogDao;
    private final GradeService gradeService;
    private final EnrollmentService enrollmentService;
    private final RewardPunishmentService rewardPunishmentService;

    public StudentService(DaoFactory factory, GradeService gradeService,
                          EnrollmentService enrollmentService, RewardPunishmentService rewardPunishmentService) {
        this.factory=factory;
        this.studentDao = factory.studentDao();
        this.deleteLogDao = factory.deleteLogDao();
        this.gradeService = gradeService;
        this.enrollmentService = enrollmentService;
        this.rewardPunishmentService = rewardPunishmentService;
    }


    public List<Student> getAll() {
        return studentDao.findAll().stream()
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .collect(Collectors.toList());
    }


    public List<Student> search(String keyword) {
        return studentDao.search(keyword);
    }


    public List<Student> filter(String keyword, String gender, String major,
                                String className, String college, String enrollYear) {
        return getAll().stream()
                .filter(s -> matches(keyword, s.getName(), s.getId()))
                .filter(s -> matches(gender, s.getGender()))
                .filter(s -> matches(major, s.getMajor()))
                .filter(s -> matches(className, s.getClassName()))
                .filter(s -> matches(college, s.getCollege()))
                .filter(s -> matches(enrollYear, s.getEnrollYear()))
                .collect(Collectors.toList());
    }

    public Optional<Student> findById(String id) {
        return studentDao.findById(id);
    }




    public List<String> allColleges() {
        return getAll().stream()
                .map(Student::getCollege)
                .filter(v -> v != null && !v.isEmpty())
                .distinct().sorted().collect(Collectors.toList());
    }


    public List<String> allMajors(String college) {
        return getAll().stream()
                .filter(s -> equalsFilter(college, s.getCollege()))
                .map(Student::getMajor)
                .filter(v -> v != null && !v.isEmpty())
                .distinct().sorted().collect(Collectors.toList());
    }


    public List<String> allClasses(String college, String major) {
        return getAll().stream()
                .filter(s -> equalsFilter(college, s.getCollege()))
                .filter(s -> equalsFilter(major, s.getMajor()))
                .map(Student::getClassName)
                .filter(v -> v != null && !v.isEmpty())
                .distinct().sorted().collect(Collectors.toList());
    }


    public List<Student> filterByGroup(String college, String major, String className) {
        return getAll().stream()
                .filter(s -> equalsFilter(college, s.getCollege()))
                .filter(s -> equalsFilter(major, s.getMajor()))
                .filter(s -> equalsFilter(className, s.getClassName()))
                .collect(Collectors.toList());
    }




    public Student addStudent(String id, String name, String gender, String major,
                              String className, String college, String phone, String enrollYear) {
        return addStudent(id, name, gender, "", "", "", major, className, college, phone, enrollYear, "");
    }


    public Student addStudent(String id, String name, String gender, String ethnicity,
                              String politicalStatus, String birthDate, String major,
                              String className, String college, String phone,
                              String enrollYear, String enrollmentStatus) {
        return factory.transaction(() -> {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID is required");
        }
        validateFields(id,name,gender,ethnicity,politicalStatus,birthDate,major,className,college,phone,enrollYear,enrollmentStatus);
        ProfileRules.student(birthDate,enrollYear);
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (studentDao.findById(id.trim()).isPresent()) {
            throw new IllegalArgumentException("Student ID " + id.trim() + " already exists; duplicate not allowed");
        }
        Student s = new Student(id.trim(), name.trim(), nullToEmpty(gender), nullToEmpty(ethnicity),
                nullToEmpty(politicalStatus), nullToEmpty(birthDate), nullToEmpty(major),
                nullToEmpty(className), nullToEmpty(college), nullToEmpty(phone),
                nullToEmpty(enrollYear), nullToEmpty(enrollmentStatus));
        studentDao.save(s);
        return s;

        });
    }


    public Student updateStudent(String id, String name, String gender, String major,
                                 String className, String college, String phone, String enrollYear) {
        Student old=findById(id).orElseThrow(() -> new IllegalArgumentException("Student does not exist"));
        return updateStudent(id,name,gender,old.getEthnicity(),old.getPoliticalStatus(),old.getBirthDate(),major,className,college,phone,enrollYear,old.getEnrollmentStatus());
    }


    public Student updateStudent(String id, String name, String gender, String ethnicity,
                                 String politicalStatus, String birthDate, String major,
                                 String className, String college, String phone,
                                 String enrollYear, String enrollmentStatus) {
        return factory.transaction(() -> {
        Student existing = studentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student ID " + id + " does not exist; cannot edit"));
        validateFields(id,name,gender,ethnicity,politicalStatus,birthDate,major,className,college,phone,enrollYear,enrollmentStatus);
        ProfileRules.student(birthDate,enrollYear);
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        existing.setName(name.trim());
        existing.setGender(nullToEmpty(gender));
        existing.setEthnicity(nullToEmpty(ethnicity));
        existing.setPoliticalStatus(nullToEmpty(politicalStatus));
        existing.setBirthDate(nullToEmpty(birthDate));
        existing.setMajor(nullToEmpty(major));
        existing.setClassName(nullToEmpty(className));
        existing.setCollege(nullToEmpty(college));
        existing.setPhone(nullToEmpty(phone));
        existing.setEnrollYear(nullToEmpty(enrollYear));
        existing.setEnrollmentStatus(nullToEmpty(enrollmentStatus));
        studentDao.update(existing);
        return existing;

        });
    }


    public void deleteStudent(String id, String reason) {
        factory.transaction(() -> {
        Student student = studentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student ID " + id + " does not exist; cannot delete"));
        if (reason == null || reason.trim().isEmpty() || reason.trim().length()>2048) {
            throw new IllegalArgumentException("A reason is required when deleting a student");
        }
        gradeService.deleteByStudent(id);
        enrollmentService.deleteByStudent(id);
        rewardPunishmentService.deleteByStudent(id);
        studentDao.delete(id);
        deleteLogDao.add(new DeleteRecord(student.getId(), student.getName(), reason.trim()));

        return null;
        });
    }


    public List<DeleteRecord> getDeleteLog() {
        return deleteLogDao.findAll();
    }



    private static boolean equalsFilter(String filter, String value) {
        return filter == null || filter.isEmpty() || filter.equals(value);
    }

    private static boolean matches(String filter, String... fields) {
        if (filter == null || filter.trim().isEmpty()) {
            return true;
        }
        String kw = filter.trim().toLowerCase();
        for (String f : fields) {
            if (f != null && f.toLowerCase().contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
    public com.sims.model.DeletionImpact deletionImpact(String id) {
        return new com.sims.model.DeletionImpact(gradeService.getByStudent(id).size(),enrollmentService.getByStudent(id).size());
    }
    static void validateFields(String... fields) {
        for (String value:fields) if (value!=null && value.trim().length()>120)
            throw new IllegalArgumentException("Each field must have at most 120 characters");
    }
}
