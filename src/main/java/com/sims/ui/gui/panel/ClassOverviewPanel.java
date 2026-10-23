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


public class ClassOverviewPanel extends JPanel {

    private static final String[] COLS = {"Student ID", "Name", "Gender", "Class", "Contact"};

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
        bar.add(UiKit.field("Class:",classCombo));
        JButton refresh = UiKit.button("View");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        JButton reload = UiKit.ghostButton("Refresh classes");
        reload.addActionListener(e -> {
            reloadCombo();
            refresh();
        });
        bar.add(reload);
        JButton chart = UiKit.ghostButton("Charts");
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton add=UiKit.button("Add class");add.addActionListener(e -> openClassDialog(false,null));bar.add(add);
        JButton edit=UiKit.ghostButton("Edit class");edit.addActionListener(e -> editClass(edit));bar.add(edit);
        JButton delete=UiKit.ghostButton("Delete class details");delete.addActionListener(e -> deleteClass(delete));bar.add(delete);
        return bar;
    }

    private JPanel buildCenter() {
        JPanel wrap = new JPanel(new BorderLayout(0, 10));
        wrap.setBackground(UiTheme.BACKGROUND);

        JPanel info = new JPanel(new GridLayout(1, 4, 12, 6));
        info.setBackground(UiTheme.PANEL_BG);
        info.setBorder(BorderFactory.createTitledBorder("Class details"));
        info.add(infoBox("Homeroom teacher", headTeacher, UiTheme.PRIMARY_DARK));
        info.add(infoBox("Counselor", counselor, UiTheme.PRIMARY_DARK));
        info.add(infoBox("Phone", phone, UiTheme.ACCENT));
        info.add(infoBox("Students", count, UiTheme.GREEN));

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
        UiKit.run(this, trigger, "Calculating...", () -> services.reportService().studentsByClass(), data ->
                ChartKit.showDialog(this, "Class statistics",
                        ChartKit.bar("Students by class", data, UiTheme.PRIMARY)));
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
        if (selected==null) { javax.swing.JOptionPane.showMessageDialog(this,"Select a class first.");return; }
        UiKit.run(this, trigger, "Loading...", () -> services.classInfoService().findByClassName(selected).orElse(null),
                current -> {
                    if (current==null) javax.swing.JOptionPane.showMessageDialog(this,"This class record no longer exists. Refresh the list.");
                    else openClassDialog(true,current);
                });
    }
    private void openClassDialog(boolean editing, ClassInfo current) {
        javax.swing.JDialog dialog=new javax.swing.JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),editing?"Edit class":"Add class",java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        JPanel form=new JPanel(new GridLayout(4,2));
        javax.swing.JTextField name=new javax.swing.JTextField(current==null?"":current.getClassName());name.setEditable(!editing);
        javax.swing.JTextField head=new javax.swing.JTextField(current==null?"":current.getHeadTeacher());
        javax.swing.JTextField counselorInput=new javax.swing.JTextField(current==null?"":current.getCounselor());
        javax.swing.JTextField phoneInput=new javax.swing.JTextField(current==null?"":current.getPhone());
        form.add(new JLabel("Class name *"));form.add(name);form.add(new JLabel("Homeroom teacher"));form.add(head);
        form.add(new JLabel("Counselor"));form.add(counselorInput);form.add(new JLabel("Phone"));form.add(phoneInput);
        UiKit.prepareForm(dialog,form);dialog.add(form,BorderLayout.CENTER);
        JPanel footer=new JPanel(UiKit.flowLeft());JButton save=UiKit.button("Save"),cancel=UiKit.ghostButton("Cancel");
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
        if (javax.swing.JOptionPane.showConfirmDialog(this,"Delete this class's teacher, counselor, and contact details? Student records will be kept.","Delete class details",javax.swing.JOptionPane.OK_CANCEL_OPTION)!=javax.swing.JOptionPane.OK_OPTION) return;
        UiKit.run(this,trigger,"Deleting...",() -> { services.classInfoService().delete(selected);return null; },ignored -> { reloadCombo();refresh(); });
    }
}
