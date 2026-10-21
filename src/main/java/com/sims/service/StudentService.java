package com.sims.service;

import com.sims.dao.DaoFactory;
import com.sims.dao.DeleteLogDao;
import com.sims.dao.StudentDao;
import com.sims.model.DeleteRecord;
import com.sims.model.Student;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 学生管理服务：基础信息维护、新增、修改、按学号删除（记录删除原因）。
 * 提供「学院 / 专业 / 班级」级联下拉所需的选项与分组筛选。
 */
public class StudentService {

    private final DaoFactory factory;
    private final StudentDao studentDao;
    private final DeleteLogDao deleteLogDao;
    private final GradeService gradeService;         // 级联删除成绩
    private final EnrollmentService enrollmentService; // 级联删除选课记录
    private final RewardPunishmentService rewardPunishmentService; // 级联删除奖惩记录

    public StudentService(DaoFactory factory, GradeService gradeService,
                          EnrollmentService enrollmentService, RewardPunishmentService rewardPunishmentService) {
        this.factory=factory;
        this.studentDao = factory.studentDao();
        this.deleteLogDao = factory.deleteLogDao();
        this.gradeService = gradeService;
        this.enrollmentService = enrollmentService;
        this.rewardPunishmentService = rewardPunishmentService;
    }

    /** 全部学生（按学号排序） */
    public List<Student> getAll() {
        return studentDao.findAll().stream()
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .collect(Collectors.toList());
    }

    /** 按姓名/学号关键字搜索（GUI 兼容保留） */
    public List<Student> search(String keyword) {
        return studentDao.search(keyword);
    }

    /** 多字段筛选（GUI 兼容保留） */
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

    // ============ 级联下拉选项（学院 → 专业 → 班级） ============

    /** 全部学院（去重、按名称排序） */
    public List<String> allColleges() {
        return getAll().stream()
                .map(Student::getCollege)
                .filter(v -> v != null && !v.isEmpty())
                .distinct().sorted().collect(Collectors.toList());
    }

    /** 某学院（为空表示全部）下的专业 */
    public List<String> allMajors(String college) {
        return getAll().stream()
                .filter(s -> equalsFilter(college, s.getCollege()))
                .map(Student::getMajor)
                .filter(v -> v != null && !v.isEmpty())
                .distinct().sorted().collect(Collectors.toList());
    }

    /** 某学院 + 专业下的班级 */
    public List<String> allClasses(String college, String major) {
        return getAll().stream()
                .filter(s -> equalsFilter(college, s.getCollege()))
                .filter(s -> equalsFilter(major, s.getMajor()))
                .map(Student::getClassName)
                .filter(v -> v != null && !v.isEmpty())
                .distinct().sorted().collect(Collectors.toList());
    }

    /** 按学院/专业/班级分组筛选学生（空条件表示不过滤） */
    public List<Student> filterByGroup(String college, String major, String className) {
        return getAll().stream()
                .filter(s -> equalsFilter(college, s.getCollege()))
                .filter(s -> equalsFilter(major, s.getMajor()))
                .filter(s -> equalsFilter(className, s.getClassName()))
                .collect(Collectors.toList());
    }

    // ============ 增加 / 修改 ============

    /** 增加学生（旧签名，GUI/测试兼容，新字段默认空） */
    public Student addStudent(String id, String name, String gender, String major,
                              String className, String college, String phone, String enrollYear) {
        return addStudent(id, name, gender, "", "", "", major, className, college, phone, enrollYear, "");
    }

    /** 增加学生（完整签名，CUI 使用） */
    public Student addStudent(String id, String name, String gender, String ethnicity,
                              String politicalStatus, String birthDate, String major,
                              String className, String college, String phone,
                              String enrollYear, String enrollmentStatus) {
        return factory.transaction(() -> {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("学号不能为空");
        }
        validateFields(id,name,gender,ethnicity,politicalStatus,birthDate,major,className,college,phone,enrollYear,enrollmentStatus);
        ProfileRules.student(birthDate,enrollYear);
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("姓名不能为空");
        }
        if (studentDao.findById(id.trim()).isPresent()) {
            throw new IllegalArgumentException("学号 " + id.trim() + " 已存在，不能重复添加");
        }
        Student s = new Student(id.trim(), name.trim(), nullToEmpty(gender), nullToEmpty(ethnicity),
                nullToEmpty(politicalStatus), nullToEmpty(birthDate), nullToEmpty(major),
                nullToEmpty(className), nullToEmpty(college), nullToEmpty(phone),
                nullToEmpty(enrollYear), nullToEmpty(enrollmentStatus));
        studentDao.save(s);
        return s;
    
        });
    }

    /** 修改学生（旧签名，GUI 兼容，新字段置空） */
    public Student updateStudent(String id, String name, String gender, String major,
                                 String className, String college, String phone, String enrollYear) {
        Student old=findById(id).orElseThrow(() -> new IllegalArgumentException("学生不存在"));
        return updateStudent(id,name,gender,old.getEthnicity(),old.getPoliticalStatus(),old.getBirthDate(),major,className,college,phone,enrollYear,old.getEnrollmentStatus());
    }

    /** 修改学生（完整签名，CUI 使用；学号为主键不可修改） */
    public Student updateStudent(String id, String name, String gender, String ethnicity,
                                 String politicalStatus, String birthDate, String major,
                                 String className, String college, String phone,
                                 String enrollYear, String enrollmentStatus) {
        return factory.transaction(() -> {
        Student existing = studentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("学号 " + id + " 不存在，无法修改"));
        validateFields(id,name,gender,ethnicity,politicalStatus,birthDate,major,className,college,phone,enrollYear,enrollmentStatus);
        ProfileRules.student(birthDate,enrollYear);
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("姓名不能为空");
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

    /** 删除学生信息：必须提供删除原因，并级联删除成绩/选课/奖惩记录。 */
    public void deleteStudent(String id, String reason) {
        factory.transaction(() -> {
        Student student = studentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("学号 " + id + " 不存在，无法删除"));
        if (reason == null || reason.trim().isEmpty() || reason.trim().length()>2048) {
            throw new IllegalArgumentException("删除学生必须填写删除原因（判定）");
        }
        gradeService.deleteByStudent(id);
        enrollmentService.deleteByStudent(id);
        rewardPunishmentService.deleteByStudent(id);
        studentDao.delete(id);
        deleteLogDao.add(new DeleteRecord(student.getId(), student.getName(), reason.trim()));
    
        return null;
        });
    }

    /** 查看删除记录（审计） */
    public List<DeleteRecord> getDeleteLog() {
        return deleteLogDao.findAll();
    }

    // ============ 工具 ============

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
    private static void validateFields(String... fields) {
        for (String value:fields) if (value!=null && value.trim().length()>120)
            throw new IllegalArgumentException("每个字段最多120个字符");
    }
}
