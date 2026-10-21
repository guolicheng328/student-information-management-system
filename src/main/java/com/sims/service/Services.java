package com.sims.service;

import com.sims.dao.DaoFactory;

/**
 * 服务组合根（Composition Root / 门面）：统一装配各业务服务。
 * UI 与 CUI 均通过本类获取服务，保证数据层只有一个入口（单例）。
 */
public final class Services implements AutoCloseable {

    private static class Holder { private static final Services INSTANCE = new Services(DaoFactory.getInstance()); }

    private final DaoFactory factory;
    private final GpaPolicy gpaPolicy = new FivePointGpaPolicy();

    private final GradeService gradeService;
    private final EnrollmentService enrollmentService;
    private final CourseService courseService;
    private final RewardPunishmentService rewardPunishmentService;
    private final ClassInfoService classInfoService;
    private final StudentService studentService;
    private final ReportService reportService;

    public Services(DaoFactory factory) {
        this.factory=factory;
        this.gradeService = new GradeService(factory, gpaPolicy);
        this.enrollmentService = new EnrollmentService(factory);
        this.courseService = new CourseService(factory);
        this.rewardPunishmentService = new RewardPunishmentService(factory);
        this.classInfoService = new ClassInfoService(factory);
        this.studentService = new StudentService(factory, gradeService, enrollmentService, rewardPunishmentService);
        this.reportService = new ReportService(studentService, courseService, gradeService, enrollmentService,
                rewardPunishmentService, gpaPolicy,classInfoService);
    }

    public static Services get() {
        return Holder.INSTANCE;
    }

    public StudentService studentService() { return studentService; }
    public CourseService courseService() { return courseService; }
    public GradeService gradeService() { return gradeService; }
    public EnrollmentService enrollmentService() { return enrollmentService; }
    public RewardPunishmentService rewardPunishmentService() { return rewardPunishmentService; }
    public ClassInfoService classInfoService() { return classInfoService; }
    public ReportService reportService() { return reportService; }
    public GpaPolicy gpaPolicy() { return gpaPolicy; }
    public <T> T transaction(java.util.function.Supplier<T> work) { return factory.transaction(work); }
    public String storageDescription() { return factory.description(); }
    public void close() { factory.close(); }
}
