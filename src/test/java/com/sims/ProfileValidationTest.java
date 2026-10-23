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
    private void student(String birth,String year) { s.studentService().addStudent("S1","Name","Female","Han","Unaffiliated",birth,"Major","Class","College","123",year,"Enrolled"); }
    @Test public void optionalFieldsRemainOptionalAndLeapDateIsAccepted() {
        student("","");
        s.studentService().updateStudent("S1","Name","Female","Han","Unaffiliated","2004-02-29","Major","Class","College","123","2024","Enrolled");
        assertEquals("2004-02-29",s.studentService().findById("S1").orElseThrow().getBirthDate());
    }
    @Test public void invalidCalendarDateAndFutureBirthdayNeverInsertStudent() {
        for(String birth:List.of("2005-2-3","2023-02-29","2005-02-30","not-date",LocalDate.now().plusDays(1).toString())) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,()->student(birth,"2024"));assertEquals("Date of birth",ex.field());
        }
        assertTrue(s.studentService().getAll().isEmpty());
    }
    @Test public void malformedEnrollmentYearNeverInsertsStudent() {
        for(String year:List.of("24","202A","0000","20244")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,()->student("2005-02-03",year));assertEquals("Admission year",ex.field());
        }
        assertTrue(s.studentService().getAll().isEmpty());
    }
    @Test public void invalidEditPreservesEveryOriginalField() {
        student("2005-02-03","2024");
        assertThrows(FieldValidationException.class,()->s.studentService().updateStudent("S1","Must not save","Female","Miao","Unaffiliated","2005-02-30","New major","New class","New college","456","2024","On leave"));
        var value=s.studentService().findById("S1").orElseThrow();assertEquals("Name",value.getName());assertEquals("Han",value.getEthnicity());assertEquals("2005-02-03",value.getBirthDate());
    }
    @Test public void rewardDateAndAcademicYearMustBeValidWhenSupplied() {
        student("2005-02-03","2024");
        FieldValidationException year=assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().add("S1","Scholarship","Title","","","2024-2026","2025-01-01",""));assertEquals("Academic year",year.field());
        FieldValidationException date=assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().add("S1","Scholarship","Title","","","2024-2025","2025-02-30",""));assertEquals("Date",date.field());
        assertTrue(s.rewardPunishmentService().getAll().isEmpty());
    }
    @Test public void rewardValidationFailurePreservesRecordAndBlankDateIsAllowed() {
        student("2005-02-03","2024");var r=s.rewardPunishmentService().add("S1","Scholarship","Original award","","","","","");
        assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().update(r.getId(),"S1","Scholarship","Must not save","","","2024-2025","bad",""));
        assertEquals("Original award",s.rewardPunishmentService().findById(r.getId()).orElseThrow().getTitle());
    }
    @Test public void rewardAmountRulesDependOnTypeAndAcceptOptionalUnitAndDecimals() {
        student("2005-02-03","2024");
        var scholarship=s.rewardPunishmentService().add("S1","Scholarship","Scholarship",""," 8000 CNY ","","","");
        var decimalScholarship=s.rewardPunishmentService().add("S1","Scholarship","Small scholarship","","1250.50","","","");
        var competition=s.rewardPunishmentService().add("S1","Competition award","Competition","","1.25 credits","","","");
        var blankCompetition=s.rewardPunishmentService().add("S1","Competition award","Competition with no credits","","","","","");
        var punishment=s.rewardPunishmentService().add("S1","Disciplinary action","Warning","","","","","");
        assertEquals("8000 CNY",scholarship.getAmount());
        assertEquals("1250.5 CNY",decimalScholarship.getAmount());
        assertEquals("1.25 credits",competition.getAmount());
        assertEquals("",blankCompetition.getAmount());
        assertEquals("",punishment.getAmount());

        for(String value:List.of("-1","0","abc","1.234","2 credits")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,
                    ()->s.rewardPunishmentService().add("S1","Scholarship","Invalid amount","",value,"","",""));
            assertEquals("Amount / credits",ex.field());
        }
        for(String value:List.of("-0.5","0","abc","1.234","2CNY")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,
                    ()->s.rewardPunishmentService().add("S1","Competition award","Invalid credits","",value,"","",""));
            assertEquals("Amount / credits",ex.field());
        }
        for(String value:List.of("1","-1","abc","1.25","1CNY")) {
            FieldValidationException ex=assertThrows(FieldValidationException.class,
                    ()->s.rewardPunishmentService().add("S1","Disciplinary action","Disciplinary action","",value,"","",""));
            assertEquals("Amount / credits",ex.field());
        }
        assertEquals(5,s.rewardPunishmentService().getAll().size());
    }
    @Test public void invalidRewardAmountEditPreservesRecordAndValidTypeChangeNormalizesValue() {
        student("2005-02-03","2024");
        var record=s.rewardPunishmentService().add("S1","Scholarship","Original award","","100 CNY","","","");
        s.rewardPunishmentService().update(record.getId(),"S1","Scholarship","Updated","","250.50","","","");
        assertEquals("250.5 CNY",s.rewardPunishmentService().findById(record.getId()).orElseThrow().getAmount());
        assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().update(record.getId(),"S1","Scholarship","Must not save","","-2","","",""));
        var unchanged=s.rewardPunishmentService().findById(record.getId()).orElseThrow();
        assertEquals("Updated",unchanged.getTitle());assertEquals("250.5 CNY",unchanged.getAmount());
        assertThrows(FieldValidationException.class,()->s.rewardPunishmentService().update(record.getId(),"S1","Disciplinary action","Must not save","","1","","",""));
        var afterTypeFailure=s.rewardPunishmentService().findById(record.getId()).orElseThrow();
        assertEquals("Scholarship",afterTypeFailure.getType());assertEquals("Updated",afterTypeFailure.getTitle());
        var changed=s.rewardPunishmentService().update(record.getId(),"S1","Competition award","New type","","2.5 credits","","","");
        assertEquals("Competition award",changed.getType());assertEquals("2.5 credits",changed.getAmount());
    }
}
