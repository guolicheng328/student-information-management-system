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
        write("students.csv","Student ID|Name|Gender|Major|Class|College|Contact|Admission year|Ethnicity|Political status|Date of birth|Enrollment status\n"
                +"S1|Test student|Female|Major|Class 1|College|123|2024|Han|Unaffiliated|2005-02-03|Enrolled\n");
        write("courses.csv","Course ID|Course name|Teacher|Credits|Category|College|Schedule|Semester\n"
                +"C1|Java|Teacher|3|Required|College|Monday|2024-2025-1\n");
        write("enrollments.csv","Student ID|Course ID|Semester|Completed\nS1|C1|2024-2025-1|1\n");
        write("grades.csv","Student ID|Course ID|Semester|Score\nS1|C1|2024-2025-1|88\n");
        write("reward_punishments.csv","ID|Student ID|Type|Award / action|Level|Amount / credits|Academic year|Date|Reason / notes\n"
                +"RP1|S1|Scholarship|Award|University level|100 CNY|2024-2025|2025-06-01|Notes\n");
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
            assertTrue(ex.getMessage(),ex.getMessage().contains(name+" row 2 CSV record"));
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
        rejects("students.csv",valid.replace("2005-02-03","2005-02-30"),"Date of birth");
        rejects("students.csv",valid.replace("2024|Han","20A4|Han"),"Admission year");
    }

    @Test public void invalidSemesterInEachBusinessTableFailsBeforeAnyDatabaseWrite() throws Exception {
        for (String name:new String[]{"courses.csv","enrollments.csv","grades.csv"}) {
            String valid=Files.readString(source.resolve(name));
            rejects(name,valid.replace("2024-2025-1","2024-2026-3"),"Semester");
        }
        write("grade_changes.csv","Student ID|Course ID|Semester|Previous score|New score|Reason|Changed at\n"
                +"S1|C1|2024-2026-3|70|88|Correction|2025-06-01T12:00:00\n");
        rejects("grade_changes.csv",Files.readString(source.resolve("grade_changes.csv")),"Semester");
    }

    @Test public void invalidRewardDateYearAndAmountFailBeforeAnyDatabaseWrite() throws Exception {
        String valid=Files.readString(source.resolve("reward_punishments.csv"));
        rejects("reward_punishments.csv",valid.replace("2025-06-01","2025-02-30"),"Date");
        rejects("reward_punishments.csv",valid.replace("2024-2025","2024-2026"),"Academic year");
        rejects("reward_punishments.csv",valid.replace("100 CNY","abc"),"Amount / credits");
        rejects("reward_punishments.csv",valid.replace("100 CNY","-2 CNY"),"Amount / credits");
        rejects("reward_punishments.csv",valid.replace("100 CNY","2 credits"),"Amount / credits");
    }

    @Test public void validLegacyShortSemesterAndUnitlessAmountUseManualEntryNormalization() throws Exception {
        for (String name:new String[]{"courses.csv","enrollments.csv","grades.csv"})
            write(name,Files.readString(source.resolve(name)).replace("2024-2025-1","2024-1"));
        write("reward_punishments.csv",Files.readString(source.resolve("reward_punishments.csv")).replace("100 CNY","1250.50"));

        CsvImportService.importInto(factory,source);

        assertEquals("2024-1",factory.courseDao().findById("C1").orElseThrow().getSemester());
        assertEquals("2024-1",factory.enrollmentDao().findAll().get(0).getSemester());
        assertEquals("2024-1",factory.gradeDao().findAll().get(0).getSemester());
        assertEquals("1250.5 CNY",factory.rewardPunishmentDao().findById("RP1").orElseThrow().getAmount());
    }
}
