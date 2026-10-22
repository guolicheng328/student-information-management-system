package com.sims;

import com.sims.dao.impl.FileCourseDao;
import com.sims.model.Course;
import com.sims.model.CourseCategory;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;

import static org.junit.Assert.*;

public class CorruptCourseCsvTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path courses;
    private FileCourseDao dao;

    @Before public void open() throws Exception {
        Path data=temp.newFolder("data").toPath();
        System.setProperty("sims.data.dir",data.toString());
        courses=data.resolve("courses.csv");
        dao=new FileCourseDao();
    }

    @After public void close() { System.clearProperty("sims.data.dir"); }

    @Test public void invalidCreditReportsCourseAndRecordWithoutChangingOriginalFile() throws Exception {
        String original="课程编号|课程名称|授课老师|学分|课程类别|授课学院|上课日期|开课学期\n"
                +"C1|正常课程|老师|3|必修课|学院|周一|2025-2026-1\n"
                +"C2|损坏课程|老师|abc|选修课|学院|周二|2025-2026-1\n"
                +"C3|后续课程|老师|5|必修课|学院|周三|2025-2026-1\n";
        Files.writeString(courses,original,StandardCharsets.UTF_8);
        FileTime originalTime=FileTime.fromMillis(1_700_000_000_000L);
        Files.setLastModifiedTime(courses,originalTime);
        byte[] originalBytes=Files.readAllBytes(courses);

        IllegalStateException readError=assertThrows(IllegalStateException.class,dao::findAll);
        assertTrue(readError.getMessage().contains("courses.csv"));
        assertTrue(readError.getMessage().contains("第3条CSV记录"));
        assertTrue(readError.getMessage().contains("C2"));
        assertTrue(readError.getMessage().contains("学分"));
        assertTrue(readError.getMessage().contains("abc"));

        Course extra=new Course("C4","新课程","老师",2,CourseCategory.ELECTIVE,"学院","周四","2025-2026-1");
        assertThrows(IllegalStateException.class,() -> dao.save(extra));
        assertArrayEquals(originalBytes,Files.readAllBytes(courses));
        assertEquals(originalTime,Files.getLastModifiedTime(courses));
    }

    @Test public void missingZeroNegativeAndNonFiniteCreditsAreRejected() throws Exception {
        for (String invalid:List.of("","0","-2","NaN","Infinity","abc")) {
            String text="课程编号|课程名称|授课老师|学分|课程类别|授课学院|上课日期|开课学期\n"
                    +"C9|课程|老师|"+invalid+"|必修课|学院|周一|2025-2026-1\n";
            Files.writeString(courses,text,StandardCharsets.UTF_8);
            IllegalStateException ex=assertThrows(IllegalStateException.class,dao::findAll);
            assertTrue(ex.getMessage().contains("第2条CSV记录"));
            assertTrue(ex.getMessage().contains("C9"));
            assertEquals(text,Files.readString(courses,StandardCharsets.UTF_8));
        }
    }
}
