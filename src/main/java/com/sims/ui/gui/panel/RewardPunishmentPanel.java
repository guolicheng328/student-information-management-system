package com.sims.ui.gui.panel;

import com.sims.model.RewardPunishment;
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
import java.util.List;

/**
 * 奖惩信息页：处分 / 奖学金 / 竞赛获奖 记录的增删改查。
 * 查询维度：学院/专业/班级 + 类型 + 学年（级联下拉，与 CUI 一致）。
 */
public class RewardPunishmentPanel extends JPanel {

    private static final String[] COLS = {"编号", "学号", "姓名", "类型", "名称/奖项", "等级", "金额/学分", "学年", "日期", "事由/备注"};
    private static final String ALL = "全部";

    private final UiKit.Loader loader=new UiKit.Loader();
    private final Services services;
    private final ScopeFilterBar scopeBar;
    private final JComboBox<String> typeCombo = new JComboBox<>();
    private final JComboBox<String> yearCombo = new JComboBox<>();
    private final DefaultTableModel model = UiKit.tableModel(COLS);
    private final JTable table = UiKit.table(model);

    public RewardPunishmentPanel(Services services) {
        this.services = services;
        this.scopeBar = new ScopeFilterBar(services);
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildTop(), BorderLayout.NORTH);
        add(UiKit.scroll(table), BorderLayout.CENTER);
        UiKit.enableSort(table);scopeBar.setOnChange(this::refresh);
        reloadCombos();
        refresh();
    }

    private JPanel buildTop() {
        JPanel wrap = new JPanel();
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setBackground(UiTheme.BACKGROUND);
        wrap.add(queryBar());
        wrap.add(actionBar());
        return wrap;
    }

    private JPanel queryBar() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(scopeBar);
        bar.add(UiKit.field("类型：",typeCombo));
        bar.add(UiKit.field("学年：",yearCombo));
        JButton query = UiKit.button("查询");
        query.addActionListener(e -> refresh());
        bar.add(query);
        JButton reset=UiKit.ghostButton("重置");reset.addActionListener(e -> { scopeBar.reset();typeCombo.setSelectedItem(ALL);yearCombo.setSelectedItem(ALL);refresh(); });bar.add(reset);
        return bar;
    }

    private JPanel actionBar() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        JButton add = UiKit.button("＋ 新增奖惩记录");
        add.addActionListener(e -> showAddDialog());
        bar.add(add);
        JButton edit = UiKit.button("修改奖惩记录", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog());
        bar.add(edit);
        JButton del = UiKit.button("删除奖惩记录", UiTheme.RED);
        del.addActionListener(e -> deleteSelected(del));
        bar.add(del);
        UiKit.requireSelection(table,edit,del);
        JButton chart = UiKit.ghostButton("图表统计");
        chart.addActionListener(e -> showCharts());
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("刷新");
        refresh.addActionListener(e -> {
            scopeBar.reloadAll();
            reloadCombos();
            refresh();
        });
        bar.add(refresh);
        return bar;
    }

    private void reloadCombos() {
        String prevType = (String) typeCombo.getSelectedItem();
        typeCombo.removeAllItems();
        typeCombo.addItem(ALL);
        for (String t : services.rewardPunishmentService().allTypes()) {
            typeCombo.addItem(t);
        }
        if (prevType != null) {
            typeCombo.setSelectedItem(prevType);
        }

        String prevYear = (String) yearCombo.getSelectedItem();
        yearCombo.removeAllItems();
        yearCombo.addItem(ALL);
        for (String y : services.rewardPunishmentService().allAcademicYears()) {
            yearCombo.addItem(y);
        }
        if (prevYear != null) {
            yearCombo.setSelectedItem(prevYear);
        }
    }

    private String selectedType() {
        Object s = typeCombo.getSelectedItem();
        return s == null || ALL.equals(s) ? "" : s.toString();
    }

    private String selectedYear() {
        Object s = yearCombo.getSelectedItem();
        return s == null || ALL.equals(s) ? "" : s.toString();
    }

    private void refresh() {
        String college=scopeBar.selectedCollege(),major=scopeBar.selectedMajor(),clazz=scopeBar.selectedClass(),type=selectedType(),year=selectedYear();model.setRowCount(0);
        loader.load(this,() -> services.transaction(() -> {
            java.util.List<Object[]> rows=new java.util.ArrayList<>();
            for (RewardPunishment r:services.rewardPunishmentService().queryByGroup(college,major,clazz,type,year)) {
                String name=services.studentService().findById(r.getStudentId()).map(Student::getName).orElse("");
                rows.add(new Object[]{r.getId(),r.getStudentId(),name,r.getType(),r.getTitle(),r.getLevel(),r.getAmount(),r.getAcademicYear(),r.getDate(),r.getNote()});
            }
            return rows;
        }),rows -> { model.setRowCount(0);rows.forEach(model::addRow); });
    }

    private void showCharts() {
        ChartKit.showDialog(this, "奖惩统计图表",
                ChartKit.pie("奖惩类型分布", services.reportService().rewardsByType()),
                ChartKit.bar("各班级奖惩记录数", services.reportService().rewardsByClass(), UiTheme.ACCENT));
    }

    private JComboBox<String> studentCombo() {
        JComboBox<String> combo = new JComboBox<>();
        for (Student s : services.studentService().getAll()) {
            combo.addItem(s.getId() + "  " + s.getName() + "（" + s.getClassName() + "）");
        }
        return combo;
    }

    private static void configureAmountInput(JComboBox<String> type,JTextField amount) {
        Runnable update=() -> {
            String selected=(String)type.getSelectedItem();
            String hint=switch (selected==null?"":selected) {
                case RewardPunishment.TYPE_SCHOLARSHIP -> "可留空；奖学金金额须为正数，最多两位小数，可带“元”";
                case RewardPunishment.TYPE_COMPETITION -> "可留空；竞赛学分须为正数，最多两位小数，可带“学分”";
                case RewardPunishment.TYPE_PUNISHMENT -> "处分不适用金额/学分，请留空";
                default -> "金额/学分可留空";
            };
            UiKit.placeholder(amount,hint);
        };
        type.addActionListener(event -> update.run());
        update.run();
    }

    private void showAddDialog() {
        JDialog dialog = new JDialog((JFrame) null, "新增奖惩记录", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(9, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JComboBox<String> stu = studentCombo();
        JComboBox<String> type = new JComboBox<>(new String[]{"奖学金", "竞赛获奖", "处分"});
        JTextField title = new JTextField();
        JTextField level = new JTextField();
        JTextField amount = new JTextField();
        configureAmountInput(type,amount);
        JTextField year = new JTextField();
        JTextField date = new JTextField();
        JTextField note = new JTextField();

        form.add(new JLabel("学生 *"));
        form.add(stu);
        form.add(new JLabel("类型 *"));
        form.add(type);
        form.add(new JLabel("名称/奖项 *"));
        form.add(title);
        form.add(new JLabel("等级"));
        form.add(level);
        form.add(new JLabel("金额/学分"));
        form.add(amount);
        form.add(new JLabel("学年"));
        form.add(year);
        form.add(new JLabel("日期"));
        form.add(date);
        form.add(new JLabel("事由/备注"));
        form.add(note);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存");
        ok.addActionListener(e -> {
            Object s = stu.getSelectedItem();
            if (s == null) {
                JOptionPane.showMessageDialog(dialog, "请选择学生", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String sid = s.toString().split("\\s+")[0];
            try {

                Object input0=type.getSelectedItem();
                String input1=title.getText();
                String input2=level.getText();
                String input3=amount.getText();
                String input4=year.getText();
                String input5=date.getText();
                String input6=note.getText();
                UiKit.save(dialog,ok,() -> { services.rewardPunishmentService().add(sid, (String) input0,
                        input1, input2, input3,
                        input4, input5, input6); return null; },() -> {
                dialog.dispose();
                reloadCombos();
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

    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选择要修改的记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=table.convertRowIndexToModel(row);
        String id = (String) model.getValueAt(row, 0);

        JDialog dialog = new JDialog((JFrame) null, "修改奖惩记录", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(9, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JComboBox<String> stu = studentCombo();
        stu.setSelectedItem(model.getValueAt(row, 1) + "  " + model.getValueAt(row, 2) + "（" + currentClassName(model.getValueAt(row, 1)) + "）");
        JComboBox<String> type = new JComboBox<>(new String[]{"奖学金", "竞赛获奖", "处分"});
        type.setSelectedItem(model.getValueAt(row, 3));
        JTextField title = new JTextField((String) model.getValueAt(row, 4));
        JTextField level = new JTextField((String) model.getValueAt(row, 5));
        JTextField amount = new JTextField((String) model.getValueAt(row, 6));
        configureAmountInput(type,amount);
        JTextField year = new JTextField((String) model.getValueAt(row, 7));
        JTextField date = new JTextField((String) model.getValueAt(row, 8));
        JTextField note = new JTextField((String) model.getValueAt(row, 9));

        form.add(new JLabel("学生 *"));
        form.add(stu);
        form.add(new JLabel("类型 *"));
        form.add(type);
        form.add(new JLabel("名称/奖项 *"));
        form.add(title);
        form.add(new JLabel("等级"));
        form.add(level);
        form.add(new JLabel("金额/学分"));
        form.add(amount);
        form.add(new JLabel("学年"));
        form.add(year);
        form.add(new JLabel("日期"));
        form.add(date);
        form.add(new JLabel("事由/备注"));
        form.add(note);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存修改");
        ok.addActionListener(e -> {
            Object s = stu.getSelectedItem();
            if (s == null) {
                JOptionPane.showMessageDialog(dialog, "请选择学生", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String sid = s.toString().split("\\s+")[0];
            try {

                Object input0=type.getSelectedItem();
                String input1=title.getText();
                String input2=level.getText();
                String input3=amount.getText();
                String input4=year.getText();
                String input5=date.getText();
                String input6=note.getText();
                UiKit.save(dialog,ok,() -> { services.rewardPunishmentService().update(id, sid, (String) input0,
                        input1, input2, input3,
                        input4, input5, input6); return null; },() -> {
                dialog.dispose();
                reloadCombos();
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

    private String currentClassName(Object studentId) {
        Student s = services.studentService().findById((String) studentId).orElse(null);
        return s == null ? "" : s.getClassName();
    }

    private void deleteSelected(javax.swing.AbstractButton trigger) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选择要删除的记录", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=table.convertRowIndexToModel(row);
        String id = (String) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "确定删除该奖惩记录？", "删除", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            UiKit.run(this,trigger,"正在删除…",() -> { services.rewardPunishmentService().delete(id);return null; },ignored -> { reloadCombos();refresh(); });
        }
    }
    public void refreshView() { scopeBar.reloadAll();reloadCombos(); refresh(); }
}
