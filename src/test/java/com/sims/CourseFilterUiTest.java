package com.sims;

import com.sims.dao.DaoFactory;
import com.sims.model.CourseCategory;
import com.sims.service.Services;
import com.sims.ui.gui.panel.CoursePanel;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import static org.junit.Assert.*;

/** Checks the actual Swing controls and displayed Derby rows, not just the service query. */
public class CourseFilterUiTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Services services;
    private CoursePanel panel;
    @Before public void open() throws Exception {
        services=new Services(DaoFactory.derby(temp.getRoot().toPath().resolve("db")));
        services.courseService().addCourse("R1","Required one","",3,CourseCategory.COMPULSORY,"College A","","2026-1");
        services.courseService().addCourse("E1","Elective one","",2,CourseCategory.ELECTIVE,"College A","","2026-1");
        services.courseService().addCourse("R2","Required two","",4,CourseCategory.COMPULSORY,"College B","","2026-2");
        SwingUtilities.invokeAndWait(() -> panel=new CoursePanel(services));waitLoaded();
    }
    @After public void close() throws Exception { waitLoaded();services.close(); }
    private java.util.List<Component> children(Container root) {
        java.util.List<Component> result=new ArrayList<>();
        for(Component c:root.getComponents()){result.add(c);if(c instanceof Container child)result.addAll(children(child));}return result;
    }
    private JComboBox<?> combo(String name) { return (JComboBox<?>)children(panel).stream().filter(c->name.equals(c.getName())).findFirst().orElseThrow(); }
    private void choose(String name,String value) throws Exception { SwingUtilities.invokeAndWait(()->combo(name).setSelectedItem(value)); }
    private void click(String text) throws Exception {
        SwingUtilities.invokeAndWait(()->((JButton)children(panel).stream().filter(c->c instanceof JButton b && text.equals(b.getText())).findFirst().orElseThrow()).doClick());
        waitLoaded();
    }
    private void waitLoaded() throws Exception {
        if(panel==null)return;
        long end=System.currentTimeMillis()+10000;
        while(System.currentTimeMillis()<end){boolean[] loading={false};SwingUtilities.invokeAndWait(()->loading[0]=Boolean.TRUE.equals(panel.getClientProperty("sims.loading")));if(!loading[0])return;Thread.sleep(10);}
        fail("Course filter worker did not finish");
    }
    private Set<String> ids() throws Exception {
        Set<String> result=new HashSet<>();SwingUtilities.invokeAndWait(()->{JTable table=(JTable)children(panel).stream().filter(JTable.class::isInstance).findFirst().orElseThrow();for(int i=0;i<table.getRowCount();i++)result.add(table.getValueAt(i,0).toString());});return result;
    }
    @Test public void categoryControlActuallyFiltersRequiredAndElectiveRows() throws Exception {
        assertEquals(3,combo("courseCategoryFilter").getItemCount());
        choose("courseCategoryFilter","Elective");click("Search");assertEquals(Set.of("E1"),ids());
        choose("courseCategoryFilter","Required");click("Search");assertEquals(Set.of("R1","R2"),ids());
        choose("courseCategoryFilter","All");click("Search");assertEquals(Set.of("R1","R2","E1"),ids());
    }
    @Test public void collegeSemesterAndCategoryCombineAndResetRestoresAllRows() throws Exception {
        choose("courseCategoryFilter","Required");choose("courseCollegeFilter","College B");choose("courseSemesterFilter","2026-2");click("Search");assertEquals(Set.of("R2"),ids());
        click("Reset");assertEquals(Set.of("R1","R2","E1"),ids());
    }
    @Test public void latestQueryWinsWhenUserChangesFiltersQuickly() throws Exception {
        SwingUtilities.invokeAndWait(()->{
            combo("courseCategoryFilter").setSelectedItem("Required");
            JButton query=(JButton)children(panel).stream().filter(c->c instanceof JButton b && "Search".equals(b.getText())).findFirst().orElseThrow();query.doClick();
            combo("courseCategoryFilter").setSelectedItem("Elective");query.doClick();
        });waitLoaded();assertEquals(Set.of("E1"),ids());
    }
}
