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

    private final UiKit.Loader loader=new UiKit.Loader(), comboLoader=new UiKit.Loader();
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
        bar.add(UiKit.field("班级：",classCombo));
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
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton add=UiKit.button("新增班级");add.addActionListener(e -> openClassDialog(false,null));bar.add(add);
        JButton edit=UiKit.ghostButton("编辑班级");edit.addActionListener(e -> editClass(edit));bar.add(edit);
        JButton delete=UiKit.ghostButton("删除班级资料");delete.addActionListener(e -> deleteClass(delete));bar.add(delete);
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

    private void showCharts(JButton trigger) {
        UiKit.run(this, trigger, "正在统计…", () -> services.reportService().studentsByClass(), data ->
                ChartKit.showDialog(this, "班级统计图表",
                        ChartKit.bar("各班级学生人数", data, UiTheme.PRIMARY)));
    }

    private void reloadCombo() {
        comboLoader.load(classCombo, () -> services.classInfoService().allClassNames(), this::applyCombo);
    }
    private void applyCombo(List<String> names) {
        String prev = (String) classCombo.getSelectedItem();
        classCombo.removeAllItems();
        for (String c : names) {
            classCombo.addItem(c);
        }
        if (names.contains(prev)) {
            classCombo.setSelectedItem(prev);
        }
        refresh();
    }

    private record ClassView(ClassInfo info,List<Student> roster) { }
    private void refresh() {
        String name=(String)classCombo.getSelectedItem();model.setRowCount(0);
        loader.load(this,() -> services.transaction(() -> new ClassView(name==null?null:services.classInfoService().findByClassName(name).orElse(null),name==null?List.of():services.classInfoService().roster(name))),view -> {
            ClassInfo info=view.info();headTeacher.setText(info==null?"—":info.getHeadTeacher());counselor.setText(info==null?"—":info.getCounselor());phone.setText(info==null?"—":info.getPhone());
            model.setRowCount(0);for (Student value:view.roster()) model.addRow(new Object[]{value.getId(),value.getName(),value.getGender(),value.getClassName(),value.getPhone()});
            count.setText(String.valueOf(view.roster().size()));
        });
    }
    public void refreshView() { reloadCombo(); refresh(); }
    private void editClass(JButton trigger) {
        String selected=(String)classCombo.getSelectedItem();
        if (selected==null) { javax.swing.JOptionPane.showMessageDialog(this,"请先选择班级");return; }
        UiKit.run(this, trigger, "正在读取…", () -> services.classInfoService().findByClassName(selected).orElse(null),
                current -> {
                    if (current==null) javax.swing.JOptionPane.showMessageDialog(this,"班级资料已不存在，请刷新列表");
                    else openClassDialog(true,current);
                });
    }
    private void openClassDialog(boolean editing, ClassInfo current) {
        javax.swing.JDialog dialog=new javax.swing.JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),editing?"编辑班级":"新增班级",java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        JPanel form=new JPanel(new GridLayout(4,2));
        javax.swing.JTextField name=new javax.swing.JTextField(current==null?"":current.getClassName());name.setEditable(!editing);
        javax.swing.JTextField head=new javax.swing.JTextField(current==null?"":current.getHeadTeacher());
        javax.swing.JTextField counselorInput=new javax.swing.JTextField(current==null?"":current.getCounselor());
        javax.swing.JTextField phoneInput=new javax.swing.JTextField(current==null?"":current.getPhone());
        form.add(new JLabel("班级名称 *"));form.add(name);form.add(new JLabel("班主任"));form.add(head);
        form.add(new JLabel("辅导员"));form.add(counselorInput);form.add(new JLabel("联系电话"));form.add(phoneInput);
        UiKit.prepareForm(dialog,form);dialog.add(form,BorderLayout.CENTER);
        JPanel footer=new JPanel(UiKit.flowLeft());JButton save=UiKit.button("保存"),cancel=UiKit.ghostButton("取消");
        save.addActionListener(e -> {
            String className=name.getText(),teacher=head.getText(),counselorName=counselorInput.getText(),phoneText=phoneInput.getText();
            UiKit.save(dialog,save,() -> editing?services.classInfoService().update(className,teacher,counselorName,phoneText):services.classInfoService().add(className,teacher,counselorName,phoneText),() -> {
                dialog.dispose();reloadCombo();classCombo.setSelectedItem(className.trim());refresh();
            });
        });
        cancel.addActionListener(e -> dialog.dispose());footer.add(save);footer.add(cancel);dialog.add(footer,BorderLayout.SOUTH);
        dialog.pack();dialog.setLocationRelativeTo(this);dialog.setVisible(true);
    }
    private void deleteClass(javax.swing.AbstractButton trigger) {
        String selected=(String)classCombo.getSelectedItem();if (selected==null) return;
        if (javax.swing.JOptionPane.showConfirmDialog(this,"删除该班级的班主任、辅导员和联系方式资料？学生档案保留。","删除班级资料",javax.swing.JOptionPane.OK_CANCEL_OPTION)!=javax.swing.JOptionPane.OK_OPTION) return;
        UiKit.run(this,trigger,"正在删除…",() -> { services.classInfoService().delete(selected);return null; },ignored -> { reloadCombo();refresh(); });
    }
}
