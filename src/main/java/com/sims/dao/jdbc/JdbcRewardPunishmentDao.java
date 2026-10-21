package com.sims.dao.jdbc;

import com.sims.dao.RewardPunishmentDao;
import com.sims.model.RewardPunishment;
import java.sql.*;
import java.util.Optional;

public final class JdbcRewardPunishmentDao extends AbstractJdbcDao<RewardPunishment> implements RewardPunishmentDao {
    public JdbcRewardPunishmentDao(DerbyDatabase db) {
        super(db,"reward_punishments","record_id,student_id,record_type,title,record_level,amount,academic_year,record_date,note",1);
    }
    protected RewardPunishment read(ResultSet r) throws SQLException {
        return new RewardPunishment(r.getString(1),r.getString(2),r.getString(3),r.getString(4),
                r.getString(5),r.getString(6),r.getString(7),r.getString(8),r.getString(9));
    }
    protected Object[] values(RewardPunishment r) {
        return new Object[]{r.getId(),r.getStudentId(),r.getType(),r.getTitle(),r.getLevel(),r.getAmount(),r.getAcademicYear(),r.getDate(),r.getNote()};
    }
    public Optional<RewardPunishment> findById(String id) { return findKey(id); }
    public void delete(String id) { deleteKey(id); }
}
