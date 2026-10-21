package com.sims;
import com.sims.dao.DaoFactory;
import com.sims.service.Services;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

public class SchemaUpgradeTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    @Test public void failedCorrectionAuditInsertLeavesOriginalScoreUntouched() throws Exception {
        var directory=temp.getRoot().toPath().resolve("audit-failure");
        try (Services s=new Services(DaoFactory.derby(directory))) {
            s.studentService().addStudent("S1","名字","","","","","","");
            s.courseService().addCourse("C1","课程","",4,com.sims.model.CourseCategory.COMPULSORY,"","","2026-1");
            s.gradeService().saveGrade("S1","C1","2026-1",80);
            try (Connection c=DriverManager.getConnection("jdbc:derby:"+directory.toAbsolutePath()); Statement st=c.createStatement()) {
                st.executeUpdate("DROP TABLE grade_changes");
            }
            assertThrows(com.sims.dao.jdbc.PersistenceException.class,
                    () -> s.gradeService().correctGrade("S1","C1","2026-1",95,"复核"));
            assertEquals(80,s.gradeService().getAll().get(0).getScore(),0);
        }
    }
    @Test public void existingVersionOneDatabaseUpgradesWithoutLosingStudent() throws Exception {
        String url="jdbc:derby:"+temp.getRoot().toPath().resolve("old").toAbsolutePath();
        try (Connection c=DriverManager.getConnection(url+";create=true"); Statement statement=c.createStatement();
                var in=getClass().getResourceAsStream("/db/schema-v1.sql")) {
            for (String sql:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                if (!sql.isBlank()) statement.executeUpdate(sql);
            statement.executeUpdate("INSERT INTO students VALUES('old','旧数据','','','','','','')");
        }
        try (Services s=new Services(DaoFactory.derby(temp.getRoot().toPath().resolve("old")))) {
            assertEquals("旧数据",s.studentService().findById("old").orElseThrow().getName());
            assertTrue(s.gradeService().changes(null).isEmpty());
            try (Connection c=DriverManager.getConnection(url); Statement st=c.createStatement(); ResultSet r=st.executeQuery("SELECT version FROM sims_schema")) {
                assertTrue(r.next()); assertEquals(3,r.getInt(1));
            }
        }
    }
}
