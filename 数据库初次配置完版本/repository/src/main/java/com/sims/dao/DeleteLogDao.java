package com.sims.dao;

import com.sims.model.DeleteRecord;

import java.util.List;

/**
 * 删除记录（审计日志）数据访问接口（DAO 模式）。
 */
public interface DeleteLogDao {

    List<DeleteRecord> findAll();

    void add(DeleteRecord record);
}
