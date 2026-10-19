package com.sims.dao.impl;

import com.sims.dao.DeleteLogDao;
import com.sims.model.DeleteRecord;
import com.sims.util.CsvUtil;

import java.util.List;

/**
 * 基于文件（CSV）的删除记录（审计日志）DAO 实现。
 */
public class FileDeleteLogDao extends AbstractFileDao<DeleteRecord> implements DeleteLogDao {

    @Override
    protected String fileName() {
        return "delete_log.csv";
    }

    @Override
    protected String header() {
        return "学号|姓名|删除原因|删除时间";
    }

    @Override
    protected String toLine(DeleteRecord r) {
        return CsvUtil.join(r.getStudentId(), r.getStudentName(), r.getReason(), r.getTime());
    }

    @Override
    protected DeleteRecord fromLine(List<String> f) {
        try {
            DeleteRecord r = new DeleteRecord();
            r.setStudentId(get(f, 0));
            r.setStudentName(get(f, 1));
            r.setReason(get(f, 2));
            r.setTime(get(f, 3));
            if (r.getStudentId().isEmpty()) {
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
    public List<DeleteRecord> findAll() {
        return loadAll();
    }

    @Override
    public void add(DeleteRecord record) {
        List<DeleteRecord> all = loadAll();
        all.add(record);
        saveAll(all);
    }
}
