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

/**
 * 课程管理页：课程明细（总体概览）、学期课表（按学期编号查看当前学期课程明细）、
 * 课程类别筛选、新增/删除课程。
 */
public class CoursePanel extends JPanel {

    private static final String[] COLS = {"课程编号", "课程名称", "授课老师", "学分", "课程类别", "授课学院", "上课日期", "开课学期"};
    private static final String ALL = "全部";

    private final UiKit.Loader loader=new UiKit.Loader(), comboLoader=new UiKit.Loader();
    private final Services services;
    private final JComboBox<String> collegeCombo = new JComboBox<>();
    private final JComboBox<String> semesterCombo = new JComboBox<>();
    private final JComboBox<String> categoryCombo = new JComboBox<>(new String[]{ALL,"必修课","选修课"});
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
        bar.add(UiKit.field("学院：",collegeCombo));
        bar.add(UiKit.field("学期：",semesterCombo));
        bar.add(UiKit.field("类别：",categoryCombo));
        JButton query = UiKit.button("查询");
        query.addActionListener(e -> refresh());
        bar.add(query);
        JButton reset=UiKit.ghostButton("重置");
        reset.addActionListener(e -> {
            collegeCombo.setSelectedItem(ALL);semesterCombo.setSelectedItem(ALL);categoryCombo.setSelectedItem(ALL);refresh();
        });
        bar.add(reset);
        JButton add = UiKit.button("＋ 新增课程");
        add.addActionListener(e -> showAddDialog());
        bar.add(add);
        JButton edit = UiKit.button("编辑 / 修改课程", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog());
        bar.add(edit);
        JButton del = UiKit.button("删除课程", UiTheme.RED);
        del.addActionListener(e -> deleteSelected(del));
        bar.add(del);
        UiKit.requireSelection(table,edit,del);
        JButton chart = UiKit.ghostButton("图表统计");
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("刷新");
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
            scheduleLabel.setText((sem.isEmpty()?"查询结果":sem+" 学期课表")+" · "+courses.size()+" 门课程");
        });
    }

    private record CourseCharts(Map<String, Integer> colleges, Map<String, Integer> categories,
                                Map<String, Integer> semesters) { }
    private void showCharts(JButton trigger) {
        UiKit.run(this, trigger, "正在统计…", () -> services.transaction(() ->
                new CourseCharts(services.reportService().coursesByCollege(),
                        services.reportService().coursesByCategory(),
                        services.reportService().coursesBySemester())), data ->
                ChartKit.showDialog(this, "课程统计图表",
                        ChartKit.bar("各学院课程数", data.colleges(), UiTheme.PRIMARY),
                        ChartKit.pie("课程类别分布", data.categories()),
                        ChartKit.bar("各学期课程数", data.semesters(), UiTheme.ACCENT)));
    }

    private void showAddDialog() {
        JDialog dialog = new JDialog((JFrame) null, "新增课程", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(8, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JTextField teacher = new JTextField();
        JTextField credit = new JTextField();
        JComboBox<String> cat = new JComboBox<>(new String[]{"必修课", "选修课"});
        JTextField college = new JTextField();
        JTextField schedule = new JTextField();
        JComboBox<String> sem = UiKit.semesterBox(currentSemesterOptions());

        form.add(new JLabel("课程编号 *"));
        form.add(id);
        form.add(new JLabel("课程名称 *"));
        form.add(name);
        form.add(new JLabel("授课老师"));
        form.add(teacher);
        form.add(new JLabel("学分 *"));
        form.add(credit);
        form.add(new JLabel("课程类别 *"));
        form.add(cat);
        form.add(new JLabel("授课学院"));
        form.add(college);
        form.add(new JLabel("上课日期"));
        form.add(schedule);
        form.add(new JLabel("开课学期"));
        form.add(sem);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存");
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
                UiKit.showError(dialog,"学分必须是数字");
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

    /** 编辑 / 修改课程：课程编号为主键不可修改，其余字段可编辑 */
    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选择要修改的课程", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String courseId = (String) model.getValueAt(modelRow, 0);

        JDialog dialog = new JDialog((JFrame) null, "编辑 / 修改课程", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(8, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField id = new JTextField(courseId);
        id.setEditable(false);
        JTextField name = new JTextField((String) model.getValueAt(modelRow, 1));
        JTextField teacher = new JTextField((String) model.getValueAt(modelRow, 2));
        Object creditVal = model.getValueAt(modelRow, 3);
        JTextField credit = new JTextField(creditVal == null ? "" : creditVal.toString());
        JComboBox<String> cat = new JComboBox<>(new String[]{"必修课", "选修课"});
        cat.setSelectedItem(model.getValueAt(modelRow, 4));
        JTextField college = new JTextField((String) model.getValueAt(modelRow, 5));
        JTextField schedule = new JTextField((String) model.getValueAt(modelRow, 6));
        JComboBox<String> sem = UiKit.semesterBox(currentSemesterOptions());
        sem.setSelectedItem(model.getValueAt(modelRow, 7));

        form.add(new JLabel("课程编号（不可修改）"));
        form.add(id);
        form.add(new JLabel("课程名称 *"));
        form.add(name);
        form.add(new JLabel("授课老师"));
        form.add(teacher);
        form.add(new JLabel("学分 *"));
        form.add(credit);
        form.add(new JLabel("课程类别 *"));
        form.add(cat);
        form.add(new JLabel("授课学院"));
        form.add(college);
        form.add(new JLabel("上课日期"));
        form.add(schedule);
        form.add(new JLabel("开课学期"));
        form.add(sem);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存修改");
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
                JOptionPane.showMessageDialog(this, "已修改课程【" + name.getText().trim() + "】", "修改成功",
                        JOptionPane.INFORMATION_MESSAGE);

                });
            } catch (NumberFormatException ex) {
                UiKit.showError(dialog,"学分必须是数字");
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
            JOptionPane.showMessageDialog(this, "请先在表格中选择要删除的课程", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        String courseId = (String) model.getValueAt(modelRow, 0);
        UiKit.run(this,trigger,"正在检查…",() -> services.courseService().deletionImpact(courseId), impact -> {
            if (JOptionPane.showConfirmDialog(this, "确定删除课程？将删除 "+impact.grades()+" 条成绩、"+impact.enrollments()+" 条选课，审计记录保留。", "删除课程",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION) {
                UiKit.run(this,trigger,"正在删除…",() -> { services.courseService().deleteCourse(courseId);return null; },ignored -> { reloadCombos();refresh(); });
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
