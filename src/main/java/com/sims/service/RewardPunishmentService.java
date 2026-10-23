package com.sims.service;

import com.sims.dao.DaoFactory;
import com.sims.dao.RewardPunishmentDao;
import com.sims.dao.StudentDao;
import com.sims.model.RewardPunishment;
import com.sims.model.Student;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;


public class RewardPunishmentService {
    private static final List<String> TYPES=List.of(RewardPunishment.TYPE_PUNISHMENT,
            RewardPunishment.TYPE_SCHOLARSHIP,RewardPunishment.TYPE_COMPETITION);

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


    public RewardPunishment add(String studentId, String type, String title, String level,
                                String amount, String academicYear, String date, String note) {
        return factory.transaction(() -> {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID is required");
        }
        if (studentDao.findById(studentId.trim()).isEmpty()) {
            throw new IllegalArgumentException("Student ID " + studentId.trim() + " does not exist");
        }
        validateType(type);
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Award / action name is required");
        }
        validateFields(studentId,type,title,level,amount,academicYear,date);
        String checkedAmount=ProfileRules.rewardAmount(type.trim(),amount);
        ProfileRules.reward(academicYear,date);
        validateNote(note);
        RewardPunishment r = new RewardPunishment(nextId(), studentId.trim(), type.trim(),
                title.trim(), nullToEmpty(level), checkedAmount, nullToEmpty(academicYear),
                nullToEmpty(date), nullToEmpty(note));
        dao.save(r);
        return r;

        });
    }


    public RewardPunishment update(String id, String studentId, String type, String title, String level,
                                   String amount, String academicYear, String date, String note) {
        return factory.transaction(() -> {
        RewardPunishment r = dao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Record ID " + id + " does not exist"));
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Student ID is required");
        }
        if (studentDao.findById(studentId.trim()).isEmpty()) {
            throw new IllegalArgumentException("Student ID " + studentId.trim() + " does not exist");
        }
        validateType(type);
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Award / action name is required");
        }
        validateFields(studentId,type,title,level,amount,academicYear,date);
        String checkedAmount=ProfileRules.rewardAmount(type.trim(),amount);
        ProfileRules.reward(academicYear,date);
        validateNote(note);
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
            throw new IllegalArgumentException("Record ID " + id + " does not exist");
        }
        dao.delete(id);

        return null;
        });
    }


    public void deleteByStudent(String studentId) {
        factory.transaction(() -> {
        getAll().stream()
                .filter(r -> r.getStudentId().equals(studentId))
                .forEach(r -> dao.delete(r.getId()));

        return null;
        });
    }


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


    public List<String> allTypes() {
        return TYPES;
    }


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
    static void validateType(String type) {
        if (type == null || !TYPES.contains(type.trim()))
            throw new IllegalArgumentException("Type must be Disciplinary action, Scholarship, or Competition award");
    }
    static void validateNote(String note) {
        if (note!=null && note.length()>2048) throw new IllegalArgumentException("Notes must have at most 2048 characters");
    }
    static void validateFields(String... values) {
        for (String value:values) if (value!=null && value.trim().length()>120) throw new IllegalArgumentException("Each field must have at most 120 characters");
    }
}
