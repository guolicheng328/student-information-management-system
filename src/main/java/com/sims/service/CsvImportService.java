package com.sims.service;

import com.sims.dao.DaoFactory;
import com.sims.model.*;
import com.sims.util.CsvUtil;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

/** Explicit strict migration. It never uses FileDao's permissive, row-skipping reader. */
public final class CsvImportService {
    private CsvImportService() { }
    public record Counts(int students,int courses,int enrollments,int grades,int auditRows,int classes,int rewards) { }
    public static Counts importInto(DaoFactory factory,Path source) {
        if (!factory.isDerby()) throw new IllegalArgumentException("迁移目标必须为 Derby");
        var students=read(source.resolve("students.csv"),8,false,f->{
            String birth=f.size()==12?optional(f.get(10)):"";
            String year=optional(f.get(7));
            StudentService.validateFields(f.toArray(String[]::new));
            ProfileRules.student(birth,year);
            Student value=new Student(required(f,0),required(f,1),optional(f.get(2)),optional(f.get(3)),
                    optional(f.get(4)),optional(f.get(5)),optional(f.get(6)),year);
            if (f.size()==12) { value.setEthnicity(optional(f.get(8)));value.setPoliticalStatus(optional(f.get(9)));
                value.setBirthDate(birth);value.setEnrollmentStatus(optional(f.get(11))); }
            return value;
        },value->List.of(value.getId()));
        var classes=read(source.resolve("classes.csv"),4,true,f -> new ClassInfo(required(f,0),f.get(1),f.get(2),f.get(3)),c -> List.of(c.getClassName()));
        var rewards=read(source.resolve("reward_punishments.csv"),9,true,f -> {
            String type=required(f,2), amount=optional(f.get(5));
            RewardPunishmentService.validateType(type);
            RewardPunishmentService.validateFields(f.get(1),f.get(2),f.get(3),f.get(4),f.get(5),f.get(6),f.get(7));
            RewardPunishmentService.validateNote(f.get(8));
            String checkedAmount=ProfileRules.rewardAmount(type,amount);
            ProfileRules.reward(f.get(6),f.get(7));
            return new RewardPunishment(required(f,0),required(f,1),type,required(f,3),optional(f.get(4)),
                    checkedAmount,optional(f.get(6)),optional(f.get(7)),optional(f.get(8)));
        },r -> List.of(r.getId()));
        var courses=read(source.resolve("courses.csv"),8,false,f->{
            double credit=positiveCredit(f.get(3));
            CourseCategory category=CourseCategory.fromLabel(f.get(4));
            if (category==null) throw new IllegalArgumentException("未知课程类别");
            return new Course(required(f,0),required(f,1),f.get(2),credit,category,f.get(5),f.get(6),SemesterRules.normalize(f.get(7)));
        },c->List.of(c.getCourseId()));
        var enrollments=read(source.resolve("enrollments.csv"),4,false,f->{
            if (!f.get(3).equals("0") && !f.get(3).equals("1")) throw new IllegalArgumentException("已修状态必须为0或1");
            return new Enrollment(required(f,0),required(f,1),SemesterRules.normalize(f.get(2)),f.get(3).equals("1"));
        },e->List.of(e.getStudentId(),e.getCourseId(),e.getSemester()));
        var grades=read(source.resolve("grades.csv"),4,false,f->{
            double score=finite(f.get(3));
            if (score<0 || score>100) throw new IllegalArgumentException("成绩超出0～100");
            return new Grade(required(f,0),required(f,1),SemesterRules.normalize(f.get(2)),score);
        },g->List.of(g.getStudentId(),g.getCourseId(),g.getSemester()));
        // Audit history may not exist until the first deletion. No parent FK is expected here.
        var logs=read(source.resolve("delete_log.csv"),4,true,f->{
            DeleteRecord r=new DeleteRecord(); r.setStudentId(required(f,0)); r.setStudentName(required(f,1));
            r.setReason(required(f,2)); r.setTime(required(f,3)); return r;
        },null);
        var changes=read(source.resolve("grade_changes.csv"),7,true,f -> new GradeChange(required(f,0),required(f,1),
                SemesterRules.normalize(f.get(2)),finite(f.get(3)),finite(f.get(4)),required(f,5),required(f,6)),null);
        return factory.transaction(()->{
            if (!factory.studentDao().findAll().isEmpty() || !factory.courseDao().findAll().isEmpty()
                    || !factory.gradeDao().findAll().isEmpty() || !factory.enrollmentDao().findAll().isEmpty()
                    || !factory.deleteLogDao().findAll().isEmpty() || !factory.gradeChangeDao().findAll().isEmpty()
                    || !factory.classInfoDao().findAll().isEmpty() || !factory.rewardPunishmentDao().findAll().isEmpty())
                throw new IllegalArgumentException("目标数据库已有数据，拒绝覆盖或重复迁移");
            students.forEach(factory.studentDao()::save);
            courses.forEach(factory.courseDao()::save);
            enrollments.forEach(factory.enrollmentDao()::save);
            grades.forEach(factory.gradeDao()::save);
            classes.forEach(factory.classInfoDao()::save);
            rewards.forEach(factory.rewardPunishmentDao()::save);
            logs.forEach(factory.deleteLogDao()::add);
            changes.forEach(factory.gradeChangeDao()::add);
            return new Counts(students.size(),courses.size(),enrollments.size(),grades.size(),logs.size()+changes.size(),classes.size(),rewards.size());
        });
    }
    private static String required(List<String> fields,int i) {
        String value=fields.get(i);
        if (value.isBlank()) throw new IllegalArgumentException("必填字段为空"); return value.trim();
    }
    private static String optional(String value) { return value==null?"":value.trim(); }
    private static double finite(String raw) {
        double value=Double.parseDouble(raw);
        if (!Double.isFinite(value)) throw new IllegalArgumentException("数值必须为有限数"); return value;
    }
    private static double positiveCredit(String raw) {
        double credit;
        try { credit=Double.parseDouble(raw); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("学分“"+raw+"”不是有效数字",ex); }
        if (!Double.isFinite(credit) || credit<=0)
            throw new IllegalArgumentException("学分“"+raw+"”必须是大于0的有限数字");
        return credit;
    }
    private static <T> List<T> read(Path file,int count,boolean optional,Function<List<String>,T> parse,Function<T,List<String>> key) {
        if (optional && !Files.exists(file)) return List.of();
        try {
            List<String> lines=CsvUtil.records(Files.readAllLines(file));
            Map<String,String> headers=Map.of(
                    "students.csv","学号|姓名|性别|专业|班级|学院|联系方式|入学年份",
                    "classes.csv","班级名称|班主任|辅导员|联系电话",
                    "reward_punishments.csv","编号|学号|类型|名称/奖项|等级|金额/学分|学年|日期|事由/备注",
                    "courses.csv","课程编号|课程名称|授课老师|学分|课程类别|授课学院|上课日期|开课学期",
                    "enrollments.csv","学号|课程编号|学期|是否已修",
                    "grades.csv","学号|课程编号|学期|成绩",
                    "delete_log.csv","学号|姓名|删除原因|删除时间",
                    "grade_changes.csv","学号|课程编号|学期|原成绩|新成绩|原因|更正时间");
            String expected=headers.get(file.getFileName().toString());
            boolean extended=file.getFileName().toString().equals("students.csv") && !lines.isEmpty()
                    && CsvUtil.split(lines.get(0).replace("\uFEFF","")).equals(CsvUtil.split(expected+"|民族|政治面貌|出生日期|学籍状态"));
            if (lines.isEmpty() || (!extended && !CsvUtil.split(lines.get(0).replace("\uFEFF","")).equals(CsvUtil.split(expected))))
                throw new IllegalArgumentException("CSV缺少有效表头："+file);
            int fieldCount=extended?12:count;
            List<T> result=new ArrayList<>(); Set<List<String>> keys=new HashSet<>();
            for (int i=1;i<lines.size();i++) {
                if (lines.get(i).isBlank()) continue;
                try {
                    List<String> fields=CsvUtil.split(lines.get(i));
                    if (fields.size()!=fieldCount) throw new IllegalArgumentException("字段数应为"+fieldCount);
                    T value=parse.apply(fields);
                    if (key!=null && !keys.add(key.apply(value))) throw new IllegalArgumentException("重复主键");
                    result.add(value);
                } catch (RuntimeException ex) {
                    String detail=ex instanceof FieldValidationException field ? field.field()+"："+ex.getMessage() : ex.getMessage();
                    throw new IllegalArgumentException(file.getFileName()+" 第"+(i+1)+"条CSV记录："+detail,ex);
                }
            }
            return result;
        } catch (IOException ex) { throw new IllegalArgumentException("无法完整读取CSV："+file,ex); }
    }
}
