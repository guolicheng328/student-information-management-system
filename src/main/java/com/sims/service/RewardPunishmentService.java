package com.sims.service;

import com.sims.dao.DaoFactory;
import com.sims.dao.RewardPunishmentDao;
import com.sims.dao.StudentDao;
import com.sims.model.RewardPunishment;
import com.sims.model.Student;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 奖惩信息服务：处分 / 奖学金 / 竞赛获奖 记录的增删改查与分组筛选。
 */
public class RewardPunishmentService {

    private final RewardPunishmentDao dao;
    private final DaoFactory factory;
    private final StudentDao studentDao;

    public RewardPunishmentService(DaoFactory factory) {
        this.factory=factory;
        this.dao = factory.rewardPunishmentDao();
        this.studentDao = factory.studentDao();
    }

    public List<RewardPunishment> getAll() {
        return dao.findAll();
    }

    public Optional<RewardPunishment> findById(String id) {
        return dao.findById(id);
    }

    /** 新增奖惩记录（自动生成编号） */
    public RewardPunishment add(String studentId, String type, String title, String level,
                                String amount, String academicYear, String date, String note) {
        return factory.transaction(() -> {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("学号不能为空");
        }
        if (studentDao.findById(studentId.trim()).isEmpty()) {
            throw new IllegalArgumentException("学号 " + studentId.trim() + " 不存在");
        }
        if (type == null || !allTypes().contains(type.trim())) {
            throw new IllegalArgumentException("类型不能为空（处分/奖学金/竞赛获奖）");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("名称/奖项不能为空");
        }
        validateFields(studentId,type,title,level,amount,academicYear,date);
        String checkedAmount=ProfileRules.rewardAmount(type.trim(),amount);
        ProfileRules.reward(academicYear,date);
        if (note!=null && note.length()>2048) throw new IllegalArgumentException("备注最多2048个字符");
        RewardPunishment r = new RewardPunishment(nextId(), studentId.trim(), type.trim(),
                title.trim(), nullToEmpty(level), checkedAmount, nullToEmpty(academicYear),
                nullToEmpty(date), nullToEmpty(note));
        dao.save(r);
        return r;
    
        });
    }

    /** 修改奖惩记录（编号为主键不可改） */
    public RewardPunishment update(String id, String studentId, String type, String title, String level,
                                   String amount, String academicYear, String date, String note) {
        return factory.transaction(() -> {
        RewardPunishment r = dao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("记录编号 " + id + " 不存在"));
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("学号不能为空");
        }
        if (studentDao.findById(studentId.trim()).isEmpty()) {
            throw new IllegalArgumentException("学号 " + studentId.trim() + " 不存在");
        }
        if (type == null || !allTypes().contains(type.trim())) {
            throw new IllegalArgumentException("类型不能为空");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("名称/奖项不能为空");
        }
        validateFields(studentId,type,title,level,amount,academicYear,date);
        String checkedAmount=ProfileRules.rewardAmount(type.trim(),amount);
        ProfileRules.reward(academicYear,date);
        if (note!=null && note.length()>2048) throw new IllegalArgumentException("备注最多2048个字符");
        r.setStudentId(studentId.trim());
        r.setType(type.trim());
        r.setTitle(title.trim());
        r.setLevel(nullToEmpty(level));
        r.setAmount(checkedAmount);
        r.setAcademicYear(nullToEmpty(academicYear));
        r.setDate(nullToEmpty(date));
        r.setNote(nullToEmpty(note));
        dao.update(r);
        return r;
    
        });
    }

    public void delete(String id) {
        factory.transaction(() -> {
        if (dao.findById(id).isEmpty()) {
            throw new IllegalArgumentException("记录编号 " + id + " 不存在");
        }
        dao.delete(id);
    
        return null;
        });
    }

    /** 级联删除某学生全部奖惩记录 */
    public void deleteByStudent(String studentId) {
        factory.transaction(() -> {
        getAll().stream()
                .filter(r -> r.getStudentId().equals(studentId))
                .forEach(r -> dao.delete(r.getId()));
    
        return null;
        });
    }

    /** 按学院/专业/班级（学生分组）+ 类型 + 学年筛选 */
    public List<RewardPunishment> queryByGroup(String college, String major, String className,
                                               String type, String academicYear) {
        Set<String> ids = studentDao.findAll().stream()
                .filter(s -> eq(college, s.getCollege()))
                .filter(s -> eq(major, s.getMajor()))
                .filter(s -> eq(className, s.getClassName()))
                .map(Student::getId)
                .collect(Collectors.toSet());
        return getAll().stream()
                .filter(r -> ids.contains(r.getStudentId()))
                .filter(r -> eq(type, r.getType()))
                .filter(r -> eq(academicYear, r.getAcademicYear()))
                .collect(Collectors.toList());
    }

    /** 三种类型（下拉选项） */
    public List<String> allTypes() {
        return Arrays.asList(RewardPunishment.TYPE_PUNISHMENT,
                RewardPunishment.TYPE_SCHOLARSHIP, RewardPunishment.TYPE_COMPETITION);
    }

    /** 全部学年（去重排序，供下拉） */
    public List<String> allAcademicYears() {
        return getAll().stream()
                .map(RewardPunishment::getAcademicYear)
                .filter(v -> v != null && !v.isEmpty())
                .distinct().sorted().collect(Collectors.toList());
    }

    private String nextId() {
        int max = 0;
        for (RewardPunishment r : getAll()) {
            String id = r.getId();
            if (id != null && id.startsWith("RP")) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(2)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return String.format("RP%03d", max + 1);
    }

    private static boolean eq(String filter, String value) {
        return filter == null || filter.isEmpty() || filter.equals(value);
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v.trim();
    }
    private static void validateFields(String... values) {
        for (String value:values) if (value!=null && value.trim().length()>120) throw new IllegalArgumentException("每个字段最多120个字符");
    }
}
