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
    @Test public void rewardAmountRulesDependOnTypeAndAcceptOptionalUnitAndDecimals() {
        student("2005-02-03","2024");
        var scholarship=s.rewardPunishmentService().add("S1","奖学金","奖学金",""," 8000 元 ","","","");
        var decimalScholarship=s.rewardPunishmentService().add("S1","奖学金","小额奖学金","","1250.50","","","");
        var competition=s.rewardPunishmentService().add("S1","竞赛获奖","竞赛","","1.25学分","","","");
        var blankCompetition=s.rewardPunishmentService().add("S1","竞赛获奖","无学分竞赛","","","","","");
        var punishment=s.rewardPunishmentService().add("S1","处分","警告","","","","","");
        assertEquals("8000元",scholarship.getAmount());
        assertEquals("1250.5元",decimalScholarship.getAmount());
        assertEquals("1.25学分",competition.getAmount());
        assertEquals("",blankCompetition.getAmount());
        assertEquals("",punishment.getAmount());

        for(String value:List.of("-1","0","abc","1.234","2学分")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,
                    ()->s.rewardPunishmentService().add("S1","奖学金","无效金额","",value,"","",""));
            assertEquals("金额/学分",ex.field());
        }
        for(String value:List.of("-0.5","0","abc","1.234","2元")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,
                    ()->s.rewardPunishmentService().add("S1","竞赛获奖","无效学分","",value,"","",""));
            assertEquals("金额/学分",ex.field());
        }
        for(String value:List.of("1","-1","abc","1.25","1元")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,
                    ()->s.rewardPunishmentService().add("S1","处分","处分","",value,"","",""));
            assertEquals("金额/学分",ex.field());
        }
        assertEquals(5,s.rewardPunishmentService().getAll().size());
    }
    @Test public void invalidRewardAmountEditPreservesRecordAndValidTypeChangeNormalizesValue() {
        student("2005-02-03","2024");
        var record=s.rewardPunishmentService().add("S1","奖学金","原奖项","","100元","","","");
        s.rewardPunishmentService().update(record.getId(),"S1","奖学金","修改后","","250.50","","","");
        assertEquals("250.5元",s.rewardPunishmentService().findById(record.getId()).orElseThrow().getAmount());
        assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().update(record.getId(),"S1","奖学金","不应保存","","-2","","",""));
        var unchanged=s.rewardPunishmentService().findById(record.getId()).orElseThrow();
        assertEquals("修改后",unchanged.getTitle());assertEquals("250.5元",unchanged.getAmount());
        assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().update(record.getId(),"S1","处分","不应保存","","1","","",""));
        var afterTypeFailure=s.rewardPunishmentService().findById(record.getId()).orElseThrow();
        assertEquals("奖学金",afterTypeFailure.getType());assertEquals("修改后",afterTypeFailure.getTitle());
        var changed=s.rewardPunishmentService().update(record.getId(),"S1","竞赛获奖","新类型","","2.5学分","","","");
        assertEquals("竞赛获奖",changed.getType());assertEquals("2.5学分",changed.getAmount());
    }
}
