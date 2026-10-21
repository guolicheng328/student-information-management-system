package com.sims.dao;

import com.sims.model.RewardPunishment;

import java.util.List;
import java.util.Optional;

/**
 * 奖惩记录数据访问接口（DAO 模式）。
 */
public interface RewardPunishmentDao {

    List<RewardPunishment> findAll();

    Optional<RewardPunishment> findById(String id);

    void save(RewardPunishment rewardPunishment);

    /** 更新已存在记录；返回 false 表示编号不存在 */
    boolean update(RewardPunishment rewardPunishment);

    void delete(String id);

    void saveAll(List<RewardPunishment> list);
}
