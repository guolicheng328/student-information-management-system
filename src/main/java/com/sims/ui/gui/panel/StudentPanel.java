package com.sims.ui.gui.panel;

import com.sims.model.DeleteRecord;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 学生管理页：级联下拉查询（学院/专业/班级）、排序、分页、增加、编辑、删除（需原因+审计）。
 * 学号为主键不可修改；GPA/平均分为实时计算列。
 */
public class StudentPanel extends JPanel {

    private static final String[] COLS = {"学号", "姓名", "性别", "民族", "政治面貌", "出生日期", "专业", "班级",
            "学院", "联系方式", "入学年份", "学籍状态", "GPA", "平均分"};
    private static final int[] NUM_COLS = {12, 13};
    private static final String[] DELETE_REASONS = {"转学", "退学", "毕业", "休学", "违规违纪", "其他"};
    private static final String ALL = "全部";
    private static final String[] SORT_KEYS = {"学号", "姓名", "性别", "民族", "政治面貌", "专业", "班级", "学院",
            "入学年份", "学籍状态", "GPA", "平均分"};
    private static final String[] GENDERS = {ALL, "男", "女"};
    private static final String[] STATUSES = {"在读", "休学", "毕业"};
    private static final String[] POLITICAL = {"共青团员", "群众", "中共党员", "其他"};

    private final Services services;
    private final ScopeFilterBar scopeBar;
    private final JComboBox<String> genderCombo = new JComboBox<>(GENDERS);
    private final JComboBox<String> sortCombo = new JComboBox<>(SORT_KEYS);
    private final JButton orderButton = UiKit.ghostButton("升序");
    private final JComboBox<String> pageSizeCombo = new JComboBox<>(new String[]{ALL, "5", "10", "20"});
    private final JLabel pageLabel = new JLabel();
    private final DefaultTableModel model = UiKit.tableModel(COLS, NUM_COLS);
    private final JTable table = UiKit.table(model);

    private final UiKit.Loader loader=new UiKit.Loader();
    private int page = 1;
    private boolean desc = false;

    public StudentPanel(Services services) {
        this.services = services;
        this.scopeBar = new ScopeFilterBar(services);
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildTop(), BorderLayout.NORTH);
        add(UiKit.scroll(table), BorderLayout.CENTER);
        UiKit.renderNumbers(table, NUM_COLS);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int c=0;c<table.getColumnCount();c++) table.getColumnModel().getColumn(c).setPreferredWidth(c==6||c==8?180:c==0?135:110);
        scopeBar.setOnChange(this::refresh);
        refresh();
    }

    private JPanel buildTop() {
        JPanel wrap = new JPanel();
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setBackground(UiTheme.BACKGROUND);
        wrap.add(row1());
        wrap.add(row2());
        wrap.add(row3());
        return wrap;
    }

    private JPanel row1() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(scopeBar);
        bar.add(UiKit.field("性别：",genderCombo));
        JButton search = UiKit.button("查询");
        search.addActionListener(e -> {
            page = 1;
            refresh();
        });
        bar.add(search);
        JButton reset = UiKit.ghostButton("重置");
        reset.addActionListener(e -> {
            scopeBar.reloadAll();
            genderCombo.setSelectedItem(ALL);
            page = 1;
            refresh();
        });
        bar.add(reset);
        return bar;
    }

    private JPanel row2() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        JButton add = UiKit.button("＋ 增加学生信息");
        add.addActionListener(e -> showAddDialog());
        bar.add(add);
        JButton edit = UiKit.button("编辑 / 修改学生信息", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog());
        bar.add(edit);
        JButton del = UiKit.button("删除学生信息", UiTheme.RED);
        del.addActionListener(e -> showDeleteDialog());
        bar.add(del);
        UiKit.requireSelection(table,edit,del);
        JButton log = UiKit.ghostButton("删除记录（审计）");
        log.addActionListener(e -> showDeleteLog());
        bar.add(log);
        JButton chart = UiKit.ghostButton("图表统计");
        chart.addActionListener(e -> showCharts());
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("刷新");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        return bar;
    }

    private JPanel row3() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(UiKit.field("排序：",sortCombo));
        orderButton.addActionListener(e -> {
            desc = !desc;
            orderButton.setText(desc ? "降序" : "升序");
            refresh();
        });
        bar.add(orderButton);
        bar.add(new JLabel("    每页："));
        pageSizeCombo.addActionListener(e -> {
            page = 1;
            refresh();
        });
        bar.add(pageSizeCombo);
        JButton prev = UiKit.ghostButton("上一页");
        prev.addActionListener(e -> {
            if (page > 1) {
                page--;
                refresh();
            }
        });
        bar.add(prev);
        JButton next = UiKit.ghostButton("下一页");
        next.addActionListener(e -> {
            page++;
            refresh();
        });
        bar.add(next);
        pageLabel.setFont(UiTheme.FONT_BOLD);
        pageLabel.setForeground(UiTheme.PRIMARY_DARK);
        bar.add(pageLabel);
        return bar;
    }

    // ============ 数据 ============

    private String selectedGender() {
        Object sel = genderCombo.getSelectedItem();
        return sel == null || ALL.equals(sel) ? null : sel.toString();
    }

    private List<Student> sortedFiltered() {
        List<Student> list = services.studentService().filterByGroup(
                scopeBar.selectedCollege(), scopeBar.selectedMajor(), scopeBar.selectedClass());
        String gender = selectedGender();
        if (gender != null) {
            list = list.stream().filter(s -> gender.equals(s.getGender())).collect(Collectors.toList());
        }
        list.sort(comparator());
        return list;
    }

    private Comparator<Student> comparator() {
        String key = (String) sortCombo.getSelectedItem();
        Comparator<Student> cmp;
        switch (key == null ? "学号" : key) {
            case "姓名": cmp = Comparator.comparing(Student::getName); break;
            case "性别": cmp = Comparator.comparing(Student::getGender); break;
            case "民族": cmp = Comparator.comparing(Student::getEthnicity); break;
            case "政治面貌": cmp = Comparator.comparing(Student::getPoliticalStatus); break;
            case "专业": cmp = Comparator.comparing(Student::getMajor); break;
            case "班级": cmp = Comparator.comparing(Student::getClassName); break;
            case "学院": cmp = Comparator.comparing(Student::getCollege); break;
            case "入学年份": cmp = Comparator.comparing(Student::getEnrollYear); break;
            case "学籍状态": cmp = Comparator.comparing(Student::getEnrollmentStatus); break;
            case "GPA": cmp = Comparator.comparingDouble(s -> services.gradeService().gpa(s.getId())); break;
            case "平均分": cmp = Comparator.comparingDouble(s -> services.gradeService().averageScore(s.getId())); break;
            case "学号":
            default: cmp = Comparator.comparing(Student::getId);
        }
        return desc ? cmp.reversed() : cmp;
    }

    private void refresh() {
        String college=scopeBar.selectedCollege(),major=scopeBar.selectedMajor(),clazz=scopeBar.selectedClass(),gender=selectedGender();
        String sort=java.util.Objects.toString(sortCombo.getSelectedItem(),"学号");
        int size=pageSize(),requested=page;boolean reverse=desc;
        model.setRowCount(0);
        loader.load(this,() -> services.transaction(() -> {
            java.util.List<Object[]> rows=new java.util.ArrayList<>();
            for (Student value:services.studentService().filterByGroup(college,major,clazz)) {
                if (gender!=null && !gender.equals(value.getGender())) continue;
                rows.add(new Object[]{value.getId(),value.getName(),value.getGender(),value.getEthnicity(),value.getPoliticalStatus(),value.getBirthDate(),value.getMajor(),value.getClassName(),value.getCollege(),value.getPhone(),value.getEnrollYear(),value.getEnrollmentStatus(),services.gradeService().gpa(value.getId()),services.gradeService().averageScore(value.getId())});
            }
            int column=java.util.Arrays.asList(COLS).indexOf(sort);
            java.util.Comparator<Object[]> order=(a,b) -> column>=12?Double.compare(((Number)a[column]).doubleValue(),((Number)b[column]).doubleValue()):java.util.Objects.toString(a[Math.max(0,column)],"").compareTo(java.util.Objects.toString(b[Math.max(0,column)],""));
            rows.sort(reverse?order.reversed():order);
            return rows;
        }),rows -> {
            int total=rows.size(),pages=size<=0?1:Math.max(1,(total+size-1)/size);
            page=Math.max(1,Math.min(requested,pages));
            int from=size<=0?0:(page-1)*size,to=size<=0?total:Math.min(total,from+size);
            model.setRowCount(0);for (int i=from;i<to;i++) model.addRow(rows.get(i));
            pageLabel.setText("第 "+page+" / "+pages+" 页（共 "+total+" 人）");
        });
    }

    private int pageSize() {
        Object sel = pageSizeCombo.getSelectedItem();
        if (sel == null || ALL.equals(sel.toString())) {
            return 0;
        }
        try {
            return Integer.parseInt(sel.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ============ 增加 ============

    private void showAddDialog() {
        JDialog dialog = new JDialog((JFrame) null, "增加学生信息", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(12, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JComboBox<String> gender = new JComboBox<>(new String[]{"男", "女"});
        JTextField ethnicity = new JTextField();
        JComboBox<String> political = new JComboBox<>(POLITICAL);
        JTextField birthDate = new JTextField();
        JTextField major = new JTextField();
        JTextField clazz = new JTextField();
        JTextField college = new JTextField();
        JTextField phone = new JTextField();
        JTextField year = new JTextField();
        JComboBox<String> status = new JComboBox<>(STATUSES);

        form.add(new JLabel("学号 *")); form.add(id);
        form.add(new JLabel("姓名 *")); form.add(name);
        form.add(new JLabel("性别")); form.add(gender);
        form.add(new JLabel("民族")); form.add(ethnicity);
        form.add(new JLabel("政治面貌")); form.add(political);
        form.add(new JLabel("出生日期")); form.add(birthDate);
        form.add(new JLabel("专业")); form.add(major);
        form.add(new JLabel("班级")); form.add(clazz);
        form.add(new JLabel("学院")); form.add(college);
        form.add(new JLabel("联系方式")); form.add(phone);
        form.add(new JLabel("入学年份")); form.add(year);
        form.add(new JLabel("学籍状态")); form.add(status);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存");
        ok.addActionListener(e -> {
            try {

                String input0=id.getText();
                String input1=name.getText();
                Object input2=gender.getSelectedItem();
                String input3=ethnicity.getText();
                Object input4=political.getSelectedItem();
                String input5=birthDate.getText();
                String input6=major.getText();
                String input7=clazz.getText();
                String input8=college.getText();
                String input9=phone.getText();
                String input10=year.getText();
                Object input11=status.getSelectedItem();
                UiKit.save(dialog,ok,() -> { services.studentService().addStudent(
                        input0, input1, (String) input2,
                        input3, (String) input4, input5,
                        input6, input7, input8, input9,
                        input10, (String) input11); return null; },() -> {
                dialog.dispose();
                scopeBar.reloadAll();
                page = 1;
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

    // ============ 编辑 / 修改 ============

    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选择要修改的学生", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String id = (String) model.getValueAt(table.convertRowIndexToModel(row), 0);

        JDialog dialog = new JDialog((JFrame) null, "编辑 / 修改学生信息", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(12, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField idField = new JTextField(id);
        idField.setEditable(false);
        JTextField name = new JTextField((String) model.getValueAt(row, 1));
        JComboBox<String> gender = new JComboBox<>(new String[]{"男", "女"});
        gender.setSelectedItem(model.getValueAt(row, 2));
        JTextField ethnicity = new JTextField((String) model.getValueAt(row, 3));
        JComboBox<String> political = new JComboBox<>(POLITICAL);
        political.setSelectedItem(model.getValueAt(row, 4));
        JTextField birthDate = new JTextField((String) model.getValueAt(row, 5));
        JTextField major = new JTextField((String) model.getValueAt(row, 6));
        JTextField clazz = new JTextField((String) model.getValueAt(row, 7));
        JTextField college = new JTextField((String) model.getValueAt(row, 8));
        JTextField phone = new JTextField((String) model.getValueAt(row, 9));
        JTextField year = new JTextField((String) model.getValueAt(row, 10));
        JComboBox<String> status = new JComboBox<>(STATUSES);
        status.setSelectedItem(model.getValueAt(row, 11));

        form.add(new JLabel("学号（不可修改）")); form.add(idField);
        form.add(new JLabel("姓名 *")); form.add(name);
        form.add(new JLabel("性别")); form.add(gender);
        form.add(new JLabel("民族")); form.add(ethnicity);
        form.add(new JLabel("政治面貌")); form.add(political);
        form.add(new JLabel("出生日期")); form.add(birthDate);
        form.add(new JLabel("专业")); form.add(major);
        form.add(new JLabel("班级")); form.add(clazz);
        form.add(new JLabel("学院")); form.add(college);
        form.add(new JLabel("联系方式")); form.add(phone);
        form.add(new JLabel("入学年份")); form.add(year);
        form.add(new JLabel("学籍状态")); form.add(status);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存修改");
        ok.addActionListener(e -> {
            try {

                String input0=name.getText();
                Object input1=gender.getSelectedItem();
                String input2=ethnicity.getText();
                Object input3=political.getSelectedItem();
                String input4=birthDate.getText();
                String input5=major.getText();
                String input6=clazz.getText();
                String input7=college.getText();
                String input8=phone.getText();
                String input9=year.getText();
                Object input10=status.getSelectedItem();
                UiKit.save(dialog,ok,() -> { services.studentService().updateStudent(
                        id, input0, (String) input1,
                        input2, (String) input3, input4,
                        input5, input6, input7, input8,
                        input9, (String) input10); return null; },() -> {
                dialog.dispose();
                scopeBar.reloadAll();
                refresh();
                JOptionPane.showMessageDialog(this, "已修改学生【" + name.getText().trim() + "】的信息", "修改成功",
                        JOptionPane.INFORMATION_MESSAGE);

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

    // ============ 图表 ============

    private void showCharts() {
        ChartKit.showDialog(this, "学生统计图表",
                ChartKit.pie("学生性别分布", services.reportService().studentGenderDistribution()),
                ChartKit.bar("各专业学生人数", services.reportService().studentsByMajor(), UiTheme.PRIMARY),
                ChartKit.pie("学籍状态分布", services.reportService().studentsByEnrollmentStatus()));
    }

    // ============ 删除 / 审计 ============

    private void showDeleteDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选择要删除的学生", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=table.convertRowIndexToModel(row);
        String studentId = (String) model.getValueAt(row, 0);
        String studentName = (String) model.getValueAt(row, 1);

        JPanel p = new JPanel(new GridLayout(2, 1, 6, 10));
        var impact=services.studentService().deletionImpact(studentId);
        long rewards=services.rewardPunishmentService().getAll().stream().filter(r -> studentId.equals(r.getStudentId())).count();
        p.add(new JLabel("<html>确定删除学生【"+studentName+"（"+studentId+"）】？<br>将同时删除 "+impact.grades()+" 条成绩、"+impact.enrollments()+" 条选课、"+rewards+" 条奖惩；审计记录保留。</html>"));
        JComboBox<String> reasons = new JComboBox<>(DELETE_REASONS);
        JTextField detail = new JTextField(20);
        detail.setToolTipText("可补充说明");
        JPanel reasonBox = new JPanel(new BorderLayout(8, 0));
        reasonBox.add(new JLabel("删除原因（判定）："), BorderLayout.WEST);
        reasonBox.add(reasons, BorderLayout.CENTER);
        reasonBox.add(detail, BorderLayout.EAST);
        p.add(reasonBox);

        int opt = JOptionPane.showConfirmDialog(this, p, "删除学生信息", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (opt != JOptionPane.OK_OPTION) {
            return;
        }
        String reason = (String) reasons.getSelectedItem();
        if (detail.getText() != null && !detail.getText().trim().isEmpty()) {
            reason += " - " + detail.getText().trim();
        }
        try {
            services.studentService().deleteStudent(studentId, reason);
            scopeBar.reloadAll();
            refresh();
            JOptionPane.showMessageDialog(this, "已删除学生【" + studentName + "】，原因：" + reason, "删除成功",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void showDeleteLog() {
        List<DeleteRecord> logs = services.studentService().getDeleteLog();
        DefaultTableModel m = UiKit.tableModel(new String[]{"学号", "姓名", "删除原因", "删除时间"});
        for (DeleteRecord r : logs) {
            m.addRow(new Object[]{r.getStudentId(), r.getStudentName(), r.getReason(), r.getTime()});
        }
        JTable t = UiKit.table(m);
        JDialog dialog = new JDialog((JFrame) null, "删除记录（审计）", true);
        dialog.setContentPane(UiKit.scroll(t));
        dialog.setSize(560, 300);
        dialog.setLocationRelativeTo(getTopLevelAncestor());
        dialog.setVisible(true);
    }
    public void refreshView() { scopeBar.reloadAll(); refresh(); }
}
