package com.sims.dao;
import com.sims.model.GradeChange;
import java.util.List;

public interface GradeChangeDao {
    List<GradeChange> findAll();
    void add(GradeChange change);
}
