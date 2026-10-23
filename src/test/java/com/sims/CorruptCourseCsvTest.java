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
        String original="Course ID|Course name|Teacher|Credits|Category|College|Schedule|Semester\n"
                +"C1|Valid course|Teacher|3|Required|College|Monday|2025-2026-1\n"
                +"C2|Corrupt course|Teacher|abc|Elective|College|Tuesday|2025-2026-1\n"
                +"C3|Later course|Teacher|5|Required|College|Wednesday|2025-2026-1\n";
        Files.writeString(courses,original,StandardCharsets.UTF_8);
        FileTime originalTime=FileTime.fromMillis(1_700_000_000_000L);
        Files.setLastModifiedTime(courses,originalTime);
        byte[] originalBytes=Files.readAllBytes(courses);

        IllegalStateException readError=assertThrows(IllegalStateException.class,dao::findAll);
        assertTrue(readError.getMessage().contains("courses.csv"));
        assertTrue(readError.getMessage().contains("row 3 CSV record"));
        assertTrue(readError.getMessage().contains("C2"));
        assertTrue(readError.getMessage().contains("Credits"));
        assertTrue(readError.getMessage().contains("abc"));

        Course extra=new Course("C4","New course","Teacher",2,CourseCategory.ELECTIVE,"College","Thursday","2025-2026-1");
        assertThrows(IllegalStateException.class,() -> dao.save(extra));
        assertArrayEquals(originalBytes,Files.readAllBytes(courses));
        assertEquals(originalTime,Files.getLastModifiedTime(courses));
    }

    @Test public void missingZeroNegativeAndNonFiniteCreditsAreRejected() throws Exception {
        for (String invalid:List.of("","0","-2","NaN","Infinity","abc")) {
            String text="Course ID|Course name|Teacher|Credits|Category|College|Schedule|Semester\n"
                    +"C9|Course|Teacher|"+invalid+"|Required|College|Monday|2025-2026-1\n";
            Files.writeString(courses,text,StandardCharsets.UTF_8);
            IllegalStateException ex=assertThrows(IllegalStateException.class,dao::findAll);
            assertTrue(ex.getMessage().contains("row 2 CSV record"));
            assertTrue(ex.getMessage().contains("C9"));
            assertEquals(text,Files.readString(courses,StandardCharsets.UTF_8));
        }
    }
}
