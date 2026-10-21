package com.sims;

import com.sims.dao.DaoFactory;
import com.sims.service.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class ProfileValidationTest {
    @Parameterized.Parameters(name="derby={0}") public static List<Object[]> stores() { return Arrays.asList(new Object[]{true},new Object[]{false}); }
    @Parameterized.Parameter public boolean derby;
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Services s;
    @Before public void open() {
        System.setProperty("sims.data.dir",temp.getRoot().toPath().resolve("csv").toString());
        s=new Services(derby?DaoFactory.derby(temp.getRoot().toPath().resolve("db")):DaoFactory.file());
    }
    @After public void close() { s.close();System.clearProperty("sims.data.dir"); }
    private void student(String birth,String year) { s.studentService().addStudent("S1","名字","女","汉族","群众",birth,"专业","班级","学院","123",year,"在读"); }
    @Test public void optionalFieldsRemainOptionalAndLeapDateIsAccepted() {
        student("","");
        s.studentService().updateStudent("S1","名字","女","汉族","群众","2004-02-29","专业","班级","学院","123","2024","在读");
        assertEquals("2004-02-29",s.studentService().findById("S1").orElseThrow().getBirthDate());
    }
    @Test public void invalidCalendarDateAndFutureBirthdayNeverInsertStudent() {
        for(String birth:List.of("2005-2-3","2023-02-29","2005-02-30","not-date",LocalDate.now().plusDays(1).toString())) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,()->student(birth,"2024"));assertEquals("出生日期",ex.field());
        }
        assertTrue(s.studentService().getAll().isEmpty());
    }
    @Test public void malformedEnrollmentYearNeverInsertsStudent() {
        for(String year:List.of("24","202A","0000","20244")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,()->student("2005-02-03",year));assertEquals("入学年份",ex.field());
        }
        assertTrue(s.studentService().getAll().isEmpty());
    }
    @Test public void invalidEditPreservesEveryOriginalField() {
        student("2005-02-03","2024");
        assertThrows(FieldValidationException.class,()->s.studentService().updateStudent("S1","不应保存","女","苗族","群众","2005-02-30","新专业","新班级","新学院","456","2024","休学"));
        var value=s.studentService().findById("S1").orElseThrow();assertEquals("名字",value.getName());assertEquals("汉族",value.getEthnicity());assertEquals("2005-02-03",value.getBirthDate());
    }
    @Test public void rewardDateAndAcademicYearMustBeValidWhenSupplied() {
        student("2005-02-03","2024");
        FieldValidationException year=assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().add("S1","奖学金","名称","","","2024-2026","2025-01-01",""));assertEquals("学年",year.field());
        FieldValidationException date=assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().add("S1","奖学金","名称","","","2024-2025","2025-02-30",""));assertEquals("日期",date.field());
        assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void rewardValidationFailurePreservesRecordAndBlankDateIsAllowed() {
        student("2005-02-03","2024");var r=s.rewardPunishmentService().add("S1","奖学金","原奖项","","","","","");
        assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().update(r.getId(),"S1","奖学金","不应保存","","","2024-2025","bad",""));
        assertEquals("原奖项",s.rewardPunishmentService().findById(r.getId()).orElseThrow().getTitle());
    }
}
