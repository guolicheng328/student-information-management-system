import com.sims.dao.DaoFactory;
import com.sims.service.*;
import com.sims.ui.gui.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.List;
import java.util.ArrayList;

/** Real Swing views/dialogs backed by isolated Derby databases. No production data is modified. */
public class Project2GuiSmoke {
    static Path output=Path.of(System.getProperty("sims.smoke.output","verification/ui"));
    static MainFrame frame;
    static void edt(Runnable task) throws Exception { SwingUtilities.invokeAndWait(task); }
    static void check(boolean value,String message) { if (!value) throw new AssertionError(message); }
    static List<Component> components(Container parent) {
        List<Component> result=new ArrayList<>();
        for (Component c:parent.getComponents()) { result.add(c);if(c instanceof Container child) result.addAll(components(child)); }return result;
    }
    static void idle() throws Exception {
        long end=System.currentTimeMillis()+30000;
        while (System.currentTimeMillis()<end) {
            boolean[] busy={false};edt(() -> {for (Component c:components(frame)) if (c.isShowing() && c instanceof JComponent j && (Boolean.TRUE.equals(j.getClientProperty("sims.loading")) || Boolean.TRUE.equals(j.getClientProperty("sims.busy")))) busy[0]=true;});
            if(!busy[0]) { Thread.sleep(120);return; }Thread.sleep(30);
        }throw new AssertionError("Swing worker timed out");
    }
    static JPanel panel(String simpleName) {
        for (Component c:components(frame)) if(c.getClass().getSimpleName().equals(simpleName))return (JPanel)c;
        throw new AssertionError("Missing panel "+simpleName);
    }
    static void page(int index) throws Exception { edt(() -> frame.selectPage(index));Thread.sleep(1700); }
    static void image(Component c,String name) throws Exception {
        edt(() -> { try {
            BufferedImage img=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);
            Graphics2D g=img.createGraphics();c.printAll(g);g.dispose();ImageIO.write(img,"png",output.resolve(name+".png").toFile());
        } catch(Exception ex){throw new RuntimeException(ex);} });
    }
    static JDialog open(String panelName,String method,String title) throws Exception {
        edt(() -> SwingUtilities.invokeLater(() -> {try {
            JPanel p=panel(panelName);
            Method m;
            Object[] arguments;
            try { m=p.getClass().getDeclaredMethod(method);arguments=new Object[0]; }
            catch(NoSuchMethodException ex) {
                m=p.getClass().getDeclaredMethod(method,JButton.class);
                JButton trigger=null;
                for(Component c:components(p))if(c instanceof JButton b && b.getText()!=null && b.getText().endsWith(title)){trigger=b;break;}
                if(trigger==null)throw new AssertionError("Missing trigger for "+title);
                arguments=new Object[]{trigger};
            }
            m.setAccessible(true);m.invoke(p,arguments);
        }catch(Exception ex){throw new RuntimeException(ex);} }));
        return dialog(title);
    }
    static JDialog dialog(String title) throws Exception {
        long end=System.currentTimeMillis()+10000;
        while(System.currentTimeMillis()<end) {
            JDialog[] result={null};edt(() -> {for(Window w:Window.getWindows())if(w instanceof JDialog d && d.isVisible() && title.equals(d.getTitle()))result[0]=d;});
            if(result[0]!=null)return result[0];Thread.sleep(25);
        }
        List<String> visible=new ArrayList<>();
        edt(() -> {for(Window w:Window.getWindows())if(w instanceof JDialog d && d.isVisible())visible.add(d.getTitle());});
        throw new AssertionError("Missing dialog "+title+"; visible dialogs: "+visible);
    }
    static void field(JDialog d,String name,String value) throws Exception {
        boolean[] found={false};edt(() -> {for(Component c:components(d))if(name.equals(c.getName())) {
            if(c instanceof JTextField t)t.setText(value);else if(c instanceof JComboBox<?> b)((JComboBox)b).setSelectedItem(value);found[0]=true;
        }});check(found[0],"Missing field "+name);
    }
    static void button(Container owner,String text) throws Exception {
        boolean[] found={false};edt(() -> {for(Component c:components(owner))if(c instanceof JButton b && text.equals(b.getText())) {SwingUtilities.invokeLater(b::doClick);found[0]=true;break;}});
        check(found[0],"Missing button "+text);
    }
    static void closed(JDialog d) throws Exception {
        long end=System.currentTimeMillis()+10000;
        while(System.currentTimeMillis()<end) {
            boolean[] showing={false};edt(() -> showing[0]=d.isDisplayable());
            edt(() -> { for(Window window:Window.getWindows()) if(window instanceof JDialog popup && popup.isVisible() && ("Changes saved".equals(popup.getTitle()) || "Confirm correction".equals(popup.getTitle()))) {
                for(Component c:components(popup))if(c instanceof JOptionPane pane)pane.setValue(JOptionPane.OK_OPTION);
            }});
            if(!showing[0]){idle();return;}Thread.sleep(40);
        }throw new AssertionError("Dialog did not save/close: "+d.getTitle());
    }
    static void chooseFirst(String panelName) throws Exception {
        edt(() -> {for(Component c:components(panel(panelName)))if(c instanceof JTable t && t.getRowCount()>0){t.setRowSelectionInterval(0,0);return;}});
    }
    public static void main(String[] args) throws Exception {
        Files.createDirectories(output);UiTheme.install();
        Path db=Files.createTempDirectory(Path.of("target"),"gui-sample-").resolve("db");
        try(Services s=new Services(DaoFactory.derby(db))) {
            CsvImportService.importInto(DaoFactoryFor(s,db),Path.of("sample-csv"));
            edt(() -> {frame=new MainFrame(s);frame.setLocation(-15000,-15000);frame.setVisible(true);});
            String[] names={"students","grades","courses","enrollments","rewards","classes","dashboard","reports"};
            for(int i=0;i<8;i++){page(i);image(frame.getContentPane(),names[i]);System.out.println("PASS page "+names[i]);}
            edt(() -> frame.setSize(1180,780));for(int i:new int[]{0,4,5,6,7}){page(i);image(frame.getContentPane(),names[i]+"-compact");}
            edt(() -> frame.dispose());
        }
        Path flow=Files.createTempDirectory(Path.of("target"),"gui-flow-").resolve("db");
        try(Services s=new Services(DaoFactory.derby(flow))) {
            edt(() -> {frame=new MainFrame(s);frame.setLocation(-15000,-15000);frame.setVisible(true);});idle();
            JDialog student=open("StudentPanel","showAddDialog","Add student");
            field(student,"Student ID","GUI1");field(student,"Name","GUI test");field(student,"Ethnicity","Hui");field(student,"Date of birth","2005-02-03");
            field(student,"Major","Software Engineering");field(student,"Class","Test class 1");field(student,"College","College of Information Engineering");field(student,"Contact","123");field(student,"Admission year","2024");
            image(student.getContentPane(),"student-create");button(student,"Save");closed(student);
            check(s.studentService().findById("GUI1").isPresent(),"UI student did not persist");
            page(2);JDialog course=open("CoursePanel","showAddDialog","Add course");
            field(course,"Course ID","UI-C1");field(course,"Course name","GUI course");field(course,"Credits","4");field(course,"Offered semester","2026-2027-1");
            field(course,"Offered semester","Invalid semester");button(course,"Save");Thread.sleep(450);
            boolean[] validation={false};edt(() -> validation[0]=course.getRootPane().getClientProperty("sims.error")!=null);check(validation[0],"Invalid semester did not produce inline feedback");
            field(course,"Offered semester","2026-2027-1");button(course,"Save");closed(course);check(s.courseService().findById("UI-C1").isPresent(),"UI course did not persist");
            page(3);JDialog enrollment=open("EnrollmentPanel","showEnrollDialog","Register enrollment");button(enrollment,"Register");closed(enrollment);
            check(s.enrollmentService().getAll().size()==1,"UI enrollment did not persist");
            page(1);JDialog grade=open("GradePanel","showSaveDialog","Enter grade");field(grade,"Score (0-100)","88");button(grade,"Save");closed(grade);
            check(s.gradeService().getAll().get(0).getScore()==88,"UI grade did not persist");
            chooseFirst("GradePanel");JDialog correction=open("GradePanel","showEditDialog","Correct grade");
            field(correction,"New score (0-100)","94");field(correction,"Correction reason","GUI review");image(correction.getContentPane(),"grade-correction");button(correction,"Save changes");closed(correction);
            check(s.gradeService().changes("GUI1").size()==1,"UI correction audit missing");
            page(0);chooseFirst("StudentPanel");JDialog edit=open("StudentPanel","showEditDialog","Edit student");field(edit,"Ethnicity","Miao");button(edit,"Save changes");closed(edit);
            check(s.studentService().findById("GUI1").orElseThrow().getEthnicity().equals("Miao"),"UI student edit failed");
            page(5);button(panel("ClassOverviewPanel"),"Add class");
            JDialog clazz=dialog("Add class");field(clazz,"Class name","Test class 1");field(clazz,"Homeroom teacher","Test teacher");field(clazz,"Counselor","Test counselor");field(clazz,"Phone","123");button(clazz,"Save");closed(clazz);
            check(s.classInfoService().getAll().size()==1,"UI class did not persist");
            page(4);JDialog reward=open("RewardPunishmentPanel","showAddDialog","Add award / discipline record");
            field(reward,"Title / award","GUI award");button(reward,"Save");closed(reward);check(s.rewardPunishmentService().getAll().size()==1,"UI reward did not persist");
            edt(() -> frame.dispose());
        }
        try(Services s=new Services(DaoFactory.derby(flow))) {
            check(s.studentService().findById("GUI1").orElseThrow().getEthnicity().equals("Miao"),"Extended field lost after restart");
            check(s.gradeService().getAll().size()==1 && s.rewardPunishmentService().getAll().size()==1 && s.classInfoService().getAll().size()==1,"New modules lost after restart");
        }
        System.out.println("PASS empty-store GUI six-module creation, validation recovery, edits, correction audit and Derby restart");System.exit(0);
    }
    // Import with the same factory that the services use; accessing the existing composition root avoids a second database owner.
    static DaoFactory DaoFactoryFor(Services s,Path ignored) throws Exception {Field f=Services.class.getDeclaredField("factory");f.setAccessible(true);return (DaoFactory)f.get(s);}
}

