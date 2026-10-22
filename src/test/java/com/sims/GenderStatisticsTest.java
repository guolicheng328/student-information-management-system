package com.sims;

import com.sims.dao.DaoFactory;
import com.sims.service.ReportService;
import com.sims.service.Services;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class GenderStatisticsTest {
    @Parameterized.Parameters(name="derby={0}") public static List<Object[]> storage() {
        return Arrays.asList(new Object[]{true},new Object[]{false});
    }
    @Parameterized.Parameter public boolean derby;
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Services services;

    @Before public void open() {
        System.setProperty("sims.data.dir",temp.getRoot().toPath().resolve("csv").toString());
        reopen();
    }

    private void reopen() {
        DaoFactory factory=derby?DaoFactory.derby(temp.getRoot().toPath().resolve("db")):DaoFactory.file();
        services=new Services(factory);
    }

    @After public void close() {
        if (services!=null) services.close();
        System.clearProperty("sims.data.dir");
    }

    @Test public void genderCountsKeepMissingAndUnrecognizedValuesSeparateAcrossRestart() {
        String[] genders={"男","女","","   ","其他"," 男 ",null};
        for (int i=0;i<genders.length;i++)
            services.studentService().addStudent("S"+i,"学生"+i,genders[i],"专业","班级","学院","","2025");

        Map<String,Integer> expected=Map.of("男",2,"女",1,"未填写",3,"未知",1);
        assertEquals(List.of("男","女","未填写","未知"),List.copyOf(services.reportService().studentGenderDistribution().keySet()));
        assertEquals(expected,services.reportService().studentGenderDistribution());
        assertEquals(genders.length,services.reportService().studentGenderDistribution().values().stream().mapToInt(Integer::intValue).sum());
        assertEquals("其他",services.studentService().findById("S4").orElseThrow().getGender());
        assertEquals("未填写",ReportService.genderCategory(null));

        services.close();
        reopen();
        assertEquals(expected,services.reportService().studentGenderDistribution());
        services.studentService().updateStudent("S4","学生4","女","专业","班级","学院","","2025");
        assertEquals(Map.of("男",2,"女",2,"未填写",3,"未知",0),services.reportService().studentGenderDistribution());
    }
}
