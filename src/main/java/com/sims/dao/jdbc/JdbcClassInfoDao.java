package com.sims.dao.jdbc;

import com.sims.dao.ClassInfoDao;
import com.sims.model.ClassInfo;
import java.sql.*;
import java.util.Optional;

public final class JdbcClassInfoDao extends AbstractJdbcDao<ClassInfo> implements ClassInfoDao {
    public JdbcClassInfoDao(DerbyDatabase db) { super(db,"classes","class_name,head_teacher,counselor,phone",1); }
    protected ClassInfo read(ResultSet r) throws SQLException { return new ClassInfo(r.getString(1),r.getString(2),r.getString(3),r.getString(4)); }
    protected Object[] values(ClassInfo c) { return new Object[]{c.getClassName(),c.getHeadTeacher(),c.getCounselor(),c.getPhone()}; }
    public Optional<ClassInfo> findByClassName(String name) { return findKey(name); }
    public void delete(String name) { deleteKey(name); }
}
