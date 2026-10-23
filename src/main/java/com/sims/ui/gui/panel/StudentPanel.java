package com.sims.ui.gui.panel;

import com.sims.model.DeleteRecord;
import com.sims.model.Student;
import com.sims.service.Services;
import com.sims.service.ReportService;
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


public class StudentPanel extends JPanel {

    private static final String[] COLS = {"Student ID", "Name", "Gender", "Ethnicity", "Political status", "Date of birth", "Major", "Class",
            "College", "Contact", "Admission year", "Enrollment status", "GPA", "Average score"};
    private static final int[] NUM_COLS = {12, 13};
    private static final String[] DELETE_REASONS = {"Transfer", "Withdrawal", "Graduated", "On leave", "Conduct violation", "Other"};
    private static final String ALL = "All";
    private static final String[] SORT_KEYS = {"Student ID", "Name", "Gender", "Ethnicity", "Political status", "Major", "Class", "College",
            "Admission year", "Enrollment status", "GPA", "Average score"};
    private static final String[] GENDERS = {ALL, "Male", "Female", ReportService.GENDER_MISSING, ReportService.GENDER_UNKNOWN};
    private static final String[] GENDER_INPUTS = {"", "Male", "Female"};
    private static final String[] STATUSES = {"Enrolled", "On leave", "Graduated"};
    private static final String[] POLITICAL = {"Youth League member", "Unaffiliated", "CPC member", "Other"};

    private final Services services;
    private final ScopeFilterBar scopeBar;
    private final JComboBox<String> genderCombo = new JComboBox<>(GENDERS);
    private final JComboBox<String> sortCombo = new JComboBox<>(SORT_KEYS);
    private final JButton orderButton = UiKit.ghostButton("Ascending");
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
        bar.add(UiKit.field("Gender:",genderCombo));
        JButton search = UiKit.button("Search");
        search.addActionListener(e -> {
            page = 1;
            refresh();
        });
        bar.add(search);
        JButton reset = UiKit.ghostButton("Reset");
        reset.addActionListener(e -> {
            scopeBar.reset();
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
        JButton add = UiKit.button("+ Add student");
        add.addActionListener(e -> showAddDialog());
        bar.add(add);
        JButton edit = UiKit.button("Edit student", UiTheme.GREEN);
        edit.addActionListener(e -> showEditDialog());
        bar.add(edit);
        JButton del = UiKit.button("Delete student", UiTheme.RED);
        del.addActionListener(e -> showDeleteDialog(del));
        bar.add(del);
        UiKit.requireSelection(table,edit,del);
        JButton log = UiKit.ghostButton("Deletion history");
        log.addActionListener(e -> showDeleteLog(log));
        bar.add(log);
        JButton chart = UiKit.ghostButton("Charts");
        chart.addActionListener(e -> showCharts(chart));
        bar.add(chart);
        JButton refresh = UiKit.ghostButton("Refresh");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        return bar;
    }

    private JPanel row3() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(UiKit.field("Sort by:",sortCombo));
        orderButton.addActionListener(e -> {
            desc = !desc;
            orderButton.setText(desc ? "Descending" : "Ascending");
            refresh();
        });
        bar.add(orderButton);
        bar.add(new JLabel("    Per page:"));
        pageSizeCombo.addActionListener(e -> {
            page = 1;
            refresh();
        });
        bar.add(pageSizeCombo);
        JButton prev = UiKit.ghostButton("Previous");
        prev.addActionListener(e -> {
            if (page > 1) {
                page--;
                refresh();
            }
        });
        bar.add(prev);
        JButton next = UiKit.ghostButton("Next");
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



    private String selectedGender() {
        Object sel = genderCombo.getSelectedItem();
        return sel == null || ALL.equals(sel) ? null : sel.toString();
    }

    private void refresh() {
        String college=scopeBar.selectedCollege(),major=scopeBar.selectedMajor(),clazz=scopeBar.selectedClass(),gender=selectedGender();
        String sort=java.util.Objects.toString(sortCombo.getSelectedItem(),"Student ID");
        int size=pageSize(),requested=page;boolean reverse=desc;
        model.setRowCount(0);
        loader.load(this,() -> services.transaction(() -> {
            java.util.List<Object[]> rows=new java.util.ArrayList<>();
            for (Student value:services.studentService().filterByGroup(college,major,clazz)) {
                if (gender!=null && !gender.equals(ReportService.genderCategory(value.getGender()))) continue;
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
            pageLabel.setText("Page "+page+" / "+pages+" ("+total+" students)");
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



    private void showAddDialog() {
        JDialog dialog = new JDialog((JFrame) null, "Add student", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(12, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JComboBox<String> gender = new JComboBox<>(GENDER_INPUTS);
        JTextField ethnicity = new JTextField();
        JComboBox<String> political = new JComboBox<>(POLITICAL);
        JTextField birthDate = new JTextField();
        JTextField major = new JTextField();
        JTextField clazz = new JTextField();
        JTextField college = new JTextField();
        JTextField phone = new JTextField();
        JTextField year = new JTextField();
        JComboBox<String> status = new JComboBox<>(STATUSES);

        form.add(new JLabel("Student ID *")); form.add(id);
        form.add(new JLabel("Name *")); form.add(name);
        form.add(new JLabel("Gender (optional)")); form.add(gender);
        form.add(new JLabel("Ethnicity")); form.add(ethnicity);
        form.add(new JLabel("Political status")); form.add(political);
        form.add(new JLabel("Date of birth")); form.add(birthDate);
        form.add(new JLabel("Major")); form.add(major);
        form.add(new JLabel("Class")); form.add(clazz);
        form.add(new JLabel("College")); form.add(college);
        form.add(new JLabel("Contact")); form.add(phone);
        form.add(new JLabel("Admission year")); form.add(year);
        form.add(new JLabel("Enrollment status")); form.add(status);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save");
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



    private void showEditDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a student to edit.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=table.convertRowIndexToModel(row);
        String id = (String) model.getValueAt(row, 0);

        JDialog dialog = new JDialog((JFrame) null, "Edit student", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(12, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField idField = new JTextField(id);
        idField.setEditable(false);
        JTextField name = new JTextField((String) model.getValueAt(row, 1));
        JComboBox<String> gender = new JComboBox<>(GENDER_INPUTS);
        String storedGender = (String) model.getValueAt(row, 2);
        if (storedGender != null && !storedGender.isEmpty() && !"Male".equals(storedGender) && !"Female".equals(storedGender))
            gender.addItem(storedGender);
        gender.setSelectedItem(storedGender == null ? "" : storedGender);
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

        form.add(new JLabel("Student ID (read-only)")); form.add(idField);
        form.add(new JLabel("Name *")); form.add(name);
        form.add(new JLabel("Gender (optional)")); form.add(gender);
        form.add(new JLabel("Ethnicity")); form.add(ethnicity);
        form.add(new JLabel("Political status")); form.add(political);
        form.add(new JLabel("Date of birth")); form.add(birthDate);
        form.add(new JLabel("Major")); form.add(major);
        form.add(new JLabel("Class")); form.add(clazz);
        form.add(new JLabel("College")); form.add(college);
        form.add(new JLabel("Contact")); form.add(phone);
        form.add(new JLabel("Admission year")); form.add(year);
        form.add(new JLabel("Enrollment status")); form.add(status);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("Save changes");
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
                JOptionPane.showMessageDialog(this, "Updated student [" + name.getText().trim() + "] details.", "Changes saved",
                        JOptionPane.INFORMATION_MESSAGE);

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



    private record StudentCharts(Map<String, Integer> genders, Map<String, Integer> majors,
                                 Map<String, Integer> statuses) { }
    private void showCharts(JButton trigger) {
        UiKit.run(this, trigger, "Calculating...", () -> services.transaction(() ->
                new StudentCharts(services.reportService().studentGenderDistribution(),
                        services.reportService().studentsByMajor(),
                        services.reportService().studentsByEnrollmentStatus())), data ->
                ChartKit.showDialog(this, "Student statistics",
                        ChartKit.pie("Gender distribution", data.genders()),
                        ChartKit.bar("Students by major", data.majors(), UiTheme.PRIMARY),
                        ChartKit.pie("Enrollment status", data.statuses())));
    }



    private record StudentDeletionPreview(int grades, int enrollments, long rewards) { }

    private void showDeleteDialog(javax.swing.AbstractButton trigger) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a student to delete.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        row=table.convertRowIndexToModel(row);
        String studentId = (String) model.getValueAt(row, 0);
        String studentName = (String) model.getValueAt(row, 1);

        UiKit.run(this, trigger, "Checking...", () -> services.transaction(() -> {
            var impact=services.studentService().deletionImpact(studentId);
            long rewards=services.rewardPunishmentService().getAll().stream()
                    .filter(r -> studentId.equals(r.getStudentId())).count();
            return new StudentDeletionPreview(impact.grades(), impact.enrollments(), rewards);
        }), preview -> confirmDeleteStudent(trigger, studentId, studentName, preview));
    }

    private void confirmDeleteStudent(javax.swing.AbstractButton trigger, String studentId,
                                      String studentName, StudentDeletionPreview preview) {
        JPanel p = new JPanel(new GridLayout(2, 1, 6, 10));
        p.add(new JLabel("<html>Delete student ["+studentName+"("+studentId+")]?<br>This also deletes "+preview.grades()+" grades, "+preview.enrollments()+" enrollments, "+preview.rewards()+" award / discipline records. Audit history will be kept.</html>"));
        JComboBox<String> reasons = new JComboBox<>(DELETE_REASONS);
        JTextField detail = new JTextField(20);
        detail.setToolTipText("Optional details");
        JPanel reasonBox = new JPanel(new BorderLayout(8, 0));
        reasonBox.add(new JLabel("Deletion reason:"), BorderLayout.WEST);
        reasonBox.add(reasons, BorderLayout.CENTER);
        reasonBox.add(detail, BorderLayout.EAST);
        p.add(reasonBox);

        int opt = JOptionPane.showConfirmDialog(this, p, "Delete student", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (opt != JOptionPane.OK_OPTION) {
            return;
        }
        String reason = (String) reasons.getSelectedItem();
        if (detail.getText() != null && !detail.getText().trim().isEmpty()) {
            reason += " - " + detail.getText().trim();
        }
        String confirmedReason=reason;
        UiKit.run(this,trigger,"Deleting...",() -> { services.studentService().deleteStudent(studentId,confirmedReason);return null; },ignored -> {
            scopeBar.reloadAll();refresh();
            JOptionPane.showMessageDialog(this,"Deleted student ["+studentName+"]; reason: "+confirmedReason,"Deletion complete",JOptionPane.INFORMATION_MESSAGE);
        });
    }

    private void showDeleteLog(JButton trigger) {
        UiKit.run(this, trigger, "Loading...", () -> services.studentService().getDeleteLog(), this::showDeleteLogDialog);
    }
    private void showDeleteLogDialog(List<DeleteRecord> logs) {
        DefaultTableModel m = UiKit.tableModel(new String[]{"Student ID", "Name", "Deletion reason", "Deleted at"});
        for (DeleteRecord r : logs) {
            m.addRow(new Object[]{r.getStudentId(), r.getStudentName(), r.getReason(), r.getTime()});
        }
        JTable t = UiKit.table(m);
        JDialog dialog = new JDialog((JFrame) null, "Deletion history", true);
        dialog.setContentPane(UiKit.scroll(t));
        dialog.setSize(560, 300);
        dialog.setLocationRelativeTo(getTopLevelAncestor());
        dialog.setVisible(true);
    }
    public void refreshView() { scopeBar.reloadAll(); refresh(); }
}
