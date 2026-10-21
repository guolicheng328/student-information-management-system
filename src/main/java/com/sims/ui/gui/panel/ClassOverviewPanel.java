package com.sims.ui.gui.panel;

import com.sims.model.ClassInfo;
import com.sims.model.Student;
import com.sims.service.Services;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;
import com.sims.ui.gui.chart.ChartKit;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;

/**
 * 班级概览页：按班级查看班主任/辅导员/联系电话，并列出该班学生名单。
 */
public class ClassOverviewPanel extends JPanel {

    private static final String[] COLS = {"学号", "姓名", "性别", "班级", "联系方式"};

    private final Services services;
    private final JComboBox<String> classCombo = new JComboBox<>();
    private final JLabel headTeacher = value();
    private final JLabel counselor = value();
    private final JLabel phone = value();
    private final JLabel count = value();
    private final DefaultTableModel model = UiKit.tableModel(COLS);
    private final JTable table = UiKit.table(model);

    public ClassOverviewPanel(Services services) {
        this.services = services;
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildTop(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        reloadCombo();
        refresh();
    }

    private JPanel buildTop() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(new JLabel("班级："));
        bar.add(classCombo);
        JButton refresh = UiKit.button("查看");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        JButton reload = UiKit.ghostButton("刷新班级");
        reload.addActionListener(e -> {
            reloadCombo();
            refresh();
        });
        bar.add(reload);
        JButton chart = UiKit.ghostButton("图表统计");
        chart.addActionListener(e -> showCharts());
        bar.add(chart);
        return bar;
    }

    private JPanel buildCenter() {
        JPanel wrap = new JPanel(new BorderLayout(0, 10));
        wrap.setBackground(UiTheme.BACKGROUND);

        JPanel info = new JPanel(new GridLayout(1, 4, 12, 6));
        info.setBackground(UiTheme.PANEL_BG);
        info.setBorder(BorderFactory.createTitledBorder("班级信息"));
        info.add(infoBox("班主任", headTeacher, UiTheme.PRIMARY_DARK));
        info.add(infoBox("辅导员", counselor, UiTheme.PRIMARY_DARK));
        info.add(infoBox("联系电话", phone, UiTheme.ACCENT));
        info.add(infoBox("学生人数", count, UiTheme.GREEN));

        wrap.add(info, BorderLayout.NORTH);
        wrap.add(UiKit.scroll(table), BorderLayout.CENTER);
        return wrap;
    }

    private JPanel infoBox(String title, JLabel value, java.awt.Color color) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UiTheme.PANEL_BG);
        JLabel t = new JLabel(title);
        t.setFont(UiTheme.FONT_SMALL);
        t.setForeground(UiTheme.GRID.darker());
        value.setForeground(color);
        value.setFont(UiTheme.FONT_BOLD);
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private static JLabel value() {
        JLabel l = new JLabel("—");
        l.setFont(UiTheme.FONT_BOLD);
        return l;
    }

    private void showCharts() {
        ChartKit.showDialog(this, "班级统计图表",
                ChartKit.bar("各班级学生人数", services.reportService().studentsByClass(), UiTheme.PRIMARY));
    }

    private void reloadCombo() {
        String prev = (String) classCombo.getSelectedItem();
        classCombo.removeAllItems();
        for (String c : services.classInfoService().allClassNames()) {
            classCombo.addItem(c);
        }
        if (prev != null) {
            classCombo.setSelectedItem(prev);
        }
    }

    private void refresh() {
        model.setRowCount(0);
        String className = (String) classCombo.getSelectedItem();
        if (className == null) {
            headTeacher.setText("—");
            counselor.setText("—");
            phone.setText("—");
            count.setText("0");
            return;
        }
        ClassInfo info = services.classInfoService().findByClassName(className).orElse(null);
        headTeacher.setText(info == null ? "—" : info.getHeadTeacher());
        counselor.setText(info == null ? "—" : info.getCounselor());
        phone.setText(info == null ? "—" : info.getPhone());

        List<Student> roster = services.classInfoService().roster(className);
        for (Student s : roster) {
            model.addRow(new Object[]{s.getId(), s.getName(), s.getGender(), s.getClassName(), s.getPhone()});
        }
        count.setText(String.valueOf(roster.size()));
    }
}
