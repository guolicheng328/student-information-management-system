package com.sims.ui.gui.panel;

import com.sims.model.Course;
import com.sims.model.CourseCategory;
import com.sims.service.Services;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;
import com.sims.ui.gui.chart.ChartKit;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


public class CoursePanel extends JPanel {

    private static final String[] COLS = {"Course ID", "Course name", "Instructor", "credits", "Course category", "Teaching college", "Schedule", "Offered semester"};
    private static final String ALL = "All";

    private final UiKit.Loader loader=new UiKit.Loader(), comboLoader=new UiKit.Loader();
    private final Services services;
    private final JComboBox<String> collegeCombo = new JComboBox<>();
    private final JComboBox<String> semesterCombo = new JComboBox<>();
    private final JComboBox<String> categoryCombo = new JComboBox<>(new String[]{ALL,"Required","Elective"});
    private final JLabel scheduleLabel = new JLabel();
    private final DefaultTableModel model = UiKit.tableModel(COLS, new int[]{3});
    private final javax.swing.JTable table = UiKit.table(model);

    public CoursePanel(Services services) {
        this.services = services;
        collegeCombo.setName("courseCollegeFilter");
        semesterCombo.setName("courseSemesterFilter");
        categoryCombo.setName("courseCategoryFilter");
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildToolbar(), BorderLayout.NORTH);
        add(UiKit.scroll(table), BorderLayout.CENTER);
        UiKit.enableSort(table);
        UiKit.renderNumbers(table, 3);
        reloadCombos();
        refresh();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(UiKit.field("College:",collegeCombo));
        bar.add(UiKit.field("Semester:",semesterCombo));
        bar.add(UiKit.field("Category:",categoryCombo));
        JButton query = UiKit.button("Search");
        query.addActionListener(e -> refresh());
        bar.add(query);
        JButton reset=UiKit.ghostButton("Reset");
        reset.addActionListener(e -> {
            collegeCombo.setSelectedItem(ALL);semesterCombo.setSelectedItem(ALL);categoryCombo.setSelectedItem(ALL);refresh();
        });
        bar.add(reset);
        JButton add = UiKit.button("+ Add course");
        add.addActionListener(e -> showAddDialog());
        bar.add(add);
        JButton edit = UiKit.button("Edit course", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog());
        bar.add(edit);
        JButton del = UiKit.button("Delete course", UiTheme.RED);
        del.addActionListener(e -> deleteSelected(del));
        bar.add(del);
        UiKit.requireSelection(table,edit,del);
        JButton chart = UiKit.ghostButton("Charts");
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("Refresh");
        refresh.addActionListener(e -> {
            reloadCombos();
            refresh();
        });
        bar.add(refresh);

        scheduleLabel.setFont(UiTheme.FONT_BOLD);
        scheduleLabel.setForeground(UiTheme.PRIMARY_DARK);
        bar.add(scheduleLabel);
        return bar;
    }

    private record CourseOptions(List<String> colleges, List<String> semesters) { }
    private void reloadCombos() {
        comboLoader.load(collegeCombo, () -> services.transaction(() ->
                new CourseOptions(services.courseService().allColleges(),
                        services.courseService().allSemesters())), this::applyCombos);
    }

    private void applyCombos(CourseOptions options) {
        String prevCollege = (String) collegeCombo.getSelectedItem();
        collegeCombo.removeAllItems();
        collegeCombo.addItem(ALL);
        for (String c : options.colleges()) {
            collegeCombo.addItem(c);
        }
        if (options.colleges().contains(prevCollege)) {
            collegeCombo.setSelectedItem(prevCollege);
        }

        String prevSem = (String) semesterCombo.getSelectedItem();
        semesterCombo.removeAllItems();
        semesterCombo.addItem(ALL);
        for (String s : options.semesters()) {
            semesterCombo.addItem(s);
        }
        if (options.semesters().contains(prevSem)) {
            semesterCombo.setSelectedItem(prevSem);
        }
        refresh();
    }

    private void refresh() {
        String college=ALL.equals(collegeCombo.getSelectedItem())?"":java.util.Objects.toString(collegeCombo.getSelectedItem(),"");
        String sem=ALL.equals(semesterCombo.getSelectedItem())?"":java.util.Objects.toString(semesterCombo.getSelectedItem(),"");
        CourseCategory category=CourseCategory.fromLabel((String)categoryCombo.getSelectedItem());model.setRowCount(0);
        loader.load(this,() -> services.courseService().queryByCollegeAndSemester(college,sem).stream().filter(c -> category==null || c.getCategory()==category).toList(),courses -> {
            model.setRowCount(0);
            for (Course c:courses) model.addRow(new Object[]{c.getCourseId(),c.getCourseName(),c.getTeacher(),c.getCredit(),c.getCategory().getLabel(),c.getCollege(),c.getSchedule(),c.getSemester()});
            scheduleLabel.setText((sem.isEmpty()?"Search results":sem+" semester schedule")+" · "+courses.size()+" courses");
        });
    }

    private record CourseCharts(Map<String, Integer> colleges, Map<String, Integer> categories,
                                Map<String, Integer> semesters) { }
    private void showCharts(JButton trigger) {
        UiKit.run(this, trigger, "Calculating...", () -> services.transaction(() ->
                new CourseCharts(services.reportService().coursesByCollege(),
                        services.reportService().coursesByCategory(),
                        services.reportService().coursesBySemester())), data ->
                ChartKit.showDialog(this, "Course statistics",
                        ChartKit.bar("Courses by college", data.colleges(), UiTheme.PRIMARY),
                        ChartKit.pie("Course categories", data.categories()),
                        ChartKit.bar("Courses by semester", data.semesters(), UiTheme.ACCENT)));
    }

    private void showAddDialog() {
        JDialog dialog = new JDialog((JFrame) null, "Add course", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(8, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JTextField teacher = new JTextField();
        JTextField credit = new JTextField();
        JComboBox<String> cat = new JComboBox<>(new String[]{"Required", "Elective"});
        JTextField college = new JTextField();
        JTextField schedule = new JTextField();
        JComboBox<String> sem = UiKit.semesterBox(currentSemesterOptions());

        form.add(new JLabel("Course ID *"));
        form.add(id);
        form.add(new JLabel("Course name *"));
        form.add(name);
        form.add(new JLabel("Instructor"));
        form.add(teacher);
        form.add(new JLabel("Credits *"));
        form.add(credit);
        form.add(new JLabel("Course category *"));
        form.add(cat);
        form.add(new JLabel("Teaching college"));
        form.add(college);
        form.add(new JLabel("Schedule"));
        form.add(schedule);
        form.add(new JLabel("Offered semester"));
        form.add(sem);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save");
        ok.addActionListener(e -> {
            try {
                double cr = Double.parseDouble(credit.getText().trim());
                String semester = UiKit.semesterValue(sem);

                String input0=id.getText();
                String input1=name.getText();
                String input2=teacher.getText();
                Object input3=cat.getSelectedItem();
                String input4=college.getText();
                String input5=schedule.getText();
                UiKit.save(dialog,ok,() -> { services.courseService().addCourse(input0, input1, input2, cr,
                        CourseCategory.fromLabel((String) input3),
                        input4, input5, semester); return null; },() -> {
                dialog.dispose();
                reloadCombos();
                refresh();

                });
            } catch (NumberFormatException ex) {
                UiKit.showError(dialog,"Credits must be numeric.");
            } catch (IllegalArgumentException ex) {
                UiKit.showError(dialog,ex.getMessage());
            }
        });
        JButton cancel = UiKit.ghostButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        footer.add(ok);
        footer.add(cancel);

        UiKit.prepareForm(dialog,form);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(getTopLevelAncestor());
        dialog.setVisible(true);
    }


    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a course to edit.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String courseId = (String) model.getValueAt(modelRow, 0);

        JDialog dialog = new JDialog((JFrame) null, "Edit course", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(8, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField id = new JTextField(courseId);
        id.setEditable(false);
        JTextField name = new JTextField((String) model.getValueAt(modelRow, 1));
        JTextField teacher = new JTextField((String) model.getValueAt(modelRow, 2));
        Object creditVal = model.getValueAt(modelRow, 3);
        JTextField credit = new JTextField(creditVal == null ? "" : creditVal.toString());
        JComboBox<String> cat = new JComboBox<>(new String[]{"Required", "Elective"});
        cat.setSelectedItem(model.getValueAt(modelRow, 4));
        JTextField college = new JTextField((String) model.getValueAt(modelRow, 5));
        JTextField schedule = new JTextField((String) model.getValueAt(modelRow, 6));
        JComboBox<String> sem = UiKit.semesterBox(currentSemesterOptions());
        sem.setSelectedItem(model.getValueAt(modelRow, 7));

        form.add(new JLabel("Course ID (read-only)"));
        form.add(id);
        form.add(new JLabel("Course name *"));
        form.add(name);
        form.add(new JLabel("Instructor"));
        form.add(teacher);
        form.add(new JLabel("Credits *"));
        form.add(credit);
        form.add(new JLabel("Course category *"));
        form.add(cat);
        form.add(new JLabel("Teaching college"));
        form.add(college);
        form.add(new JLabel("Schedule"));
        form.add(schedule);
        form.add(new JLabel("Offered semester"));
        form.add(sem);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save changes");
        ok.addActionListener(e -> {
            try {
                double cr = Double.parseDouble(credit.getText().trim());
                String semester = UiKit.semesterValue(sem);

                String input0=name.getText();
                String input1=teacher.getText();
                Object input2=cat.getSelectedItem();
                String input3=college.getText();
                String input4=schedule.getText();
                UiKit.save(dialog,ok,() -> { services.courseService().updateCourse(courseId, input0, input1, cr,
                        CourseCategory.fromLabel((String) input2),
                        input3, input4, semester); return null; },() -> {
                dialog.dispose();
                reloadCombos();
                refresh();
                JOptionPane.showMessageDialog(this, "Updated course [" + name.getText().trim() + "]", "Changes saved",
                        JOptionPane.INFORMATION_MESSAGE);

                });
            } catch (NumberFormatException ex) {
                UiKit.showError(dialog,"Credits must be numeric.");
            } catch (IllegalArgumentException ex) {
                UiKit.showError(dialog,ex.getMessage());
            }
        });
        JButton cancel = UiKit.ghostButton("Cancel");
        cancel.addActionListener(e -> dialog.dispose());
        footer.add(ok);
        footer.add(cancel);

        UiKit.prepareForm(dialog,form);
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(getTopLevelAncestor());
        dialog.setVisible(true);
    }

    private void deleteSelected(javax.swing.AbstractButton trigger) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a course to delete.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String courseId = (String) model.getValueAt(modelRow, 0);
        UiKit.run(this,trigger,"Checking...",() -> services.courseService().deletionImpact(courseId), impact -> {
            if (JOptionPane.showConfirmDialog(this, "Delete this course? This also deletes "+impact.grades()+" grades, "+impact.enrollments()+" enrollments; audit history is retained.", "Delete course",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION) {
                UiKit.run(this,trigger,"Deleting...",() -> { services.courseService().deleteCourse(courseId);return null; },ignored -> { reloadCombos();refresh(); });
            }
        });
    }
    private List<String> currentSemesterOptions() {
        List<String> terms = new java.util.ArrayList<>();
        for (int i=0; i<semesterCombo.getItemCount(); i++) {
            String term=semesterCombo.getItemAt(i);
            if (!ALL.equals(term)) terms.add(term);
        }
        return terms;
    }
    public void refreshView() { reloadCombos(); refresh(); }
}
