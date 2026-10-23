package com.sims.dao;

import com.sims.model.DeleteRecord;

import java.util.List;


public interface DeleteLogDao {

    List<DeleteRecord> findAll();

    void add(DeleteRecord record);
}
