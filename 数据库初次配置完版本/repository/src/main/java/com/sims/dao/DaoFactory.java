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
    private final DerbyDatabase database;
    private final String description;
    private static class Holder { static final DaoFactory INSTANCE=defaults(); }
    private static DaoFactory defaults() {
        String storage=System.getProperty("sims.storage","file");
        if (storage.equalsIgnoreCase("file")) return file();
        if (!storage.equalsIgnoreCase("derby")) throw new IllegalArgumentException("sims.storage 应为 file 或 derby");
        return derby(Path.of(System.getProperty("sims.db",DataDir.file("derby-integrated").getPath())));
    }
    private DaoFactory(Path path) {
        database=path==null?null:new DerbyDatabase(path);
        studentDao=database==null?new FileStudentDao():new JdbcStudentDao(database);
        courseDao=database==null?new FileCourseDao():new JdbcCourseDao(database);
        gradeDao=database==null?new FileGradeDao():new JdbcGradeDao(database);
        enrollmentDao=database==null?new FileEnrollmentDao():new JdbcEnrollmentDao(database);
        deleteLogDao=database==null?new FileDeleteLogDao():new JdbcDeleteLogDao(database);
        description=path==null?"CSV 文件 · "+DataDir.dataDir().getAbsolutePath():"Derby Embedded · "+path.toAbsolutePath().normalize();
    }
    public static DaoFactory file() { return new DaoFactory(null); }
    public static DaoFactory derby(Path directory) { return new DaoFactory(directory); }
    public static DaoFactory getInstance() { return Holder.INSTANCE; }
    public StudentDao studentDao() { return studentDao; }
    public CourseDao courseDao() { return courseDao; }
    public GradeDao gradeDao() { return gradeDao; }
    public EnrollmentDao enrollmentDao() { return enrollmentDao; }
    public DeleteLogDao deleteLogDao() { return deleteLogDao; }
    public boolean isDerby() { return database!=null; }
    public String description() { return description; }
    public <T> T transaction(Supplier<T> action) { return database==null?action.get():database.transaction(action); }
    public void close() { if (database!=null) database.close(); }
}
