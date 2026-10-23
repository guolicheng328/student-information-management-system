package com.sims.dao.impl;
import com.sims.dao.GradeChangeDao;
import com.sims.model.GradeChange;
import com.sims.util.CsvUtil;
import java.util.List;

public final class FileGradeChangeDao extends AbstractFileDao<GradeChange> implements GradeChangeDao {
    protected String fileName() { return "grade_changes.csv"; }
    protected String header() { return "Student ID|Course ID|Semester|Previous score|New score|Reason|Changed at"; }
    protected String toLine(GradeChange c) { return CsvUtil.join(c.studentId(), c.courseId(), c.semester(),
            Double.toString(c.oldScore()), Double.toString(c.newScore()), c.reason(), c.changedAt()); }
    protected GradeChange fromLine(List<String> f) {
        if (f.size() != 7) throw new IllegalStateException("Invalid grade correction record");
        return new GradeChange(f.get(0),f.get(1),f.get(2),Double.parseDouble(f.get(3)),
                Double.parseDouble(f.get(4)),f.get(5),f.get(6));
    }
    public List<GradeChange> findAll() { return loadAll(); }
    public void add(GradeChange c) { var rows=loadAll(); rows.add(c); saveAll(rows); }
}
