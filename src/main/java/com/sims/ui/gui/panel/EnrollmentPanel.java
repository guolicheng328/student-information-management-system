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

/**
 * 学生课程页：总体概览（已修/未修学分、必修/选修分列）、学分总体安排表、
 * 选课登记与已修/未修维护。
 */
public class EnrollmentPanel extends JPanel {

    private static final String[] ENROLL_COLS = {"学期", "课程编号", "课程名称", "类别", "学分", "状态"};
    private static final String[] ARRANGE_COLS = {"课程类别", "已修学分", "未修学分", "计划学分"};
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
        bar.add(UiKit.field("学生：",studentCombo));
        JButton enroll = UiKit.button("选课登记");
        enroll.addActionListener(e -> showEnrollDialog(enroll));
        bar.add(enroll);
        JButton toggle = UiKit.button("切换已修/未修");
        toggle.addActionListener(e -> toggleCompleted(toggle));
        bar.add(toggle);
        JButton remove = UiKit.button("取消选课", UiTheme.RED);
        remove.addActionListener(e -> removeSelected(remove));
        bar.add(remove);
        UiKit.requireSelection(enrollTable,toggle,remove);
        JButton chart = UiKit.ghostButton("图表统计");
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("刷新");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        wrap.add(bar);
        return wrap;
    }

    private javax.swing.JComponent buildCenter() {
        // 左：总体概览 + 学分总体安排表
        JPanel left = new JPanel(new BorderLayout(0, 10));
        left.setBackground(UiTheme.PANEL_BG);
        left.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JPanel summary = new JPanel(new GridLayout(0, 3, 8, 6));
        summary.setBackground(UiTheme.PANEL_BG);
        summary.setBorder(BorderFactory.createTitledBorder("总体概览（学分）"));
        summary.add(label("已修必修："));
        summary.add(styled(completedComp, UiTheme.PRIMARY_DARK));
        summary.add(new JLabel());
        summary.add(label("已修选修："));
        summary.add(styled(completedElec, UiTheme.PRIMARY_DARK));
        summary.add(new JLabel());
        summary.add(label("未修必修："));
        summary.add(styled(uncompletedComp, UiTheme.ACCENT));
        summary.add(new JLabel());
        summary.add(label("未修选修："));
        summary.add(styled(uncompletedElec, UiTheme.ACCENT));
        summary.add(new JLabel());
        summary.add(label("已修合计："));
        summary.add(styled(totalCompleted, UiTheme.GREEN));
        summary.add(new JLabel());

        JPanel progressBox = new JPanel(new BorderLayout(8, 4));
        progressBox.setBackground(UiTheme.PANEL_BG);
        progressBox.add(new JLabel("学分完成率："), BorderLayout.WEST);
        progressBox.add(progress, BorderLayout.CENTER);
        JLabel pct = new JLabel();
        pct.setName("completionRate");
        progressBox.add(pct, BorderLayout.EAST);

        JPanel arrangeWrap = new JPanel(new BorderLayout());
        arrangeWrap.setBorder(BorderFactory.createTitledBorder("学分总体安排表"));
        arrangeWrap.add(UiKit.scroll(arrangeTable), BorderLayout.CENTER);
        arrangeWrap.add(progressBox, BorderLayout.SOUTH);

        left.add(summary, BorderLayout.NORTH);
        left.add(arrangeWrap, BorderLayout.CENTER);

        // 右：选课明细
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("选课明细（学生课程）"));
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
                rows.add(new Object[]{e.getSemester(),e.getCourseId(),c==null?e.getCourseId():c.getCourseName(),c==null||c.getCategory()==null?"":c.getCategory().getLabel(),c==null?0:c.getCredit(),e.isCompleted()?"已修":"未修"});
            }
            return new EnrollmentView(rows,services.enrollmentService().creditStats(sid));
        }),view -> {
            enrollModel.setRowCount(0);view.rows().forEach(enrollModel::addRow);CreditStats stats=view.stats();
            completedComp.setText(FMT.format(stats.getCompletedCompulsory()));completedElec.setText(FMT.format(stats.getCompletedElective()));
            uncompletedComp.setText(FMT.format(stats.getUncompletedCompulsory()));uncompletedElec.setText(FMT.format(stats.getUncompletedElective()));totalCompleted.setText(FMT.format(stats.completedTotal()));
            arrangeModel.setRowCount(0);
            arrangeModel.addRow(new Object[]{"必修课",FMT.format(stats.getCompletedCompulsory()),FMT.format(stats.getUncompletedCompulsory()),FMT.format(stats.planCompulsory())});
            arrangeModel.addRow(new Object[]{"选修课",FMT.format(stats.getCompletedElective()),FMT.format(stats.getUncompletedElective()),FMT.format(stats.planElective())});
            arrangeModel.addRow(new Object[]{"合计",FMT.format(stats.completedTotal()),FMT.format(stats.uncompletedTotal()),FMT.format(stats.planTotal())});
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
        UiKit.run(this, trigger, "正在统计…", () -> services.reportService().creditSummary(), data ->
                ChartKit.showDialog(this, "学分统计图表",
                        ChartKit.bar("全系学分构成（学分）", data, UiTheme.PRIMARY)));
    }

    private void showEnrollDialog(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先选择学生", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        UiKit.run(this, trigger, "正在读取…", () -> services.courseService().getAll(),
                courses -> openEnrollDialog(sid, courses));
    }
    private void openEnrollDialog(String sid, java.util.List<Course> courses) {
        JDialog dialog = new JDialog((JFrame) null, "选课登记", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField stu = new JTextField(sid);
        stu.setEditable(false);
        JComboBox<String> courseCombo = new JComboBox<>();
        for (Course c : courses) {
            courseCombo.addItem(c.getCourseId() + "  " + c.getCourseName() + "（" + c.getCredit() + "学分）");
        }
        JComboBox<String> semCombo = UiKit.semesterBox(courses.stream().map(Course::getSemester)
                .filter(term -> term != null && !term.isEmpty())
                .distinct().sorted(com.sims.service.SemesterRules.CHRONOLOGICAL).toList());

        UiKit.linkCoursesToSemester(courseCombo,semCombo,courses);
        form.add(new JLabel("学号"));
        form.add(stu);
        form.add(new JLabel("课程"));
        form.add(courseCombo);
        form.add(new JLabel("修读学期"));
        form.add(semCombo);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("登记");
        ok.addActionListener(e -> {
            Object cSel = courseCombo.getSelectedItem();
            if (cSel == null) {
                JOptionPane.showMessageDialog(dialog, "请选择课程", "提示", JOptionPane.WARNING_MESSAGE);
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
        JButton cancel = UiKit.ghostButton("取消");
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
            JOptionPane.showMessageDialog(this, "请先在选课明细中选择一条记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=enrollTable.convertRowIndexToModel(row);
        String semester = (String) enrollModel.getValueAt(row, 0);
        String courseId = (String) enrollModel.getValueAt(row, 1);
        boolean completed = "已修".equals(enrollModel.getValueAt(row, 5));
        String student=selectedStudentId();
        UiKit.run(this,trigger,"正在更新…",() -> { services.enrollmentService().setCompleted(student,courseId,semester,!completed);return null; },ignored -> refresh());
    }

    private void removeSelected(javax.swing.AbstractButton trigger) {
        int row = enrollTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先在选课明细中选择一条记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=enrollTable.convertRowIndexToModel(row);
        String semester = (String) enrollModel.getValueAt(row, 0);
        String courseId = (String) enrollModel.getValueAt(row, 1);
        if (JOptionPane.showConfirmDialog(this, "确定取消该选课记录？", "取消选课",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String student=selectedStudentId();
            UiKit.run(this,trigger,"正在取消…",() -> { services.enrollmentService().deleteEnrollment(student,courseId,semester);return null; },ignored -> refresh());
        }
    }
    public void refreshView() { scopeBar.reloadAll();reloadStudentCombo();refresh(); }
}
