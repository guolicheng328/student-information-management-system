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
 * 学生管理服务：基础信息维护、新增、按学号删除（记录删除原因）。
 * 所有业务规则（唯一学号、必填校验、级联删除）集中在本层，界面层不直接触碰数据。
 */
public class StudentService {
    private final DaoFactory factory;

    private final StudentDao studentDao;
    private final DeleteLogDao deleteLogDao;
    private final GradeService gradeService;   // 级联删除成绩
    private final EnrollmentService enrollmentService; // 级联删除选课记录

    public StudentService(DaoFactory factory, GradeService gradeService, EnrollmentService enrollmentService) {
        this.factory = factory;
        this.studentDao = factory.studentDao();
        this.deleteLogDao = factory.deleteLogDao();
        this.gradeService = gradeService;
        this.enrollmentService = enrollmentService;
    }

    /** 全部学生（按学号排序） */
    public List<Student> getAll() {
        return studentDao.findAll().stream()
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .collect(Collectors.toList());
    }

    /** 按姓名/学号关键字搜索 */
    public List<Student> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAll();
        }
        String kw = keyword.trim();
        return getAll().stream()
                .filter(s -> s.getName().contains(kw) || s.getId().contains(kw))
                .collect(Collectors.toList());
    }

    public Optional<Student> findById(String id) {
        return studentDao.findById(id);
    }

    /**
     * 增加学生信息。
     *
     * @throws IllegalArgumentException 学号重复 / 必填字段缺失时抛出，供界面层提示
     */
    public Student addStudent(String id, String name, String gender, String major,
                              String className, String college, String phone, String enrollYear) {
        return factory.transaction(() -> {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("学号不能为空");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("姓名不能为空");
        }
        if (studentDao.findById(id.trim()).isPresent()) {
            throw new IllegalArgumentException("学号 " + id.trim() + " 已存在，不能重复添加");
        }
        Student s = new Student(id.trim(), name.trim(), nullToEmpty(gender), nullToEmpty(major),
                nullToEmpty(className), nullToEmpty(college), nullToEmpty(phone), nullToEmpty(enrollYear));
        studentDao.save(s);
        return s;
        });
    }

    /**
     * 删除学生信息：必须提供删除原因（判定），并级联删除其成绩与选课记录。
     *
     * @throws IllegalArgumentException 学生不存在 / 删除原因为空
     */
    public void deleteStudent(String id, String reason) {
        factory.transaction(() -> {
        Student student = studentDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("学号 " + id + " 不存在，无法删除"));
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("删除学生必须填写删除原因（判定）");
        }
        // 级联删除该生的成绩与选课记录
        gradeService.deleteByStudent(id);
        enrollmentService.deleteByStudent(id);
        studentDao.delete(id);
        // 记录审计日志
        deleteLogDao.add(new DeleteRecord(student.getId(), student.getName(), reason.trim()));
        return null;
        });
    }

    /** 查看删除记录（审计） */
    public List<DeleteRecord> getDeleteLog() {
        return deleteLogDao.findAll();
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
}
