package com.sims.ui.gui.panel;

import com.sims.model.Course;
import com.sims.model.Grade;
import com.sims.model.Student;
import com.sims.service.SemesterRules;
import com.sims.service.Services;
import com.sims.ui.gui.ScopeFilterBar;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;
import com.sims.ui.gui.chart.BarChartPanel;
import com.sims.ui.gui.chart.LineChartPanel;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.ItemEvent;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 成绩管理页：成绩明细、绩点/学分折算、柱状图、学期对比、涨幅与变化折线。
 */
public class GradePanel extends JPanel {

    private static final String[] COLS = {"学期", "课程编号", "课程名称", "学分", "成绩", "绩点", "学分绩点", "是否通过"};
    private static final DecimalFormat FMT = new DecimalFormat("#.##");
    private static final String ALL = "全部学期";

    private final UiKit.Loader loader=new UiKit.Loader(), comboLoader=new UiKit.Loader();
    private boolean updatingCombos;
    private final Services services;
    private final ScopeFilterBar scopeBar;
    private final JComboBox<String> studentCombo = new JComboBox<>();
    private final JComboBox<String> semesterCombo = new JComboBox<>();
    private final JLabel statGpa = new JLabel();
    private final JLabel statAvg = new JLabel();
    private final JLabel statCredit = new JLabel();
    private final DefaultTableModel model = UiKit.tableModel(COLS, new int[]{3, 4, 5, 6});
    private final JTable table = UiKit.table(model);

    public GradePanel(Services services) {
        this.services = services;
        this.scopeBar = new ScopeFilterBar(services);
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildTop(), BorderLayout.NORTH);
        add(UiKit.scroll(table), BorderLayout.CENTER);
        UiKit.enableSort(table);
        UiKit.renderNumbers(table, 3, 4, 5, 6);
        add(buildBottom(), BorderLayout.SOUTH);
        reloadCombos();
        studentCombo.addItemListener(this::onSelectionChanged);
        semesterCombo.addItemListener(this::onSelectionChanged);
        scopeBar.setOnChange(() -> {
            reloadCombos();
            refresh();
        });
        refresh();
    }

    private JPanel buildTop() {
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
        bar.add(UiKit.field("学期：",semesterCombo));

        JButton save = UiKit.button("录入成绩");
        save.addActionListener(e -> showSaveDialog(save));
        bar.add(save);

        JButton edit = UiKit.button("修改成绩", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog());
        bar.add(edit);
        JButton history=UiKit.ghostButton("更正记录");history.addActionListener(e -> showCorrectionHistory(history));bar.add(history);

        JButton del = UiKit.button("删除成绩", UiTheme.RED);
        del.addActionListener(e -> deleteSelected(del));
        bar.add(del);
        UiKit.requireSelection(table,edit,del);

        JButton refresh = UiKit.ghostButton("刷新");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);

        statGpa.setForeground(UiTheme.PRIMARY_DARK);
        statAvg.setForeground(UiTheme.GREEN);
        statCredit.setForeground(UiTheme.ACCENT);
        statGpa.setFont(UiTheme.FONT_BOLD);
        statAvg.setFont(UiTheme.FONT_BOLD);
        statCredit.setFont(UiTheme.FONT_BOLD);
        bar.add(UiKit.field("  GPA：",statGpa));
        bar.add(UiKit.field("  平均分：",statAvg));
        bar.add(UiKit.field("  已获学分：",statCredit));
        wrap.add(bar);
        return wrap;
    }

    private JPanel buildBottom() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(new JLabel("成绩分析："));
        JButton barChart = UiKit.button("成绩柱状图");
        barChart.addActionListener(e -> showScoreBarChart(barChart));
        bar.add(barChart);
        JButton compare = UiKit.button("学期对比");
        compare.addActionListener(e -> showSemesterCompare(compare));
        bar.add(compare);
        JButton line = UiKit.button("变化折线");
        line.addActionListener(e -> showTrendLine(line));
        bar.add(line);
        JButton overall = UiKit.button("成绩总体涨幅");
        overall.addActionListener(e -> showOverallImprovement(overall));
        bar.add(overall);
        return bar;
    }

    // ============ 数据 ============

    private record GradeOptions(List<Student> students, List<String> semesters) { }
    private void reloadCombos() {
        String college=scopeBar.selectedCollege(),major=scopeBar.selectedMajor(),clazz=scopeBar.selectedClass();
        comboLoader.load(studentCombo, () -> services.transaction(() ->
                new GradeOptions(services.studentService().filterByGroup(college,major,clazz),
                        services.gradeService().allSemesters())), this::applyCombos);
    }

    private void applyCombos(GradeOptions options) {
        String prevStudent = selectedStudentId();
        String prevSem = selectedSemester();
        updatingCombos = true;
        try {
        studentCombo.removeAllItems();
        for (Student s : options.students()) {
            studentCombo.addItem(s.getId() + "  " + s.getName());
        }
        if (!prevStudent.isEmpty()) {
            for (int i = 0; i < studentCombo.getItemCount(); i++) {
                if (studentCombo.getItemAt(i).split("\\s+")[0].equals(prevStudent)) {
                    studentCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
        semesterCombo.removeAllItems();
        semesterCombo.addItem(ALL);
        for (String sem : options.semesters()) {
            semesterCombo.addItem(sem);
        }
        if (options.semesters().contains(prevSem)) {
            semesterCombo.setSelectedItem(prevSem);
        }
        } finally { updatingCombos = false; }
        refresh();
    }

    private void onSelectionChanged(ItemEvent e) {
        if (!updatingCombos && e.getStateChange() == ItemEvent.SELECTED) {
            refresh();
        }
    }

    private String selectedStudentId() {
        Object sel = studentCombo.getSelectedItem();
        return sel == null ? "" : sel.toString().split("\\s+")[0];
    }

    private String selectedSemester() {
        Object sel = semesterCombo.getSelectedItem();
        return sel == null || ALL.equals(sel.toString()) ? null : sel.toString();
    }

    private record GradeView(java.util.List<Object[]> rows,double gpa,double average,double credits) { }
    private void refresh() {
        String sid=selectedStudentId(),semester=selectedSemester();model.setRowCount(0);
        loader.load(this,() -> services.transaction(() -> {
            java.util.List<Object[]> rows=new java.util.ArrayList<>();
            for (Grade g:services.gradeService().getByStudent(sid)) {
                if (semester!=null && !semester.equals(g.getSemester())) continue;
                Course c=services.courseService().findById(g.getCourseId()).orElse(null);
                double credit=c==null?0:c.getCredit(),point=services.gradeService().toGradePoint(g.getScore());
                rows.add(new Object[]{g.getSemester(),g.getCourseId(),c==null?g.getCourseId():c.getCourseName(),credit,g.getScore(),point,credit*point,g.isPass()?"通过":"不及格"});
            }
            return new GradeView(rows,services.gradeService().gpa(sid),services.gradeService().averageScore(sid),services.gradeService().earnedCredits(sid));
        }),view -> {
            model.setRowCount(0);view.rows().forEach(model::addRow);
            statGpa.setText(FMT.format(view.gpa()));statAvg.setText(FMT.format(view.average()));statCredit.setText(FMT.format(view.credits()));
        });
    }

    // ============ 录入 / 删除 ============

    private record GradeFormOptions(List<Course> courses, List<String> gradeSemesters) { }
    private void showSaveDialog(JButton trigger) {
        String selectedStudent = selectedStudentId(), selectedTerm = selectedSemester();
        UiKit.run(this, trigger, "正在读取…", () -> services.transaction(() ->
                new GradeFormOptions(services.courseService().getAll(),
                        services.gradeService().allSemesters())),
                options -> openSaveDialog(options, selectedStudent, selectedTerm));
    }
    private void openSaveDialog(GradeFormOptions options, String selectedStudent, String selectedTerm) {
        JDialog dialog = new JDialog((JFrame) null, "录入成绩", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField sid = new JTextField(selectedStudent);
        sid.setEditable(false);
        JComboBox<String> courseCombo = new JComboBox<>();
        for (Course c : options.courses()) {
            courseCombo.addItem(c.getCourseId() + "  " + c.getCourseName() + "（" + c.getCredit() + "学分）");
        }
        List<String> sems = options.courses().stream().map(Course::getSemester)
                .filter(term -> term != null && !term.isEmpty()).distinct()
                .sorted(SemesterRules.CHRONOLOGICAL).toList();
        if (sems.isEmpty()) {
            sems = options.gradeSemesters();
        }
        JComboBox<String> semCombo = UiKit.semesterBox(sems);
        if (selectedTerm != null) {
            semCombo.setSelectedItem(selectedTerm);
        }
        JTextField score = new JTextField();

        UiKit.linkCoursesToSemester(courseCombo,semCombo,options.courses());
        form.add(new JLabel("学号"));
        form.add(sid);
        form.add(new JLabel("课程"));
        form.add(courseCombo);
        form.add(new JLabel("学期"));
        form.add(semCombo);
        form.add(new JLabel("成绩（0-100）*"));
        form.add(score);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存");
        ok.addActionListener(e -> {
            Object cSel = courseCombo.getSelectedItem();
            if (cSel == null) {
                JOptionPane.showMessageDialog(dialog, "请选择课程", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String courseId = cSel.toString().split("\\s+")[0];
            try {
                double s = Double.parseDouble(score.getText().trim());

                String input0=sid.getText();
                String input1=UiKit.semesterValue(semCombo);
                UiKit.save(dialog,ok,() -> {
                    if (services.gradeService().findGrade(input0,courseId,input1).isPresent()) throw new IllegalArgumentException("此成绩已存在，请使用修改成绩并填写更正原因");
                    services.gradeService().saveGrade(input0, courseId,
                        input1, s); return null; },() -> {
                dialog.dispose();
                reloadCombos();
                refresh();

                });
            } catch (NumberFormatException ex) {
                UiKit.showError(dialog,"成绩必须是数字");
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

    private void deleteSelected(javax.swing.AbstractButton trigger) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的成绩记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String sid = selectedStudentId();
        String courseId = (String) model.getValueAt(modelRow, 1);
        String semester = (String) model.getValueAt(modelRow, 0);
        if (JOptionPane.showConfirmDialog(this, "确定删除该成绩记录？", "删除成绩",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            UiKit.run(this,trigger,"正在删除…",() -> { services.gradeService().deleteGrade(sid,courseId,semester);return null; },ignored -> refresh());
        }
    }

    /** 修改成绩：只改“已存在”的记录；与旧成绩不同时二次确认（覆盖保护） */
    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要修改的成绩记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String sid = selectedStudentId();
        String courseId = (String) model.getValueAt(modelRow, 1);
        String semester = (String) model.getValueAt(modelRow, 0);
        String courseName = (String) model.getValueAt(modelRow, 2);
        double oldScore = ((Number) model.getValueAt(modelRow, 4)).doubleValue();

        JDialog dialog = new JDialog((JFrame) null, "修改成绩", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField sidField = new JTextField(sid);
        sidField.setEditable(false);
        JTextField courseField = new JTextField(courseId + "  " + courseName);
        courseField.setEditable(false);
        JTextField semField = new JTextField(semester);
        semField.setEditable(false);
        JTextField score = new JTextField(FMT.format(oldScore));
        JTextField reason = new JTextField();

        form.add(new JLabel("学号"));
        form.add(sidField);
        form.add(new JLabel("课程"));
        form.add(courseField);
        form.add(new JLabel("学期"));
        form.add(semField);
        form.add(new JLabel("原成绩"));
        form.add(new JLabel(FMT.format(oldScore) + " 分"));
        form.add(new JLabel("新成绩（0-100）*"));
        form.add(score);
        form.add(new JLabel("更正原因 *")); form.add(reason);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存修改");
        ok.addActionListener(e -> {
            try {
                double newScore = Double.parseDouble(score.getText().trim());
                if (Math.abs(newScore - oldScore) > 1e-9
                        && JOptionPane.showConfirmDialog(dialog,
                        "确定把成绩从 " + FMT.format(oldScore) + " 分 修改为 " + FMT.format(newScore) + " 分？",
                        "覆盖确认", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION) {
                    return;
                }

                
                String correctionReason=reason.getText();
                UiKit.save(dialog,ok,() -> { services.gradeService().correctGrade(sid, courseId, semester, newScore,correctionReason); return null; },() -> {
                dialog.dispose();
                reloadCombos();
                refresh();
                JOptionPane.showMessageDialog(this, "已修改成绩记录", "修改成功", JOptionPane.INFORMATION_MESSAGE);

                });
            } catch (NumberFormatException ex) {
                UiKit.showError(dialog,"成绩必须是数字");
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

    // ============ 图表 ============

    /** 成绩柱状图：所选学生本学期各科成绩 */
    private record ScoreChartData(String title, List<String> labels, List<Double> scores) { }
    private record ComparisonData(Map<String, Double> personal, Map<String, Double> overall) { }
    private record TrendData(Map<String, Double> averages, String studentName) { }

    private void showScoreBarChart(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先选择学生", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String semester = selectedSemester();
        UiKit.run(this, trigger, "正在统计…", () -> services.transaction(() -> {
            List<Grade> grades = semester == null ? services.gradeService().getByStudent(sid)
                    : services.gradeService().getByStudentAndSemester(sid, semester);
            List<String> labels = new ArrayList<>();
            List<Double> scores = new ArrayList<>();
            for (Grade grade : grades) {
                Course course = services.courseService().findById(grade.getCourseId()).orElse(null);
                labels.add(course == null ? grade.getCourseId() : course.getCourseName());
                scores.add(grade.getScore());
            }
            Student student = services.studentService().findById(sid).orElse(null);
            String title = "成绩柱状图：" + (student == null ? sid : student.getName()) + " "
                    + (semester == null ? "全部学期" : semester);
            return new ScoreChartData(title, labels, scores);
        }), data -> {
            if (data.labels().isEmpty()) {
                JOptionPane.showMessageDialog(this, "该生当前没有成绩数据", "提示", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            BarChartPanel chart = new BarChartPanel(data.title(), data.labels());
            chart.addSeries("成绩", data.scores());
            showChartDialog(chart);
        });
    }

    /** 学期对比：个人各学期均分 vs 总体各学期均分 */
    private void showSemesterCompare(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先选择学生", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        UiKit.run(this, trigger, "正在统计…", () -> services.transaction(() ->
                new ComparisonData(services.gradeService().averageBySemester(sid),
                        services.gradeService().averageBySemester(null))), data ->
                renderSemesterCompare(data.personal(), data.overall()));
    }

    private void renderSemesterCompare(Map<String, Double> mine, Map<String, Double> all) {
        Map<SemesterRules.Term, String> labels = new TreeMap<>();
        mine.keySet().forEach(label -> labels.merge(SemesterRules.parse(label), label, SemesterRules::preferredLabel));
        all.keySet().forEach(label -> labels.merge(SemesterRules.parse(label), label, SemesterRules::preferredLabel));
        if (labels.isEmpty()) {
            JOptionPane.showMessageDialog(this, "暂无成绩数据", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<String> sems = new ArrayList<>(labels.values());
        Map<SemesterRules.Term, Double> personalValues = new LinkedHashMap<>();
        mine.forEach((label, value) -> personalValues.put(SemesterRules.parse(label), value));
        Map<SemesterRules.Term, Double> overallValues = new LinkedHashMap<>();
        all.forEach((label, value) -> overallValues.put(SemesterRules.parse(label), value));
        BarChartPanel chart = new BarChartPanel("学期对比：个人平均分 vs 全体平均分", sems);
        List<Double> mv = labels.keySet().stream().map(term -> personalValues.getOrDefault(term, 0.0)).collect(Collectors.toList());
        List<Double> av = labels.keySet().stream().map(term -> overallValues.getOrDefault(term, 0.0)).collect(Collectors.toList());
        chart.addSeries("个人", mv, UiTheme.PRIMARY);
        chart.addSeries("全体", av, UiTheme.ACCENT);
        showChartDialog(chart);
    }

    /** 变化折线：个人各学期均分走势 + 涨幅标注 */
    private void showTrendLine(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先选择学生", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        UiKit.run(this, trigger, "正在统计…", () -> services.transaction(() -> {
            Map<String, Double> averages = services.gradeService().averageBySemester(sid);
            Student student = services.studentService().findById(sid).orElse(null);
            return new TrendData(averages, student == null ? sid : student.getName());
        }), data -> renderTrendLine(data));
    }

    private void renderTrendLine(TrendData data) {
        Map<String, Double> mine = data.averages();
        if (mine.size() < 2) {
            JOptionPane.showMessageDialog(this, "需要至少两个学期的成绩才能绘制变化折线", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        LineChartPanel chart = new LineChartPanel(
                "成绩变化折线：" + data.studentName(),
                new ArrayList<>(mine.keySet()), new ArrayList<>(mine.values()));
        double imp = improvement(mine);
        chart.setNote("成绩总体涨幅：" + (imp >= 0 ? "+" : "") + FMT.format(imp) + " 分");
        showChartDialog(chart);
    }

    /** 成绩总体涨幅：全体学生各学期均分走势 */
    private void showOverallImprovement(JButton trigger) {
        UiKit.run(this, trigger, "正在统计…", () -> services.gradeService().averageBySemester(null),
                this::renderOverallImprovement);
    }

    private void renderOverallImprovement(Map<String, Double> all) {
        if (all.size() < 2) {
            JOptionPane.showMessageDialog(this, "需要至少两个学期的成绩才能计算总体涨幅", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        double imp = improvement(all);
        LineChartPanel chart = new LineChartPanel("成绩总体涨幅（全体学生平均分走势）",
                new ArrayList<>(all.keySet()), new ArrayList<>(all.values()));
        chart.setNote("总体涨幅：" + (imp >= 0 ? "+" : "") + FMT.format(imp) + " 分");
        showChartDialog(chart);
    }

    private static double improvement(Map<String, Double> averages) {
        List<Double> values = new ArrayList<>(averages.values());
        return values.isEmpty() ? 0.0 : values.get(values.size() - 1) - values.get(0);
    }

    private void showChartDialog(javax.swing.JComponent chart) {
        JDialog dialog = new JDialog((JFrame) null, "成绩分析", true);
        dialog.setContentPane(new JScrollPane(chart));
        dialog.setSize(840, 500);
        dialog.setLocationRelativeTo(getTopLevelAncestor());
        dialog.setVisible(true);
    }
    public void refreshView() { reloadCombos(); refresh(); }
    private void showCorrectionHistory(JButton trigger) {
        String sid=selectedStudentId();
        if (sid.isEmpty()) { javax.swing.JOptionPane.showMessageDialog(this,"请先选择学生");return; }
        UiKit.run(this, trigger, "正在读取…", () -> services.gradeService().changes(sid), rows -> showCorrectionHistoryDialog(rows));
    }
    private void showCorrectionHistoryDialog(List<com.sims.model.GradeChange> rows) {
        DefaultTableModel history=UiKit.tableModel(new String[]{"学号","课程编号","学期","原成绩","新成绩","原因","时间"});
        for (var c:rows) history.addRow(new Object[]{c.studentId(),c.courseId(),c.semester(),c.oldScore(),c.newScore(),c.reason(),c.changedAt()});
        JDialog dialog=new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),"成绩更正记录",java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.add(UiKit.scroll(UiKit.table(history)));dialog.setSize(980,420);dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }
}
