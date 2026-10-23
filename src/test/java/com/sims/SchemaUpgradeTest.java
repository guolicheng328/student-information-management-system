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
            s.studentService().addStudent("S1","Name","","","","","","");
            s.courseService().addCourse("C1","Course","",4,com.sims.model.CourseCategory.COMPULSORY,"","","2026-1");
            s.gradeService().saveGrade("S1","C1","2026-1",80);
            try (Connection c=DriverManager.getConnection("jdbc:derby:"+directory.toAbsolutePath()); Statement st=c.createStatement()) {
                st.executeUpdate("DROP TABLE grade_changes");
            }
            assertThrows(com.sims.dao.jdbc.PersistenceException.class,
                    () -> s.gradeService().correctGrade("S1","C1","2026-1",95,"Review"));
            assertEquals(80,s.gradeService().getAll().get(0).getScore(),0);
        }
    }
    @Test public void existingVersionOneDatabaseUpgradesWithoutLosingStudent() throws Exception {
        String url="jdbc:derby:"+temp.getRoot().toPath().resolve("old").toAbsolutePath();
        try (Connection c=DriverManager.getConnection(url+";create=true"); Statement statement=c.createStatement();
                var in=getClass().getResourceAsStream("/db/schema-v1.sql")) {
            for (String sql:new String(in.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                if (!sql.isBlank()) statement.executeUpdate(sql);
            statement.executeUpdate("INSERT INTO students VALUES('old','Legacy record','','','','','','')");
        }
        try (Services s=new Services(DaoFactory.derby(temp.getRoot().toPath().resolve("old")))) {
            assertEquals("Legacy record",s.studentService().findById("old").orElseThrow().getName());
            assertTrue(s.gradeService().changes(null).isEmpty());
            try (Connection c=DriverManager.getConnection(url); Statement st=c.createStatement(); ResultSet r=st.executeQuery("SELECT version FROM sims_schema")) {
                assertTrue(r.next()); assertEquals(4,r.getInt(1));
            }
        }
    }
    @Test public void existingVersionThreeAwardTypeIsTranslatedDuringUpgrade() throws Exception {
        var directory=temp.getRoot().toPath().resolve("old-awards");
        String url="jdbc:derby:"+directory.toAbsolutePath();
        try (Connection connection=DriverManager.getConnection(url+";create=true");
             Statement statement=connection.createStatement()) {
            for (String schema:new String[]{"schema-v1.sql","schema-v2.sql","schema-v3.sql"}) {
                try (var input=getClass().getResourceAsStream("/db/"+schema)) {
                    for (String sql:new String(input.readAllBytes(),StandardCharsets.UTF_8).split(";"))
                        if (!sql.isBlank()) statement.executeUpdate(sql.strip());
                }
            }
            String oldType="\u5904\u5206";
            String oldScholarship="\u5956\u5b66\u91d1";
            statement.executeUpdate("ALTER TABLE reward_punishments DROP CONSTRAINT reward_type_check");
            statement.executeUpdate("ALTER TABLE reward_punishments ADD CONSTRAINT reward_type_check CHECK (record_type IN ('"+oldType+"','"+oldScholarship+"'))");
            statement.executeUpdate("INSERT INTO students (student_id,student_name,gender,major,class_name,college,phone,enroll_year) VALUES ('S1','Legacy student','','','','','','')");
            try (PreparedStatement insert=connection.prepareStatement(
                    "INSERT INTO reward_punishments VALUES (?,?,?,?,?,?,?,?,?)")) {
                for (int i=1;i<=9;i++) insert.setString(i,"");
                insert.setString(1,"R1");
                insert.setString(2,"S1");
                insert.setString(3,oldType);
                insert.setString(4,"Warning");
                insert.executeUpdate();
                insert.setString(1,"R2");
                insert.setString(3,oldScholarship);
                insert.setString(4,"Legacy scholarship");
                insert.setString(6,"100\u5143");
                insert.executeUpdate();
            }
        }
        try (Services services=new Services(DaoFactory.derby(directory))) {
            assertEquals("Disciplinary action",services.rewardPunishmentService().findById("R1").orElseThrow().getType());
            var scholarship=services.rewardPunishmentService().findById("R2").orElseThrow();
            assertEquals("Scholarship",scholarship.getType());
            assertEquals("100 CNY",scholarship.getAmount());
            try (Connection connection=DriverManager.getConnection(url);
                 Statement statement=connection.createStatement();
                 ResultSet version=statement.executeQuery("SELECT version FROM sims_schema")) {
                assertTrue(version.next());
                assertEquals(4,version.getInt(1));
            }
        }
    }
}
