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
    static void waitFor(BooleanSupplier condition,String message) throws Exception {
        long end=System.currentTimeMillis()+10000;
        while(System.currentTimeMillis()<end){boolean[] ok={false};edt(()->ok[0]=condition.getAsBoolean());if(ok[0])return;Thread.sleep(30);}throw new AssertionError(message);
    }
    static String value(JDialog dialog,String name) {
        return ((JTextField)components(dialog).stream().filter(c->name.equals(c.getName())).findFirst().orElseThrow()).getText();
    }
    static void tab(int index) throws Exception { edt(()->((JTabbedPane)components(panel("ReportPanel")).stream().filter(JTabbedPane.class::isInstance).findFirst().orElseThrow()).setSelectedIndex(index)); }
    static void fixture(Services s) {
        s.studentService().addStudent("A1","学生甲","女","汉族","群众","2005-02-03","软件工程","A班","学院A","123","2024","在读");
        s.studentService().addStudent("B1","学生乙","男","汉族","群众","2005-02-04","数学","B班","学院B","456","2024","在读");
        s.studentService().addStudent("Z1","学生丙","女","汉族","群众","2005-02-05","物理","Z班","学院A","789","2024","在读");
        s.courseService().addCourse("R1","必修课一","原教师",3,CourseCategory.COMPULSORY,"学院A","周一","2026-1");
        s.courseService().addCourse("E1","选修课一","教师",2,CourseCategory.ELECTIVE,"学院B","周二","2026-2");
        s.enrollmentService().enroll("A1","R1","2026-1");s.enrollmentService().enroll("A1","E1","2026-2");
        s.gradeService().saveGrade("A1","R1","2026-1",80);s.gradeService().saveGrade("A1","E1","2026-2",75);
        s.rewardPunishmentService().add("A1","奖学金","原奖项A","校级","1000元","2024-2025","2025-01-01","");
        s.rewardPunishmentService().add("B1","竞赛获奖","原奖项B","省级","","2024-2025","2025-01-02","");
        s.classInfoService().add("A班","老师甲","辅导员甲","123");s.classInfoService().add("B班","老师乙","辅导员乙","456");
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

            select("StudentPanel","scopeCollege","学院A");select("StudentPanel","scopeMajor","软件工程");idle();
            check(visibleIds("StudentPanel","table",0).equals(Set.of("A1")),"Student group filter failed");
            button(panel("StudentPanel"),"重置");idle();check(visibleIds("StudentPanel","table",0).size()==3,"Reset left stale group selection");
            edt(()->((JComboBox<?>)member(panel("StudentPanel"),"sortCombo")).setSelectedItem("姓名"));button(panel("StudentPanel"),"升序");idle();
            selectId("StudentPanel","table","B1",0);JDialog edit=open("StudentPanel","showEditDialog","编辑 / 修改学生信息");
            check(value(edit,"姓名").equals("学生乙"),"Student prefill mismatched selected row");field(edit,"姓名","不应保存");button(edit,"取消");closed(edit);
            check(s.studentService().findById("B1").orElseThrow().getName().equals("学生乙"),"Cancel saved changes");
            selectId("StudentPanel","table","B1",0);edit=open("StudentPanel","showEditDialog","编辑 / 修改学生信息");
            JDialog checked=edit;field(edit,"出生日期","2005-02-30");button(edit,"保存修改");
            waitFor(()->components(checked).stream().anyMatch(c->c instanceof JComponent j && "出生日期".equals(j.getName()) && "error".equals(j.getClientProperty("JComponent.outline"))),"Date error was not attached to field");
            image(edit.getContentPane(),"date-validation");field(edit,"出生日期","2004-02-29");field(edit,"入学年份","202X");button(edit,"保存修改");
            waitFor(()->components(checked).stream().anyMatch(c->c instanceof JComponent j && "入学年份".equals(j.getName()) && "error".equals(j.getClientProperty("JComponent.outline"))),"Year error not attached");
            field(edit,"入学年份","2024");field(edit,"姓名","学生乙更正");button(edit,"保存修改");closed(edit);
            check(s.studentService().findById("B1").orElseThrow().getBirthDate().equals("2004-02-29"),"Date correction not saved");
            System.out.println("PASS student group/reset, sorting, cancel, field validation and correction");

            page(2);select("CoursePanel","courseCategoryFilter","选修课");button(panel("CoursePanel"),"查询");idle();check(visibleIds("CoursePanel","table",0).equals(Set.of("E1")),"Elective UI query failed");
            button(panel("CoursePanel"),"重置");idle();selectId("CoursePanel","table","R1",0);
            JDialog course=open("CoursePanel","showEditDialog","编辑 / 修改课程");field(course,"授课老师","新教师");button(course,"保存修改");closed(course);
            check(s.courseService().findById("R1").orElseThrow().getTeacher().equals("新教师"),"Course edit failed");
            System.out.println("PASS course category/reset and referenced-course metadata editing");

            page(4);edt(()->{var sorter=(TableRowSorter<?>)table("RewardPunishmentPanel","table").getRowSorter();sorter.toggleSortOrder(0);sorter.toggleSortOrder(0);});
            selectId("RewardPunishmentPanel","table","RP002",0);JDialog reward=open("RewardPunishmentPanel","showEditDialog","修改奖惩记录");
            check(value(reward,"名称/奖项").equals("原奖项B"),"Sorted reward prefill selected wrong record");field(reward,"名称/奖项","改后奖项B");button(reward,"保存修改");closed(reward);
            check(s.rewardPunishmentService().findById("RP002").orElseThrow().getTitle().equals("改后奖项B"),"Reward edit failed");
            selectId("RewardPunishmentPanel","table","RP002",0);button(panel("RewardPunishmentPanel"),"删除奖惩记录");confirm("删除",false);check(s.rewardPunishmentService().getAll().size()==2,"Cancel deleted reward");
            button(panel("RewardPunishmentPanel"),"删除奖惩记录");confirm("删除",true);check(s.rewardPunishmentService().findById("RP002").isEmpty(),"Reward delete failed");
            System.out.println("PASS sorted reward edit, delete cancellation and confirmed deletion");

            page(5);edt(()->((JComboBox<?>)member(panel("ClassOverviewPanel"),"classCombo")).setSelectedItem("A班"));button(panel("ClassOverviewPanel"),"查看");idle();
            button(panel("ClassOverviewPanel"),"编辑班级");JDialog clazz=dialog("编辑班级");field(clazz,"辅导员","新辅导员");button(clazz,"保存");closed(clazz);
            check(s.classInfoService().findByClassName("A班").orElseThrow().getCounselor().equals("新辅导员"),"Class edit failed");
            button(panel("ClassOverviewPanel"),"删除班级资料");confirm("删除班级资料",false);check(s.classInfoService().findByClassName("A班").isPresent(),"Cancel deleted class metadata");
            button(panel("ClassOverviewPanel"),"删除班级资料");confirm("删除班级资料",true);check(s.classInfoService().findByClassName("A班").isEmpty() && s.studentService().getAll().size()==3,"Metadata deletion affected students");
            System.out.println("PASS class edit, cancel and metadata-only deletion");

            page(3);selectId("EnrollmentPanel","enrollTable","E1",1);button(panel("EnrollmentPanel"),"切换已修/未修");idle();
            check(s.enrollmentService().getByStudent("A1").stream().filter(e->e.getCourseId().equals("E1")).findFirst().orElseThrow().isCompleted(),"Completion toggle failed");
            selectId("EnrollmentPanel","enrollTable","E1",1);button(panel("EnrollmentPanel"),"取消选课");confirm("取消选课",false);check(s.enrollmentService().getByStudent("A1").size()==2,"Cancel removed enrollment");
            button(panel("EnrollmentPanel"),"取消选课");confirm("取消选课",true);check(s.enrollmentService().getByStudent("A1").size()==1,"Enrollment cancellation failed");
            System.out.println("PASS enrollment completion, cancellation confirmation and deletion");

            page(7);tab(2);button(panel("ReportPanel"),"导出全部数据（学生 / 课程 / 成绩 / 选课 / 奖惩 / 班级）");notice("导出成功");
            try(var files=Files.list(exports)){check(files.filter(f->f.toString().endsWith(".csv")).count()==6,"Export omitted business tables");}
            tab(0);button(panel("ReportPanel"),"导出统计报表 CSV");notice("导出成功");check(Files.exists(exports.resolve("统计报表_按专业.csv")),"Statistics export missing");
            tab(1);button(panel("ReportPanel"),"预览成绩单");idle();button(panel("ReportPanel"),"导出成绩单 CSV");notice("导出成功");
            image(frame.getContentPane(),"transcript-export");System.out.println("PASS background all-table, statistics and transcript export");

            page(1);selectId("GradePanel","table","R1",1);button(panel("GradePanel"),"删除成绩");confirm("删除成绩",false);check(s.gradeService().getByStudent("A1").size()==2,"Cancel deleted grade");
            button(panel("GradePanel"),"删除成绩");confirm("删除成绩",true);check(s.gradeService().findGrade("A1","R1","2026-1").isEmpty(),"Grade deletion failed");
            page(2);selectId("CoursePanel","table","E1",0);button(panel("CoursePanel"),"删除课程");confirm("删除课程",false);check(s.courseService().findById("E1").isPresent(),"Cancel deleted course");
            button(panel("CoursePanel"),"删除课程");confirm("删除课程",true);check(s.courseService().findById("E1").isEmpty(),"Course deletion failed");
            page(0);selectId("StudentPanel","table","A1",0);button(panel("StudentPanel"),"删除学生信息");confirm("删除学生信息",false);check(s.studentService().findById("A1").isPresent(),"Cancel deleted student");
            button(panel("StudentPanel"),"删除学生信息");confirm("删除学生信息",true);notice("删除成功");
            check(s.studentService().findById("A1").isEmpty() && s.rewardPunishmentService().getAll().isEmpty() && s.studentService().getDeleteLog().size()==1,"Student cascade/audit failed");
            System.out.println("PASS grade/course/student cancellation, confirmed deletion and cascade audit");
            edt(()->frame.dispose());
        }
        try(Services s=new Services(DaoFactory.derby(db))) {
            check(s.studentService().findById("A1").isEmpty() && s.studentService().findById("B1").orElseThrow().getName().equals("学生乙更正"),"Restart did not preserve edits/deletion");
            check(s.studentService().getDeleteLog().size()==1,"Deletion audit lost after reopen");
        }
        System.clearProperty("sims.exports.dir");System.out.println("UI_REGRESSION_SUCCESS");
    }
}
