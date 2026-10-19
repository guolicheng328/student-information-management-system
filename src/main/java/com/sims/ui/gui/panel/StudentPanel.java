package com.sims.ui.gui.panel;

import com.sims.model.DeleteRecord;
import com.sims.model.Student;
import com.sims.service.Services;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;

import javax.swing.BorderFactory;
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
import java.awt.Component;
import java.awt.GridLayout;
import java.util.List;

/**
 * 学生管理页：基础信息查看、增加学生、按原因删除学生、删除审计记录。
 */
public class StudentPanel extends JPanel {

    private static final String[] COLS = {"学号", "姓名", "性别", "专业", "班级", "学院", "联系方式", "入学年份"};
    private static final String[] DELETE_REASONS = {"转学", "退学", "毕业", "休学", "违规违纪", "其他"};

    private final Services services;
    private final JTextField searchField = new JTextField(16);
    private final DefaultTableModel model = UiKit.tableModel(COLS);
    private final JTable table = UiKit.table(model);

    public StudentPanel(Services services) {
        this.services = services;
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildToolbar(), BorderLayout.NORTH);
        add(UiKit.scroll(table), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(new JLabel("关键字："));
        bar.add(searchField);
        JButton search = UiKit.button("搜索");
        search.addActionListener(e -> refresh());
        bar.add(search);

        JButton add = UiKit.button("＋ 增加学生信息");
        add.addActionListener(e -> showAddDialog());
        bar.add(add);

        JButton del = UiKit.button("删除学生信息", UiTheme.RED);
        del.addActionListener(e -> showDeleteDialog());
        bar.add(del);

        JButton log = UiKit.ghostButton("删除记录（审计）");
        log.addActionListener(e -> showDeleteLog());
        bar.add(log);

        JButton refresh = UiKit.ghostButton("刷新");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        return bar;
    }

    private void refresh() {
        model.setRowCount(0);
        for (Student s : services.studentService().search(searchField.getText())) {
            model.addRow(new Object[]{s.getId(), s.getName(), s.getGender(), s.getMajor(),
                    s.getClassName(), s.getCollege(), s.getPhone(), s.getEnrollYear()});
        }
    }

    /** 增加学生信息对话框 */
    private void showAddDialog() {
        JDialog dialog = new JDialog((JFrame) null, "增加学生信息", true);
        dialog.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(8, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(14, 18, 10, 18));

        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JComboBox<String> gender = new JComboBox<>(new String[]{"男", "女"});
        JTextField major = new JTextField();
        JTextField clazz = new JTextField();
        JTextField college = new JTextField();
        JTextField phone = new JTextField();
        JTextField year = new JTextField();

        form.add(new JLabel("学号 *"));
        form.add(id);
        form.add(new JLabel("姓名 *"));
        form.add(name);
        form.add(new JLabel("性别"));
        form.add(gender);
        form.add(new JLabel("专业"));
        form.add(major);
        form.add(new JLabel("班级"));
        form.add(clazz);
        form.add(new JLabel("学院"));
        form.add(college);
        form.add(new JLabel("联系方式"));
        form.add(phone);
        form.add(new JLabel("入学年份"));
        form.add(year);

        JPanel footer = new JPanel(UiKit.flowLeft());
        footer.setBorder(BorderFactory.createEmptyBorder(0, 18, 14, 18));
        JButton ok = UiKit.button("保存");
        ok.addActionListener(e -> {
            try {
                services.studentService().addStudent(
                        id.getText(), name.getText(), (String) gender.getSelectedItem(),
                        major.getText(), clazz.getText(), college.getText(), phone.getText(), year.getText());
                dialog.dispose();
                refresh();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
            }
        });
        JButton cancel = UiKit.ghostButton("取消");
        cancel.addActionListener(e -> dialog.dispose());
        footer.add(ok);
        footer.add(cancel);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(getTopLevelAncestor());
        dialog.setVisible(true);
    }

    /** 删除学生信息：必须给出删除原因（判定） */
    private void showDeleteDialog() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选择要删除的学生", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String studentId = (String) model.getValueAt(row, 0);
        String studentName = (String) model.getValueAt(row, 1);

        JPanel p = new JPanel(new GridLayout(2, 1, 6, 10));
        p.add(new JLabel("确定删除学生【" + studentName + "（" + studentId + "）】？其成绩与选课记录将一并删除。"));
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
            refresh();
            JOptionPane.showMessageDialog(this, "已删除学生【" + studentName + "】，原因：" + reason, "删除成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** 查看删除记录（审计） */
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
}
