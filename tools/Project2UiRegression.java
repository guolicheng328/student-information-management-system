import com.sims.dao.DaoFactory;
import com.sims.model.*;
import com.sims.service.*;
import com.sims.ui.gui.*;
import javax.swing.*;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.nio.file.*;
import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Extended real-window checks for filters, cancellation, edits, deletes, validation and exports. */
public class Project2UiRegression extends Project2GuiSmoke {
    static Object member(Object object,String name) {
        try {var field=object.getClass().getDeclaredField(name);field.setAccessible(true);return field.get(object);}
        catch(Exception ex){throw new RuntimeException(ex);}
    }
    static JTable table(String panelName,String field) { return (JTable)member(panel(panelName),field); }
    static JComboBox<?> named(Container parent,String name) {
        return (JComboBox<?>)components(parent).stream().filter(c->name.equals(c.getName())).findFirst().orElseThrow();
    }
    static void select(String panelName,String name,String value) throws Exception { edt(()->named(panel(panelName),name).setSelectedItem(value)); }
    static void selectId(String panelName,String field,String id,int column) throws Exception {
        edt(()->{JTable table=table(panelName,field);boolean found=false;for(int r=0;r<table.getRowCount();r++)if(id.equals(table.getValueAt(r,column))){table.setRowSelectionInterval(r,r);found=true;break;}check(found,"Missing row "+id);});
    }
    static Set<String> visibleIds(String panelName,String field,int column) throws Exception {
        Set<String> ids=new HashSet<>();edt(()->{JTable table=table(panelName,field);for(int r=0;r<table.getRowCount();r++)ids.add(table.getValueAt(r,column).toString());});return ids;
    }
    static void confirm(String title,boolean yes) throws Exception {
        JDialog popup=dialog(title);edt(()->{for(Component c:components(popup))if(c instanceof JOptionPane pane)pane.setValue(yes?JOptionPane.OK_OPTION:JOptionPane.CANCEL_OPTION);});idle();
    }
    static void notice(String title) throws Exception { confirm(title,true); }
    static void exportButton(Container owner,String text) throws Exception {
        button(owner,text);
        JDialog format=dialog("Choose CSV export format");
        edt(()->{for(Component c:components(format))if(c instanceof JOptionPane pane)pane.setValue("Excel-safe (recommended)");});
    }
    static void waitFor(BooleanSupplier condition,String message) throws Exception {
        long end=System.currentTimeMillis()+10000;
        while(System.currentTimeMillis()<end){boolean[] ok={false};edt(()->ok[0]=condition.getAsBoolean());if(ok[0])return;Thread.sleep(30);}throw new AssertionError(message);
    }
    static String value(JDialog dialog,String name) {
        return ((JTextField)components(dialog).stream().filter(c->name.equals(c.getName())).findFirst().orElseThrow()).getText();
    }
    static void tab(int index) throws Exception { edt(()->((JTabbedPane)components(panel("ReportPanel")).stream().filter(JTabbedPane.class::isInstance).findFirst().orElseThrow()).setSelectedIndex(index)); }
    static void fixture(Services s) {
        s.studentService().addStudent("A1","Student A","Female","Han","Unaffiliated","2005-02-03","Software Engineering","Class A","College A","123","2024","Enrolled");
        s.studentService().addStudent("B1","Student B","Male","Han","Unaffiliated","2005-02-04","Mathematics","Class B","College B","456","2024","Enrolled");
        s.studentService().addStudent("Z1","Student C","Female","Han","Unaffiliated","2005-02-05","Physics","Class Z","College A","789","2024","Enrolled");
        s.courseService().addCourse("R1","Required one","Original teacher",3,CourseCategory.COMPULSORY,"College A","Monday","2026-1");
        s.courseService().addCourse("E1","Elective one","Teacher",2,CourseCategory.ELECTIVE,"College B","Tuesday","2026-2");
        s.enrollmentService().enroll("A1","R1","2026-1");s.enrollmentService().enroll("A1","E1","2026-2");
        s.gradeService().saveGrade("A1","R1","2026-1",80);s.gradeService().saveGrade("A1","E1","2026-2",75);
        s.rewardPunishmentService().add("A1","Scholarship","Original award A","University level","1000 CNY","2024-2025","2025-01-01","");
        s.rewardPunishmentService().add("B1","Competition award","Original award B","Provincial level","","2024-2025","2025-01-02","");
        s.classInfoService().add("Class A","Teacher A","Counselor A","123");s.classInfoService().add("Class B","Teacher B","Counselor B","456");
    }
    public static void main(String[] args) throws Exception {
        try { runChecks();System.exit(0); }
        catch(Throwable ex){ex.printStackTrace();System.exit(1);}
    }
    static void runChecks() throws Exception {
        output=Path.of("verification/ui-regression");Files.createDirectories(output);UiTheme.install();
        Path run=Files.createTempDirectory(Path.of("target"),"ui-regression-"),db=run.resolve("db"),exports=run.resolve("exports");
        System.setProperty("sims.exports.dir",exports.toString());
        try(Services s=new Services(DaoFactory.derby(db))) {
            fixture(s);edt(()->{frame=new MainFrame(s);frame.setLocation(-15000,-15000);frame.setVisible(true);});idle();

            select("StudentPanel","scopeCollege","College A");select("StudentPanel","scopeMajor","Software Engineering");idle();
            check(visibleIds("StudentPanel","table",0).equals(Set.of("A1")),"Student group filter failed");
            button(panel("StudentPanel"),"Reset");idle();check(visibleIds("StudentPanel","table",0).size()==3,"Reset left stale group selection");
            edt(()->((JComboBox<?>)member(panel("StudentPanel"),"sortCombo")).setSelectedItem("Name"));button(panel("StudentPanel"),"Ascending");idle();
            selectId("StudentPanel","table","B1",0);JDialog edit=open("StudentPanel","showEditDialog","Edit student");
            check(value(edit,"Name").equals("Student B"),"Student prefill mismatched selected row");field(edit,"Name","Must not save");button(edit,"Cancel");closed(edit);
            check(s.studentService().findById("B1").orElseThrow().getName().equals("Student B"),"Cancel saved changes");
            selectId("StudentPanel","table","B1",0);edit=open("StudentPanel","showEditDialog","Edit student");
            JDialog checked=edit;field(edit,"Date of birth","2005-02-30");button(edit,"Save changes");
            waitFor(()->components(checked).stream().anyMatch(c->c instanceof JComponent j && "Date of birth".equals(j.getName()) && "error".equals(j.getClientProperty("JComponent.outline"))),"Date error was not attached to field");
            image(edit.getContentPane(),"date-validation");field(edit,"Date of birth","2004-02-29");field(edit,"Admission year","202X");button(edit,"Save changes");
            waitFor(()->components(checked).stream().anyMatch(c->c instanceof JComponent j && "Admission year".equals(j.getName()) && "error".equals(j.getClientProperty("JComponent.outline"))),"Year error not attached");
            field(edit,"Admission year","2024");field(edit,"Name","Student B corrected");button(edit,"Save changes");closed(edit);
            check(s.studentService().findById("B1").orElseThrow().getBirthDate().equals("2004-02-29"),"Date correction not saved");
            System.out.println("PASS student group/reset, sorting, cancel, field validation and correction");

            page(2);select("CoursePanel","courseCategoryFilter","Elective");button(panel("CoursePanel"),"Search");idle();check(visibleIds("CoursePanel","table",0).equals(Set.of("E1")),"Elective UI query failed");
            button(panel("CoursePanel"),"Reset");idle();selectId("CoursePanel","table","R1",0);
            JDialog course=open("CoursePanel","showEditDialog","Edit course");field(course,"Instructor","New teacher");button(course,"Save changes");closed(course);
            check(s.courseService().findById("R1").orElseThrow().getTeacher().equals("New teacher"),"Course edit failed");
            System.out.println("PASS course category/reset and referenced-course metadata editing");

            page(4);edt(()->{var sorter=(TableRowSorter<?>)table("RewardPunishmentPanel","table").getRowSorter();sorter.toggleSortOrder(0);sorter.toggleSortOrder(0);});
            selectId("RewardPunishmentPanel","table","RP002",0);JDialog reward=open("RewardPunishmentPanel","showEditDialog","Edit award / discipline record");
            check(value(reward,"Title / award").equals("Original award B"),"Sorted reward prefill selected wrong record");field(reward,"Title / award","Updated award B");button(reward,"Save changes");closed(reward);
            check(s.rewardPunishmentService().findById("RP002").orElseThrow().getTitle().equals("Updated award B"),"Reward edit failed");
            selectId("RewardPunishmentPanel","table","RP002",0);button(panel("RewardPunishmentPanel"),"Delete award / discipline record");confirm("Delete",false);check(s.rewardPunishmentService().getAll().size()==2,"Cancel deleted reward");
            button(panel("RewardPunishmentPanel"),"Delete award / discipline record");confirm("Delete",true);check(s.rewardPunishmentService().findById("RP002").isEmpty(),"Reward delete failed");
            System.out.println("PASS sorted reward edit, delete cancellation and confirmed deletion");

            page(5);edt(()->((JComboBox<?>)member(panel("ClassOverviewPanel"),"classCombo")).setSelectedItem("Class A"));button(panel("ClassOverviewPanel"),"View");idle();
            button(panel("ClassOverviewPanel"),"Edit class");JDialog clazz=dialog("Edit class");field(clazz,"Counselor","New counselor");button(clazz,"Save");closed(clazz);
            check(s.classInfoService().findByClassName("Class A").orElseThrow().getCounselor().equals("New counselor"),"Class edit failed");
            button(panel("ClassOverviewPanel"),"Delete class details");confirm("Delete class details",false);check(s.classInfoService().findByClassName("Class A").isPresent(),"Cancel deleted class metadata");
            button(panel("ClassOverviewPanel"),"Delete class details");confirm("Delete class details",true);check(s.classInfoService().findByClassName("Class A").isEmpty() && s.studentService().getAll().size()==3,"Metadata deletion affected students");
            System.out.println("PASS class edit, cancel and metadata-only deletion");

            page(3);selectId("EnrollmentPanel","enrollTable","E1",1);button(panel("EnrollmentPanel"),"Toggle completed status");idle();
            check(s.enrollmentService().getByStudent("A1").stream().filter(e->e.getCourseId().equals("E1")).findFirst().orElseThrow().isCompleted(),"Completion toggle failed");
            selectId("EnrollmentPanel","enrollTable","E1",1);button(panel("EnrollmentPanel"),"Cancel enrollment");confirm("Cancel enrollment",false);check(s.enrollmentService().getByStudent("A1").size()==2,"Cancel removed enrollment");
            button(panel("EnrollmentPanel"),"Cancel enrollment");confirm("Cancel enrollment",true);check(s.enrollmentService().getByStudent("A1").size()==1,"Enrollment cancellation failed");
            System.out.println("PASS enrollment completion, cancellation confirmation and deletion");

            page(7);tab(2);exportButton(panel("ReportPanel"),"Export all data (students / courses / grades / enrollments / awards / classes)");notice("Export complete");
            try(var files=Files.list(exports)){check(files.filter(f->f.toString().endsWith(".csv")).count()==6,"Export omitted business tables");}
            tab(0);exportButton(panel("ReportPanel"),"Export statistics CSV");notice("Export complete");check(Files.exists(exports.resolve("statistics_by_major.csv")),"Statistics export missing");
            tab(1);button(panel("ReportPanel"),"Preview transcript");idle();exportButton(panel("ReportPanel"),"Export transcript CSV");notice("Export complete");
            image(frame.getContentPane(),"transcript-export");System.out.println("PASS background all-table, statistics and transcript export");

            page(1);selectId("GradePanel","table","R1",1);button(panel("GradePanel"),"Delete grade");confirm("Delete grade",false);check(s.gradeService().getByStudent("A1").size()==2,"Cancel deleted grade");
            button(panel("GradePanel"),"Delete grade");confirm("Delete grade",true);check(s.gradeService().findGrade("A1","R1","2026-1").isEmpty(),"Grade deletion failed");
            page(2);selectId("CoursePanel","table","E1",0);button(panel("CoursePanel"),"Delete course");confirm("Delete course",false);check(s.courseService().findById("E1").isPresent(),"Cancel deleted course");
            button(panel("CoursePanel"),"Delete course");confirm("Delete course",true);check(s.courseService().findById("E1").isEmpty(),"Course deletion failed");
            page(0);selectId("StudentPanel","table","A1",0);button(panel("StudentPanel"),"Delete student");confirm("Delete student",false);check(s.studentService().findById("A1").isPresent(),"Cancel deleted student");
            button(panel("StudentPanel"),"Delete student");confirm("Delete student",true);notice("Deletion complete");
            check(s.studentService().findById("A1").isEmpty() && s.rewardPunishmentService().getAll().isEmpty() && s.studentService().getDeleteLog().size()==1,"Student cascade/audit failed");
            System.out.println("PASS grade/course/student cancellation, confirmed deletion and cascade audit");
            edt(()->frame.dispose());
        }
        try(Services s=new Services(DaoFactory.derby(db))) {
            check(s.studentService().findById("A1").isEmpty() && s.studentService().findById("B1").orElseThrow().getName().equals("Student B corrected"),"Restart did not preserve edits/deletion");
            check(s.studentService().getDeleteLog().size()==1,"Deletion audit lost after reopen");
        }
        System.clearProperty("sims.exports.dir");System.out.println("UI_REGRESSION_SUCCESS");
    }
}
