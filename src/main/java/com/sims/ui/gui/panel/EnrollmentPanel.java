package com.sims.ui.gui.panel;

import com.sims.model.Course;
import com.sims.model.CreditStats;
import com.sims.model.Enrollment;
import com.sims.model.Student;
import com.sims.service.Services;
import com.sims.ui.gui.ScopeFilterBar;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;
import com.sims.ui.gui.chart.ChartKit;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.text.DecimalFormat;


public class EnrollmentPanel extends JPanel {

    private static final String[] ENROLL_COLS = {"Semester", "Course ID", "Course name", "Category", "credits", "Status"};
    private static final String[] ARRANGE_COLS = {"Course category", "Completed credits", "Remaining credits", "Planned credits"};
    private static final DecimalFormat FMT = new DecimalFormat("#.##");

    private final UiKit.Loader loader=new UiKit.Loader(), studentComboLoader=new UiKit.Loader();
    private boolean updatingStudents;
    private final Services services;
    private final ScopeFilterBar scopeBar;
    private final JComboBox<String> studentCombo = new JComboBox<>();

    private final JLabel completedComp = new JLabel("0");
    private final JLabel completedElec = new JLabel("0");
    private final JLabel uncompletedComp = new JLabel("0");
    private final JLabel uncompletedElec = new JLabel("0");
    private final JLabel totalCompleted = new JLabel("0");
    private final JProgressBar progress = new JProgressBar(0, 100);

    private final DefaultTableModel enrollModel = UiKit.tableModel(ENROLL_COLS);
    private final JTable enrollTable = UiKit.table(enrollModel);
    private final DefaultTableModel arrangeModel = UiKit.tableModel(ARRANGE_COLS);
    private final JTable arrangeTable = UiKit.table(arrangeModel);

    public EnrollmentPanel(Services services) {
        this.services = services;
        this.scopeBar = new ScopeFilterBar(services);
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildToolbar(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        reloadStudentCombo();
        studentCombo.addItemListener(e -> { if (!updatingStudents && e.getStateChange()==java.awt.event.ItemEvent.SELECTED) refresh(); });
        scopeBar.setOnChange(() -> {
            reloadStudentCombo();
            refresh();
        });
        refresh();
    }

    private JPanel buildToolbar() {
        JPanel wrap = new JPanel();
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setBackground(UiTheme.BACKGROUND);

        JPanel scopeRow = new JPanel(UiKit.flowLeft());
        scopeRow.setBackground(UiTheme.BACKGROUND);
        scopeRow.add(scopeBar);
        wrap.add(scopeRow);

        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(UiKit.field("Student:",studentCombo));
        JButton enroll = UiKit.button("Register enrollment");
        enroll.addActionListener(e -> showEnrollDialog(enroll));
        bar.add(enroll);
        JButton toggle = UiKit.button("Toggle completed status");
        toggle.addActionListener(e -> toggleCompleted(toggle));
        bar.add(toggle);
        JButton remove = UiKit.button("Cancel enrollment", UiTheme.RED);
        remove.addActionListener(e -> removeSelected(remove));
        bar.add(remove);
        UiKit.requireSelection(enrollTable,toggle,remove);
        JButton chart = UiKit.ghostButton("Charts");
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("Refresh");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        wrap.add(bar);
        return wrap;
    }

    private javax.swing.JComponent buildCenter() {

        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setBackground(UiTheme.PANEL_BG);
        left.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JPanel summary = new JPanel(new GridLayout(0, 3, 8, 6));
        summary.setBackground(UiTheme.PANEL_BG);
        summary.setBorder(BorderFactory.createTitledBorder("Credit overview"));
        summary.add(label("Completed required:"));
        summary.add(styled(completedComp, UiTheme.PRIMARY_DARK));
        summary.add(new JLabel());
        summary.add(label("Completed elective:"));
        summary.add(styled(completedElec, UiTheme.PRIMARY_DARK));
        summary.add(new JLabel());
        summary.add(label("Remaining required:"));
        summary.add(styled(uncompletedComp, UiTheme.ACCENT));
        summary.add(new JLabel());
        summary.add(label("Remaining elective:"));
        summary.add(styled(uncompletedElec, UiTheme.ACCENT));
        summary.add(new JLabel());
        summary.add(label("Total completed:"));
        summary.add(styled(totalCompleted, UiTheme.GREEN));
        summary.add(new JLabel());

        JPanel progressBox = new JPanel(new BorderLayout(8, 4));
        progressBox.setBackground(UiTheme.PANEL_BG);
        progressBox.add(new JLabel("Completion rate:"), BorderLayout.WEST);
        progressBox.add(progress, BorderLayout.CENTER);
        JLabel pct = new JLabel();
        pct.setName("completionRate");
        progressBox.add(pct, BorderLayout.EAST);

        JPanel arrangeWrap = new JPanel(new BorderLayout());
        arrangeWrap.setBorder(BorderFactory.createTitledBorder("Credit plan"));
        arrangeWrap.add(UiKit.scroll(arrangeTable), BorderLayout.CENTER);
        arrangeWrap.add(progressBox, BorderLayout.SOUTH);

        left.add(summary, BorderLayout.NORTH);
        left.add(arrangeWrap, BorderLayout.CENTER);


        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("Enrollment details"));
        right.add(UiKit.scroll(enrollTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.42);
        split.setDividerSize(6);
        split.setBorder(null);
        return split;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiTheme.FONT_BASE);
        return l;
    }

    private JLabel styled(JLabel l, java.awt.Color color) {
        l.setFont(UiTheme.FONT_BOLD);
        l.setForeground(color);
        return l;
    }

    private void reloadStudentCombo() {
        String college=scopeBar.selectedCollege(),major=scopeBar.selectedMajor(),clazz=scopeBar.selectedClass();
        studentComboLoader.load(studentCombo, () -> services.studentService().filterByGroup(college,major,clazz), this::applyStudentCombo);
    }

    private void applyStudentCombo(java.util.List<Student> students) {
        String prev = selectedStudentId();
        updatingStudents = true;
        try {
        studentCombo.removeAllItems();
        for (Student s : students) {
            studentCombo.addItem(s.getId() + "  " + s.getName());
        }
        if (!prev.isEmpty()) {
            for (int i = 0; i < studentCombo.getItemCount(); i++) {
                if (studentCombo.getItemAt(i).split("\\s+")[0].equals(prev)) {
                    studentCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        } finally { updatingStudents = false; }
        refresh();
    }

    private String selectedStudentId() {
        Object sel = studentCombo.getSelectedItem();
        return sel == null ? "" : sel.toString().split("\\s+")[0];
    }

    private record EnrollmentView(java.util.List<Object[]> rows,CreditStats stats) { }
    private void refresh() {
        String sid=selectedStudentId();enrollModel.setRowCount(0);arrangeModel.setRowCount(0);
        loader.load(this,() -> services.transaction(() -> {
            java.util.List<Object[]> rows=new java.util.ArrayList<>();
            for (Enrollment e:services.enrollmentService().getByStudent(sid)) {
                Course c=services.courseService().findById(e.getCourseId()).orElse(null);
                rows.add(new Object[]{e.getSemester(),e.getCourseId(),c==null?e.getCourseId():c.getCourseName(),c==null||c.getCategory()==null?"":c.getCategory().getLabel(),c==null?0:c.getCredit(),e.isCompleted()?"Completed":"Not completed"});
            }
            return new EnrollmentView(rows,services.enrollmentService().creditStats(sid));
        }),view -> {
            enrollModel.setRowCount(0);view.rows().forEach(enrollModel::addRow);CreditStats stats=view.stats();
            completedComp.setText(FMT.format(stats.getCompletedCompulsory()));completedElec.setText(FMT.format(stats.getCompletedElective()));
            uncompletedComp.setText(FMT.format(stats.getUncompletedCompulsory()));uncompletedElec.setText(FMT.format(stats.getUncompletedElective()));totalCompleted.setText(FMT.format(stats.completedTotal()));
            arrangeModel.setRowCount(0);
            arrangeModel.addRow(new Object[]{"Required",FMT.format(stats.getCompletedCompulsory()),FMT.format(stats.getUncompletedCompulsory()),FMT.format(stats.planCompulsory())});
            arrangeModel.addRow(new Object[]{"Elective",FMT.format(stats.getCompletedElective()),FMT.format(stats.getUncompletedElective()),FMT.format(stats.planElective())});
            arrangeModel.addRow(new Object[]{"Total",FMT.format(stats.completedTotal()),FMT.format(stats.uncompletedTotal()),FMT.format(stats.planTotal())});
            progress.setValue((int)Math.round(stats.completionRate()*100));JLabel pct=(JLabel)progressBoxPct();if (pct!=null) pct.setText(FMT.format(stats.completionRate()*100)+"%");
        });
    }

    private JLabel progressBoxPct() {
        for (java.awt.Component c : progress.getParent().getComponents()) {
            if ("completionRate".equals(c.getName())) {
                return (JLabel) c;
            }
        }
        return null;
    }

    private void showCharts(JButton trigger) {
        UiKit.run(this, trigger, "Calculating...", () -> services.reportService().creditSummary(), data ->
                ChartKit.showDialog(this, "Credit statistics",
                        ChartKit.bar("Credits by category", data, UiTheme.PRIMARY)));
    }

    private void showEnrollDialog(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select a student first.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        UiKit.run(this, trigger, "Loading...", () -> services.courseService().getAll(),
                courses -> openEnrollDialog(sid, courses));
    }
    private void openEnrollDialog(String sid, java.util.List<Course> courses) {
        JDialog dialog = new JDialog((JFrame) null, "Register enrollment", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField stu = new JTextField(sid);
        stu.setEditable(false);
        JComboBox<String> courseCombo = new JComboBox<>();
        for (Course c : courses) {
            courseCombo.addItem(c.getCourseId() + "  " + c.getCourseName() + "(" + c.getCredit() + " credits)");
        }
        JComboBox<String> semCombo = UiKit.semesterBox(courses.stream().map(Course::getSemester)
                .filter(term -> term != null && !term.isEmpty())
                .distinct().sorted(com.sims.service.SemesterRules.CHRONOLOGICAL).toList());

        UiKit.linkCoursesToSemester(courseCombo,semCombo,courses);
        form.add(new JLabel("Student ID"));
        form.add(stu);
        form.add(new JLabel("Course"));
        form.add(courseCombo);
        form.add(new JLabel("Semester"));
        form.add(semCombo);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Register");
        ok.addActionListener(e -> {
            Object cSel = courseCombo.getSelectedItem();
            if (cSel == null) {
                JOptionPane.showMessageDialog(dialog, "Select a course.", "Notice", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {

                String input0=UiKit.semesterValue(semCombo);
                UiKit.save(dialog,ok,() -> { services.enrollmentService().enroll(sid, cSel.toString().split("\\s+")[0],
                        input0); return null; },() -> {
                dialog.dispose();
                refresh();

                });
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

    private void toggleCompleted(javax.swing.AbstractButton trigger) {
        int row = enrollTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an enrollment record first.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=enrollTable.convertRowIndexToModel(row);
        String semester = (String) enrollModel.getValueAt(row, 0);
        String courseId = (String) enrollModel.getValueAt(row, 1);
        boolean completed = "Completed".equals(enrollModel.getValueAt(row, 5));
        String student=selectedStudentId();
        UiKit.run(this,trigger,"Updating...",() -> { services.enrollmentService().setCompleted(student,courseId,semester,!completed);return null; },ignored -> refresh());
    }

    private void removeSelected(javax.swing.AbstractButton trigger) {
        int row = enrollTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an enrollment record first.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=enrollTable.convertRowIndexToModel(row);
        String semester = (String) enrollModel.getValueAt(row, 0);
        String courseId = (String) enrollModel.getValueAt(row, 1);
        if (JOptionPane.showConfirmDialog(this, "Cancel this enrollment?", "Cancel enrollment",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String student=selectedStudentId();
            UiKit.run(this,trigger,"Cancelling...",() -> { services.enrollmentService().deleteEnrollment(student,courseId,semester);return null; },ignored -> refresh());
        }
    }
    public void refreshView() { scopeBar.reloadAll();reloadStudentCombo();refresh(); }
}
