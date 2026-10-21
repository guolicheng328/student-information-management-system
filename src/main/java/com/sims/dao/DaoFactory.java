package com.sims.dao;

import com.sims.dao.impl.FileClassInfoDao;
import com.sims.dao.impl.FileCourseDao;
import com.sims.dao.impl.FileDeleteLogDao;
import com.sims.dao.impl.FileEnrollmentDao;
import com.sims.dao.impl.FileGradeDao;
import com.sims.dao.impl.FileRewardPunishmentDao;
import com.sims.dao.impl.FileStudentDao;

/**
 * DAO 工厂（工厂模式 + 单例模式）。
 * <p>
 * 统一提供各 DAO 实例；Project 2 接入 Apache Derby 时，只需在本工厂中
 * 将实现类替换为数据库实现，上层（Service / UI）无需任何改动 —— 依赖倒置。
 */
public final class DaoFactory {

    private static final DaoFactory INSTANCE = new DaoFactory();

    private final StudentDao studentDao = new FileStudentDao();
    private final CourseDao courseDao = new FileCourseDao();
    private final GradeDao gradeDao = new FileGradeDao();
    private final EnrollmentDao enrollmentDao = new FileEnrollmentDao();
    private final DeleteLogDao deleteLogDao = new FileDeleteLogDao();
    private final RewardPunishmentDao rewardPunishmentDao = new FileRewardPunishmentDao();
    private final ClassInfoDao classInfoDao = new FileClassInfoDao();

    private DaoFactory() {
    }

    public static DaoFactory getInstance() {
        return INSTANCE;
    }

    public StudentDao studentDao() {
        return studentDao;
    }

    public CourseDao courseDao() {
        return courseDao;
    }

    public GradeDao gradeDao() {
        return gradeDao;
    }

    public EnrollmentDao enrollmentDao() {
        return enrollmentDao;
    }

    public DeleteLogDao deleteLogDao() {
        return deleteLogDao;
    }

    public RewardPunishmentDao rewardPunishmentDao() {
        return rewardPunishmentDao;
    }

    public ClassInfoDao classInfoDao() {
        return classInfoDao;
    }
}
