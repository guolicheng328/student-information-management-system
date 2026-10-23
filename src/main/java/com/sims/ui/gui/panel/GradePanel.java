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


public class GradePanel extends JPanel {

    private static final String[] COLS = {"Semester", "Course ID", "Course name", "credits", "Grade", "Grade point", "Credit points", "Passed"};
    private static final DecimalFormat FMT = new DecimalFormat("#.##");
    private static final String ALL = "All semesters";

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
        bar.add(UiKit.field("Student:",studentCombo));
        bar.add(UiKit.field("Semester:",semesterCombo));

        JButton save = UiKit.button("Enter grade");
        save.addActionListener(e -> showSaveDialog(save));
        bar.add(save);

        JButton edit = UiKit.button("Correct grade", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog());
        bar.add(edit);
        JButton history=UiKit.ghostButton("Correction history");history.addActionListener(e -> showCorrectionHistory(history));bar.add(history);

        JButton del = UiKit.button("Delete grade", UiTheme.RED);
        del.addActionListener(e -> deleteSelected(del));
        bar.add(del);
        UiKit.requireSelection(table,edit,del);

        JButton refresh = UiKit.ghostButton("Refresh");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);

        statGpa.setForeground(UiTheme.PRIMARY_DARK);
        statAvg.setForeground(UiTheme.GREEN);
        statCredit.setForeground(UiTheme.ACCENT);
        statGpa.setFont(UiTheme.FONT_BOLD);
        statAvg.setFont(UiTheme.FONT_BOLD);
        statCredit.setFont(UiTheme.FONT_BOLD);
        bar.add(UiKit.field("  GPA:",statGpa));
        bar.add(UiKit.field("  Average score: ",statAvg));
        bar.add(UiKit.field("  Earned credits: ",statCredit));
        wrap.add(bar);
        return wrap;
    }

    private JPanel buildBottom() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(new JLabel("Grade analysis:"));
        JButton barChart = UiKit.button("Grade bar chart");
        barChart.addActionListener(e -> showScoreBarChart(barChart));
        bar.add(barChart);
        JButton compare = UiKit.button("Semester comparison");
        compare.addActionListener(e -> showSemesterCompare(compare));
        bar.add(compare);
        JButton line = UiKit.button("Trend line");
        line.addActionListener(e -> showTrendLine(line));
        bar.add(line);
        JButton overall = UiKit.button("Overall grade change");
        overall.addActionListener(e -> showOverallImprovement(overall));
        bar.add(overall);
        return bar;
    }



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
                rows.add(new Object[]{g.getSemester(),g.getCourseId(),c==null?g.getCourseId():c.getCourseName(),credit,g.getScore(),point,credit*point,g.isPass()?"Passed":"Failed"});
            }
            return new GradeView(rows,services.gradeService().gpa(sid),services.gradeService().averageScore(sid),services.gradeService().earnedCredits(sid));
        }),view -> {
            model.setRowCount(0);view.rows().forEach(model::addRow);
            statGpa.setText(FMT.format(view.gpa()));statAvg.setText(FMT.format(view.average()));statCredit.setText(FMT.format(view.credits()));
        });
    }



    private record GradeFormOptions(List<Course> courses, List<String> gradeSemesters) { }
    private void showSaveDialog(JButton trigger) {
        String selectedStudent = selectedStudentId(), selectedTerm = selectedSemester();
        UiKit.run(this, trigger, "Loading...", () -> services.transaction(() ->
                new GradeFormOptions(services.courseService().getAll(),
                        services.gradeService().allSemesters())),
                options -> openSaveDialog(options, selectedStudent, selectedTerm));
    }
    private void openSaveDialog(GradeFormOptions options, String selectedStudent, String selectedTerm) {
        JDialog dialog = new JDialog((JFrame) null, "Enter grade", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField sid = new JTextField(selectedStudent);
        sid.setEditable(false);
        JComboBox<String> courseCombo = new JComboBox<>();
        for (Course c : options.courses()) {
            courseCombo.addItem(c.getCourseId() + "  " + c.getCourseName() + "(" + c.getCredit() + " credits)");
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
        form.add(new JLabel("Student ID"));
        form.add(sid);
        form.add(new JLabel("Course"));
        form.add(courseCombo);
        form.add(new JLabel("Semester"));
        form.add(semCombo);
        form.add(new JLabel("Score (0-100) *"));
        form.add(score);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save");
        ok.addActionListener(e -> {
            Object cSel = courseCombo.getSelectedItem();
            if (cSel == null) {
                JOptionPane.showMessageDialog(dialog, "Select a course.", "Notice", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String courseId = cSel.toString().split("\\s+")[0];
            try {
                double s = Double.parseDouble(score.getText().trim());

                String input0=sid.getText();
                String input1=UiKit.semesterValue(semCombo);
                UiKit.save(dialog,ok,() -> {
                    if (services.gradeService().findGrade(input0,courseId,input1).isPresent()) throw new IllegalArgumentException("This grade already exists. Use Correct grade and provide a reason.");
                    services.gradeService().saveGrade(input0, courseId,
                        input1, s); return null; },() -> {
                dialog.dispose();
                reloadCombos();
                refresh();

                });
            } catch (NumberFormatException ex) {
                UiKit.showError(dialog,"Score must be numeric.");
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
            JOptionPane.showMessageDialog(this, "Select a grade to delete.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String sid = selectedStudentId();
        String courseId = (String) model.getValueAt(modelRow, 1);
        String semester = (String) model.getValueAt(modelRow, 0);
        if (JOptionPane.showConfirmDialog(this, "Delete this grade record?", "Delete grade",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            UiKit.run(this,trigger,"Deleting...",() -> { services.gradeService().deleteGrade(sid,courseId,semester);return null; },ignored -> refresh());
        }
    }


    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a grade to correct.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String sid = selectedStudentId();
        String courseId = (String) model.getValueAt(modelRow, 1);
        String semester = (String) model.getValueAt(modelRow, 0);
        String courseName = (String) model.getValueAt(modelRow, 2);
        double oldScore = ((Number) model.getValueAt(modelRow, 4)).doubleValue();

        JDialog dialog = new JDialog((JFrame) null, "Correct grade", true);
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

        form.add(new JLabel("Student ID"));
        form.add(sidField);
        form.add(new JLabel("Course"));
        form.add(courseField);
        form.add(new JLabel("Semester"));
        form.add(semField);
        form.add(new JLabel("Previous score"));
        form.add(new JLabel(FMT.format(oldScore) + " points"));
        form.add(new JLabel("New score (0-100) *"));
        form.add(score);
        form.add(new JLabel("Correction reason *")); form.add(reason);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save changes");
        ok.addActionListener(e -> {
            try {
                double newScore = Double.parseDouble(score.getText().trim());
                if (Math.abs(newScore - oldScore) > 1e-9
                        && JOptionPane.showConfirmDialog(dialog,
                        "Change the score from " + FMT.format(oldScore) + " to " + FMT.format(newScore) + "?",
                        "Confirm correction", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION) {
                    return;
                }


                String correctionReason=reason.getText();
                UiKit.save(dialog,ok,() -> { services.gradeService().correctGrade(sid, courseId, semester, newScore,correctionReason); return null; },() -> {
                dialog.dispose();
                reloadCombos();
                refresh();
                JOptionPane.showMessageDialog(this, "Grade corrected.", "Changes saved", JOptionPane.INFORMATION_MESSAGE);

                });
            } catch (NumberFormatException ex) {
                UiKit.showError(dialog,"Score must be numeric.");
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




    private record ScoreChartData(String title, List<String> labels, List<Double> scores) { }
    private record ComparisonData(Map<String, Double> personal, Map<String, Double> overall) { }
    private record TrendData(Map<String, Double> averages, String studentName) { }

    private void showScoreBarChart(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select a student first.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String semester = selectedSemester();
        UiKit.run(this, trigger, "Calculating...", () -> services.transaction(() -> {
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
            String title = "Grade bar chart: " + (student == null ? sid : student.getName()) + " "
                    + (semester == null ? "All semesters" : semester);
            return new ScoreChartData(title, labels, scores);
        }), data -> {
            if (data.labels().isEmpty()) {
                JOptionPane.showMessageDialog(this, "No grade data for this student.", "Notice", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            BarChartPanel chart = new BarChartPanel(data.title(), data.labels());
            chart.addSeries("Grade", data.scores());
            showChartDialog(chart);
        });
    }


    private void showSemesterCompare(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select a student first.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        UiKit.run(this, trigger, "Calculating...", () -> services.transaction(() ->
                new ComparisonData(services.gradeService().averageBySemester(sid),
                        services.gradeService().averageBySemester(null))), data ->
                renderSemesterCompare(data.personal(), data.overall()));
    }

    private void renderSemesterCompare(Map<String, Double> mine, Map<String, Double> all) {
        Map<SemesterRules.Term, String> labels = new TreeMap<>();
        mine.keySet().forEach(label -> labels.merge(SemesterRules.parse(label), label, SemesterRules::preferredLabel));
        all.keySet().forEach(label -> labels.merge(SemesterRules.parse(label), label, SemesterRules::preferredLabel));
        if (labels.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No grade data.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<String> sems = new ArrayList<>(labels.values());
        Map<SemesterRules.Term, Double> personalValues = new LinkedHashMap<>();
        mine.forEach((label, value) -> personalValues.put(SemesterRules.parse(label), value));
        Map<SemesterRules.Term, Double> overallValues = new LinkedHashMap<>();
        all.forEach((label, value) -> overallValues.put(SemesterRules.parse(label), value));
        BarChartPanel chart = new BarChartPanel("Semester comparison: student vs overall average", sems);
        List<Double> mv = labels.keySet().stream().map(term -> personalValues.getOrDefault(term, 0.0)).collect(Collectors.toList());
        List<Double> av = labels.keySet().stream().map(term -> overallValues.getOrDefault(term, 0.0)).collect(Collectors.toList());
        chart.addSeries("Student", mv, UiTheme.PRIMARY);
        chart.addSeries("Overall", av, UiTheme.ACCENT);
        showChartDialog(chart);
    }


    private void showTrendLine(JButton trigger) {
        String sid = selectedStudentId();
        if (sid.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select a student first.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        UiKit.run(this, trigger, "Calculating...", () -> services.transaction(() -> {
            Map<String, Double> averages = services.gradeService().averageBySemester(sid);
            Student student = services.studentService().findById(sid).orElse(null);
            return new TrendData(averages, student == null ? sid : student.getName());
        }), data -> renderTrendLine(data));
    }

    private void renderTrendLine(TrendData data) {
        Map<String, Double> mine = data.averages();
        if (mine.size() < 2) {
            JOptionPane.showMessageDialog(this, "At least two semesters are needed for a trend line.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        LineChartPanel chart = new LineChartPanel(
                "Grade trend: " + data.studentName(),
                new ArrayList<>(mine.keySet()), new ArrayList<>(mine.values()));
        double imp = improvement(mine);
        chart.setNote("Overall grade change: " + (imp >= 0 ? "+" : "") + FMT.format(imp) + " points");
        showChartDialog(chart);
    }


    private void showOverallImprovement(JButton trigger) {
        UiKit.run(this, trigger, "Calculating...", () -> services.gradeService().averageBySemester(null),
                this::renderOverallImprovement);
    }

    private void renderOverallImprovement(Map<String, Double> all) {
        if (all.size() < 2) {
            JOptionPane.showMessageDialog(this, "At least two semesters are needed to calculate change.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        double imp = improvement(all);
        LineChartPanel chart = new LineChartPanel("Overall change in average score",
                new ArrayList<>(all.keySet()), new ArrayList<>(all.values()));
        chart.setNote("Overall change: " + (imp >= 0 ? "+" : "") + FMT.format(imp) + " points");
        showChartDialog(chart);
    }

    private static double improvement(Map<String, Double> averages) {
        List<Double> values = new ArrayList<>(averages.values());
        return values.isEmpty() ? 0.0 : values.get(values.size() - 1) - values.get(0);
    }

    private void showChartDialog(javax.swing.JComponent chart) {
        JDialog dialog = new JDialog((JFrame) null, "Grade analysis", true);
        dialog.setContentPane(new JScrollPane(chart));
        dialog.setSize(840, 500);
        dialog.setLocationRelativeTo(getTopLevelAncestor());
        dialog.setVisible(true);
    }
    public void refreshView() { reloadCombos(); refresh(); }
    private void showCorrectionHistory(JButton trigger) {
        String sid=selectedStudentId();
        if (sid.isEmpty()) { javax.swing.JOptionPane.showMessageDialog(this,"Select a student first.");return; }
        UiKit.run(this, trigger, "Loading...", () -> services.gradeService().changes(sid), rows -> showCorrectionHistoryDialog(rows));
    }
    private void showCorrectionHistoryDialog(List<com.sims.model.GradeChange> rows) {
        DefaultTableModel history=UiKit.tableModel(new String[]{"Student ID","Course ID","Semester","Previous score","New score","Reason","Time"});
        for (var c:rows) history.addRow(new Object[]{c.studentId(),c.courseId(),c.semester(),c.oldScore(),c.newScore(),c.reason(),c.changedAt()});
        JDialog dialog=new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),"Grade correction history",java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.add(UiKit.scroll(UiKit.table(history)));dialog.setSize(980,420);dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }
}
