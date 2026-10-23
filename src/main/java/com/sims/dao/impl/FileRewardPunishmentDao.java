package com.sims.dao.impl;

import com.sims.dao.RewardPunishmentDao;
import com.sims.model.RewardPunishment;
import com.sims.util.CsvUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class FileRewardPunishmentDao extends AbstractFileDao<RewardPunishment> implements RewardPunishmentDao {

    @Override
    protected String fileName() {
        return "reward_punishments.csv";
    }

    @Override
    protected String header() {
        return "ID|Student ID|Type|Award / action|Level|Amount / credits|Academic year|Date|Reason / notes";
    }

    @Override
    protected String toLine(RewardPunishment r) {
        return CsvUtil.join(r.getId(), r.getStudentId(), r.getType(), r.getTitle(), r.getLevel(),
                r.getAmount(), r.getAcademicYear(), r.getDate(), r.getNote());
    }

    @Override
    protected RewardPunishment fromLine(List<String> f) {
        try {
            RewardPunishment r = new RewardPunishment();
            r.setId(get(f, 0));
            r.setStudentId(get(f, 1));
            r.setType(get(f, 2));
            r.setTitle(get(f, 3));
            r.setLevel(get(f, 4));
            r.setAmount(get(f, 5));
            r.setAcademicYear(get(f, 6));
            r.setDate(get(f, 7));
            r.setNote(get(f, 8));
            if (r.getId() == null || r.getId().isEmpty()) {
                return null;
            }
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    private static String get(List<String> f, int i) {
        return i < f.size() ? f.get(i) : "";
    }

    @Override
    public List<RewardPunishment> findAll() {
        return loadAll();
    }

    @Override
    public Optional<RewardPunishment> findById(String id) {
        return findAll().stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    @Override
    public void save(RewardPunishment rewardPunishment) {
        List<RewardPunishment> all = new ArrayList<>(loadAll());
        all.removeIf(r -> r.getId().equals(rewardPunishment.getId()));
        all.add(rewardPunishment);
        saveAll(all);
    }

    @Override
    public boolean update(RewardPunishment rewardPunishment) {
        List<RewardPunishment> all = new ArrayList<>(loadAll());
        int idx = -1;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().equals(rewardPunishment.getId())) {
                idx = i;
                break;
            }
        }
        if (idx < 0) {
            return false;
        }
        all.set(idx, rewardPunishment);
        saveAll(all);
        return true;
    }

    @Override
    public void delete(String id) {
        List<RewardPunishment> all = new ArrayList<>(loadAll());
        all.removeIf(r -> r.getId().equals(id));
        saveAll(all);
    }

    @Override
    public void saveAll(List<RewardPunishment> list) {
        super.saveAll(list);
    }
}
