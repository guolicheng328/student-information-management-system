package com.sims.dao;

import com.sims.model.RewardPunishment;

import java.util.List;
import java.util.Optional;


public interface RewardPunishmentDao {

    List<RewardPunishment> findAll();

    Optional<RewardPunishment> findById(String id);

    void save(RewardPunishment rewardPunishment);


    boolean update(RewardPunishment rewardPunishment);

    void delete(String id);

    void saveAll(List<RewardPunishment> list);
}
