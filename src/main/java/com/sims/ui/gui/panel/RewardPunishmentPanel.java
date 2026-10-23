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
import java.util.Map;


public class RewardPunishmentPanel extends JPanel {

    private static final String[] COLS = {"Record ID", "Student ID", "Name", "Type", "Title / award", "Level", "Amount / credits", "Academic year", "Date", "Reason / notes"};
    private static final String ALL = "All";

    private final UiKit.Loader loader=new UiKit.Loader(), comboLoader=new UiKit.Loader();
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
        bar.add(UiKit.field("Type:",typeCombo));
        bar.add(UiKit.field("Academic year:",yearCombo));
        JButton query = UiKit.button("Search");
        query.addActionListener(e -> refresh());
        bar.add(query);
        JButton reset=UiKit.ghostButton("Reset");reset.addActionListener(e -> { scopeBar.reset();typeCombo.setSelectedItem(ALL);yearCombo.setSelectedItem(ALL);refresh(); });bar.add(reset);
        return bar;
    }

    private JPanel actionBar() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        JButton add = UiKit.button("+ Add award / discipline record");
        add.addActionListener(e -> showAddDialog(add));
        bar.add(add);
        JButton edit = UiKit.button("Edit award / discipline record", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog(edit));
        bar.add(edit);
        JButton del = UiKit.button("Delete award / discipline record", UiTheme.RED);
        del.addActionListener(e -> deleteSelected(del));
        bar.add(del);
        UiKit.requireSelection(table,edit,del);
        JButton chart = UiKit.ghostButton("Charts");
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("Refresh");
        refresh.addActionListener(e -> {
            scopeBar.reloadAll();
            reloadCombos();
            refresh();
        });
        bar.add(refresh);
        return bar;
    }

    private void reloadCombos() {
        comboLoader.load(typeCombo, () -> services.transaction(() ->
                new RewardOptions(services.rewardPunishmentService().allTypes(),
                        services.rewardPunishmentService().allAcademicYears())), this::applyCombos);
    }
    private record RewardOptions(List<String> types, List<String> years) { }
    private void applyCombos(RewardOptions options) {
        String prevType = (String) typeCombo.getSelectedItem();
        typeCombo.removeAllItems();
        typeCombo.addItem(ALL);
        for (String t : options.types()) {
            typeCombo.addItem(t);
        }
        if (options.types().contains(prevType)) {
            typeCombo.setSelectedItem(prevType);
        }

        String prevYear = (String) yearCombo.getSelectedItem();
        yearCombo.removeAllItems();
        yearCombo.addItem(ALL);
        for (String y : options.years()) {
            yearCombo.addItem(y);
        }
        if (options.years().contains(prevYear)) {
            yearCombo.setSelectedItem(prevYear);
        }
        refresh();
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

    private record RewardCharts(Map<String, Integer> types, Map<String, Integer> classes) { }
    private void showCharts(JButton trigger) {
        UiKit.run(this, trigger, "Calculating...", () -> services.transaction(() ->
                new RewardCharts(services.reportService().rewardsByType(),
                        services.reportService().rewardsByClass())), data ->
                ChartKit.showDialog(this, "Award and discipline statistics",
                        ChartKit.pie("Award and discipline types", data.types()),
                        ChartKit.bar("Award and discipline records by class", data.classes(), UiTheme.ACCENT)));
    }

    private JComboBox<String> studentCombo(List<Student> students) {
        JComboBox<String> combo = new JComboBox<>();
        for (Student s : students) {
            combo.addItem(s.getId() + "  " + s.getName() + "(" + s.getClassName() + ")");
        }
        return combo;
    }

    private static void configureAmountInput(JComboBox<String> type,JTextField amount) {
        Runnable update=() -> {
            String selected=(String)type.getSelectedItem();
            String hint=switch (selected==null?"":selected) {
                case RewardPunishment.TYPE_SCHOLARSHIP -> "Optional; scholarship amount must be positive with at most two decimals. CNY is optional.";
                case RewardPunishment.TYPE_COMPETITION -> "Optional; competition credits must be positive with at most two decimals.";
                case RewardPunishment.TYPE_PUNISHMENT -> "Leave blank for disciplinary actions.";
                default -> "Amount / credits is optional.";
            };
            UiKit.placeholder(amount,hint);
        };
        type.addActionListener(event -> update.run());
        update.run();
    }

    private void showAddDialog(JButton trigger) {
        UiKit.run(this, trigger, "Loading...", () -> services.studentService().getAll(), this::openAddDialog);
    }
    private void openAddDialog(List<Student> students) {
        JDialog dialog = new JDialog((JFrame) null, "Add award / discipline record", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(9, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JComboBox<String> stu = studentCombo(students);
        JComboBox<String> type = new JComboBox<>(new String[]{"Scholarship", "Competition award", "Disciplinary action"});
        JTextField title = new JTextField();
        JTextField level = new JTextField();
        JTextField amount = new JTextField();
        configureAmountInput(type,amount);
        JTextField year = new JTextField();
        JTextField date = new JTextField();
        JTextField note = new JTextField();

        form.add(new JLabel("Student *"));
        form.add(stu);
        form.add(new JLabel("Type *"));
        form.add(type);
        form.add(new JLabel("Title / award *"));
        form.add(title);
        form.add(new JLabel("Level"));
        form.add(level);
        form.add(new JLabel("Amount / credits"));
        form.add(amount);
        form.add(new JLabel("Academic year"));
        form.add(year);
        form.add(new JLabel("Date"));
        form.add(date);
        form.add(new JLabel("Reason / notes"));
        form.add(note);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save");
        ok.addActionListener(e -> {
            Object s = stu.getSelectedItem();
            if (s == null) {
                JOptionPane.showMessageDialog(dialog, "Select a student.", "Notice", JOptionPane.WARNING_MESSAGE);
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

    private void showEditDialog(JButton trigger) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a record to edit.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=table.convertRowIndexToModel(row);
        Object[] values = new Object[model.getColumnCount()];
        for (int i=0; i<values.length; i++) values[i]=model.getValueAt(row,i);
        UiKit.run(this, trigger, "Loading...", () -> services.studentService().getAll(),
                students -> openEditDialog(values,students));
    }

    private void openEditDialog(Object[] values, List<Student> students) {
        String id = (String) values[0];

        JDialog dialog = new JDialog((JFrame) null, "Edit award / discipline record", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(9, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JComboBox<String> stu = studentCombo(students);
        for (int i=0; i<stu.getItemCount(); i++) {
            if (stu.getItemAt(i).split("\\s+")[0].equals(values[1])) {
                stu.setSelectedIndex(i);
                break;
            }
        }
        JComboBox<String> type = new JComboBox<>(new String[]{"Scholarship", "Competition award", "Disciplinary action"});
        type.setSelectedItem(values[3]);
        JTextField title = new JTextField((String) values[4]);
        JTextField level = new JTextField((String) values[5]);
        JTextField amount = new JTextField((String) values[6]);
        configureAmountInput(type,amount);
        JTextField year = new JTextField((String) values[7]);
        JTextField date = new JTextField((String) values[8]);
        JTextField note = new JTextField((String) values[9]);

        form.add(new JLabel("Student *"));
        form.add(stu);
        form.add(new JLabel("Type *"));
        form.add(type);
        form.add(new JLabel("Title / award *"));
        form.add(title);
        form.add(new JLabel("Level"));
        form.add(level);
        form.add(new JLabel("Amount / credits"));
        form.add(amount);
        form.add(new JLabel("Academic year"));
        form.add(year);
        form.add(new JLabel("Date"));
        form.add(date);
        form.add(new JLabel("Reason / notes"));
        form.add(note);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save changes");
        ok.addActionListener(e -> {
            Object s = stu.getSelectedItem();
            if (s == null) {
                JOptionPane.showMessageDialog(dialog, "Select a student.", "Notice", JOptionPane.WARNING_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Select a record to delete.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=table.convertRowIndexToModel(row);
        String id = (String) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "Delete this award / discipline record?", "Delete", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            UiKit.run(this,trigger,"Deleting...",() -> { services.rewardPunishmentService().delete(id);return null; },ignored -> { reloadCombos();refresh(); });
        }
    }
    public void refreshView() { scopeBar.reloadAll();reloadCombos(); refresh(); }
}
