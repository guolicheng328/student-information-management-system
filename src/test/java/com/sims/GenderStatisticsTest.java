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
        String[] genders={"Male","Female","","   ","Other"," Male ",null};
        for (int i=0;i<genders.length;i++)
            services.studentService().addStudent("S"+i,"Student"+i,genders[i],"Major","Class","College","","2025");

        Map<String,Integer> expected=Map.of("Male",2,"Female",1,"Not specified",3,"Unknown",1);
        assertEquals(List.of("Male","Female","Not specified","Unknown"),List.copyOf(services.reportService().studentGenderDistribution().keySet()));
        assertEquals(expected,services.reportService().studentGenderDistribution());
        assertEquals(genders.length,services.reportService().studentGenderDistribution().values().stream().mapToInt(Integer::intValue).sum());
        assertEquals("Other",services.studentService().findById("S4").orElseThrow().getGender());
        assertEquals("Not specified",ReportService.genderCategory(null));

        services.close();
        reopen();
        assertEquals(expected,services.reportService().studentGenderDistribution());
        services.studentService().updateStudent("S4","Student 4","Female","Major","Class","College","","2025");
        assertEquals(Map.of("Male",2,"Female",2,"Not specified",3,"Unknown",0),services.reportService().studentGenderDistribution());
    }
}
