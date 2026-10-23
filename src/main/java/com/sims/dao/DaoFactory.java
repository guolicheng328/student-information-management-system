package com.sims.dao;
import com.sims.dao.impl.*;
import com.sims.dao.jdbc.*;
import com.sims.util.DataDir;
import java.nio.file.Path;
import java.util.function.Supplier;

/** Selects storage without changing the teammate's DAO contracts or UI. */
public final class DaoFactory implements AutoCloseable {
    private final StudentDao studentDao;
    private final CourseDao courseDao;
    private final GradeDao gradeDao;
    private final EnrollmentDao enrollmentDao;
    private final DeleteLogDao deleteLogDao;
    private final GradeChangeDao gradeChangeDao;
    private final RewardPunishmentDao rewardPunishmentDao;
    private final ClassInfoDao classInfoDao;
    private final DerbyDatabase database;
    private final String description;
    private static class Holder { static final DaoFactory INSTANCE=defaults(); }
    private static DaoFactory defaults() {
        String storage=System.getProperty("sims.storage","file");
        if (storage.equalsIgnoreCase("file")) return file();
        if (!storage.equalsIgnoreCase("derby")) throw new IllegalArgumentException("sims.storage must be file or derby");
        return derby(Path.of(System.getProperty("sims.db",DataDir.file("derby-project2").getPath())));
    }
    private DaoFactory(Path path) {
        database=path==null?null:new DerbyDatabase(path);
        studentDao=database==null?new FileStudentDao():new JdbcStudentDao(database);
        courseDao=database==null?new FileCourseDao():new JdbcCourseDao(database);
        gradeDao=database==null?new FileGradeDao():new JdbcGradeDao(database);
        enrollmentDao=database==null?new FileEnrollmentDao():new JdbcEnrollmentDao(database);
        deleteLogDao=database==null?new FileDeleteLogDao():new JdbcDeleteLogDao(database);
        gradeChangeDao=database==null?new FileGradeChangeDao():new JdbcGradeChangeDao(database);
        rewardPunishmentDao=database==null?new FileRewardPunishmentDao():new JdbcRewardPunishmentDao(database);
        classInfoDao=database==null?new FileClassInfoDao():new JdbcClassInfoDao(database);
        description=path==null?"CSV file · "+DataDir.dataDir().getAbsolutePath():"Derby Embedded · "+path.toAbsolutePath().normalize();
    }
    public static DaoFactory file() { return new DaoFactory(null); }
    public static DaoFactory derby(Path directory) { return new DaoFactory(directory); }
    public static DaoFactory getInstance() { return Holder.INSTANCE; }
    public StudentDao studentDao() { return studentDao; }
    public CourseDao courseDao() { return courseDao; }
    public GradeDao gradeDao() { return gradeDao; }
    public EnrollmentDao enrollmentDao() { return enrollmentDao; }
    public DeleteLogDao deleteLogDao() { return deleteLogDao; }
    public GradeChangeDao gradeChangeDao() { return gradeChangeDao; }
    public RewardPunishmentDao rewardPunishmentDao() { return rewardPunishmentDao; }
    public ClassInfoDao classInfoDao() { return classInfoDao; }
    public boolean isDerby() { return database!=null; }
    public String description() { return description; }
    private int fileDepth;
    private boolean fileRollback;
    public synchronized <T> T transaction(Supplier<T> action) {
        if (database!=null) return database.transaction(action);
        if (fileDepth>0) {
            try { return action.get(); } catch (RuntimeException | Error ex) { fileRollback=true; throw ex; }
        }
        java.util.Map<Path,byte[]> before=new java.util.LinkedHashMap<>();
        try {
            for (String name:java.util.List.of("students.csv","courses.csv","grades.csv","enrollments.csv","delete_log.csv","grade_changes.csv","classes.csv","reward_punishments.csv")) {
                Path file=DataDir.file(name).toPath();
                before.put(file,java.nio.file.Files.exists(file)?java.nio.file.Files.readAllBytes(file):null);
            }
        } catch (java.io.IOException ex) { throw new IllegalStateException("Could not read the file transaction snapshot; operation not started",ex); }
        fileDepth=1; fileRollback=false;
        try {
            T result=action.get();
            if (fileRollback) throw new IllegalStateException("A transaction operation failed; file changes were rolled back");
            return result;
        } catch (RuntimeException | Error ex) {
            before.forEach((path,bytes) -> {
                try { if (bytes==null) java.nio.file.Files.deleteIfExists(path); else java.nio.file.Files.write(path,bytes); }
                catch (java.io.IOException failure) { ex.addSuppressed(failure); }
            });
            throw ex;
        } finally { fileDepth=0; }
    }
    public void close() { if (database!=null) database.close(); }
}
