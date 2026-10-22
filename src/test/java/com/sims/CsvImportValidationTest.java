package com.sims;

import com.sims.dao.DaoFactory;
import com.sims.service.CsvImportService;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.*;

public class CsvImportValidationTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path source;
    private DaoFactory factory;

    @Before public void open() throws Exception {
        source=temp.newFolder("source").toPath();
        factory=DaoFactory.derby(temp.getRoot().toPath().resolve("db"));
        write("students.csv","学号|姓名|性别|专业|班级|学院|联系方式|入学年份|民族|政治面貌|出生日期|学籍状态\n"
                +"S1|测试学生|女|专业|1班|学院|123|2024|汉族|群众|2005-02-03|在读\n");
        write("courses.csv","课程编号|课程名称|授课老师|学分|课程类别|授课学院|上课日期|开课学期\n"
                +"C1|Java|老师|3|必修课|学院|周一|2024-2025-1\n");
        write("enrollments.csv","学号|课程编号|学期|是否已修\nS1|C1|2024-2025-1|1\n");
        write("grades.csv","学号|课程编号|学期|成绩\nS1|C1|2024-2025-1|88\n");
        write("reward_punishments.csv","编号|学号|类型|名称/奖项|等级|金额/学分|学年|日期|事由/备注\n"
                +"RP1|S1|奖学金|奖项|校级|100元|2024-2025|2025-06-01|备注\n");
    }

    @After public void close() { factory.close(); }

    private void write(String name,String content) throws Exception {
        Files.writeString(source.resolve(name),content,StandardCharsets.UTF_8);
    }

    private void rejects(String name,String content,String field) throws Exception {
        String prior=Files.readString(source.resolve(name));
        try {
            write(name,content);
            byte[] original=Files.readAllBytes(source.resolve(name));
            IllegalArgumentException ex=assertThrows(IllegalArgumentException.class,()->CsvImportService.importInto(factory,source));
            assertTrue(ex.getMessage(),ex.getMessage().contains(name+" 第2条CSV记录"));
            assertTrue(ex.getMessage(),ex.getMessage().contains(field));
            assertArrayEquals(original,Files.readAllBytes(source.resolve(name)));
            assertTrue(factory.studentDao().findAll().isEmpty());
            assertTrue(factory.courseDao().findAll().isEmpty());
            assertTrue(factory.enrollmentDao().findAll().isEmpty());
            assertTrue(factory.gradeDao().findAll().isEmpty());
            assertTrue(factory.rewardPunishmentDao().findAll().isEmpty());
        } finally {
            write(name,prior);
        }
    }

    @Test public void invalidStudentDateAndYearFailBeforeAnyDatabaseWrite() throws Exception {
        String valid=Files.readString(source.resolve("students.csv"));
        rejects("students.csv",valid.replace("2005-02-03","2005-02-30"),"出生日期");
        rejects("students.csv",valid.replace("2024|汉族","20A4|汉族"),"入学年份");
    }

    @Test public void invalidSemesterInEachBusinessTableFailsBeforeAnyDatabaseWrite() throws Exception {
        for (String name:new String[]{"courses.csv","enrollments.csv","grades.csv"}) {
            String valid=Files.readString(source.resolve(name));
            rejects(name,valid.replace("2024-2025-1","2024-2026-3"),"学期");
        }
        write("grade_changes.csv","学号|课程编号|学期|原成绩|新成绩|原因|更正时间\n"
                +"S1|C1|2024-2026-3|70|88|修正|2025-06-01T12:00:00\n");
        rejects("grade_changes.csv",Files.readString(source.resolve("grade_changes.csv")),"学期");
    }

    @Test public void invalidRewardDateYearAndAmountFailBeforeAnyDatabaseWrite() throws Exception {
        String valid=Files.readString(source.resolve("reward_punishments.csv"));
        rejects("reward_punishments.csv",valid.replace("2025-06-01","2025-02-30"),"日期");
        rejects("reward_punishments.csv",valid.replace("2024-2025","2024-2026"),"学年");
        rejects("reward_punishments.csv",valid.replace("100元","abc"),"金额/学分");
        rejects("reward_punishments.csv",valid.replace("100元","-2元"),"金额/学分");
        rejects("reward_punishments.csv",valid.replace("100元","2学分"),"金额/学分");
    }

    @Test public void validLegacyShortSemesterAndUnitlessAmountUseManualEntryNormalization() throws Exception {
        for (String name:new String[]{"courses.csv","enrollments.csv","grades.csv"})
            write(name,Files.readString(source.resolve(name)).replace("2024-2025-1","2024-1"));
        write("reward_punishments.csv",Files.readString(source.resolve("reward_punishments.csv")).replace("100元","1250.50"));

        CsvImportService.importInto(factory,source);

        assertEquals("2024-1",factory.courseDao().findById("C1").orElseThrow().getSemester());
        assertEquals("2024-1",factory.enrollmentDao().findAll().get(0).getSemester());
        assertEquals("2024-1",factory.gradeDao().findAll().get(0).getSemester());
        assertEquals("1250.5元",factory.rewardPunishmentDao().findById("RP1").orElseThrow().getAmount());
    }
}
