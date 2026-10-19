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
    public record Counts(int students,int courses,int enrollments,int grades,int auditRows) { }
    public static Counts importInto(DaoFactory factory,Path source) {
        if (!factory.isDerby()) throw new IllegalArgumentException("迁移目标必须为 Derby");
        var students=read(source.resolve("students.csv"),8,false,f->new Student(required(f,0),required(f,1),f.get(2),f.get(3),f.get(4),f.get(5),f.get(6),f.get(7)),s->List.of(s.getId()));
        var courses=read(source.resolve("courses.csv"),8,false,f->{
            double credit=finite(f.get(3));
            if (credit<=0) throw new IllegalArgumentException("学分必须大于0");
            CourseCategory category=CourseCategory.fromLabel(f.get(4));
            if (category==null) throw new IllegalArgumentException("未知课程类别");
            return new Course(required(f,0),required(f,1),f.get(2),credit,category,f.get(5),f.get(6),f.get(7));
        },c->List.of(c.getCourseId()));
        var enrollments=read(source.resolve("enrollments.csv"),4,false,f->{
            if (!f.get(3).equals("0") && !f.get(3).equals("1")) throw new IllegalArgumentException("已修状态必须为0或1");
            return new Enrollment(required(f,0),required(f,1),required(f,2),f.get(3).equals("1"));
        },e->List.of(e.getStudentId(),e.getCourseId(),e.getSemester()));
        var grades=read(source.resolve("grades.csv"),4,false,f->{
            double score=finite(f.get(3));
            if (score<0 || score>100) throw new IllegalArgumentException("成绩超出0～100");
            return new Grade(required(f,0),required(f,1),required(f,2),score);
        },g->List.of(g.getStudentId(),g.getCourseId(),g.getSemester()));
        // Audit history may not exist until the first deletion. No parent FK is expected here.
        var logs=read(source.resolve("delete_log.csv"),4,true,f->{
            DeleteRecord r=new DeleteRecord(); r.setStudentId(required(f,0)); r.setStudentName(required(f,1));
            r.setReason(required(f,2)); r.setTime(required(f,3)); return r;
        },null);
        return factory.transaction(()->{
            if (!factory.studentDao().findAll().isEmpty() || !factory.courseDao().findAll().isEmpty()
                    || !factory.gradeDao().findAll().isEmpty() || !factory.enrollmentDao().findAll().isEmpty()
                    || !factory.deleteLogDao().findAll().isEmpty())
                throw new IllegalArgumentException("目标数据库已有数据，拒绝覆盖或重复迁移");
            students.forEach(factory.studentDao()::save);
            courses.forEach(factory.courseDao()::save);
            enrollments.forEach(factory.enrollmentDao()::save);
            grades.forEach(factory.gradeDao()::save);
            logs.forEach(factory.deleteLogDao()::add);
            return new Counts(students.size(),courses.size(),enrollments.size(),grades.size(),logs.size());
        });
    }
    private static String required(List<String> fields,int i) {
        String value=fields.get(i);
        if (value.isBlank()) throw new IllegalArgumentException("必填字段为空"); return value;
    }
    private static double finite(String raw) {
        double value=Double.parseDouble(raw);
        if (!Double.isFinite(value)) throw new IllegalArgumentException("数值必须为有限数"); return value;
    }
    private static <T> List<T> read(Path file,int count,boolean optional,Function<List<String>,T> parse,Function<T,List<String>> key) {
        if (optional && !Files.exists(file)) return List.of();
        try {
            List<String> lines=Files.readAllLines(file);
            Map<String,String> headers=Map.of(
                    "students.csv","学号|姓名|性别|专业|班级|学院|联系方式|入学年份",
                    "courses.csv","课程编号|课程名称|授课老师|学分|课程类别|授课学院|上课日期|开课学期",
                    "enrollments.csv","学号|课程编号|学期|是否已修",
                    "grades.csv","学号|课程编号|学期|成绩",
                    "delete_log.csv","学号|姓名|删除原因|删除时间");
            if (lines.isEmpty() || !CsvUtil.split(lines.get(0).replace("\uFEFF","")).equals(CsvUtil.split(headers.get(file.getFileName().toString()))))
                throw new IllegalArgumentException("CSV缺少有效表头："+file);
            List<T> result=new ArrayList<>(); Set<List<String>> keys=new HashSet<>();
            for (int i=1;i<lines.size();i++) {
                if (lines.get(i).isBlank()) continue;
                try {
                    List<String> fields=CsvUtil.split(lines.get(i));
                    if (fields.size()!=count) throw new IllegalArgumentException("字段数应为"+count+"，不支持字段内竖线或换行");
                    T value=parse.apply(fields);
                    if (key!=null && !keys.add(key.apply(value))) throw new IllegalArgumentException("重复主键");
                    result.add(value);
                } catch (RuntimeException ex) { throw new IllegalArgumentException(file.getFileName()+" 第"+(i+1)+"行："+ex.getMessage(),ex); }
            }
            return result;
        } catch (IOException ex) { throw new IllegalArgumentException("无法完整读取CSV："+file,ex); }
    }
}
