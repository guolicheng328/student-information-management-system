package com.sims.ui.gui;

import com.sims.model.Student;
import com.sims.service.Services;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Supplier;

/**
 * 级联筛选条（学院 → 专业 → 班级）：与 CUI 的级联下拉对应。
 * 选择学院后，专业/班级下拉只显示该学院下的选项；选「全部」表示不过滤。
 */
public class ScopeFilterBar extends JPanel {

    private static final String ALL = "全部";

    private final Supplier<List<Student>> studentReader;
    private final UiKit.Loader loader = new UiKit.Loader();
    private List<Student> students = List.of();
    private final JComboBox<String> collegeCombo = new JComboBox<>();
    private final JComboBox<String> majorCombo = new JComboBox<>();
    private final JComboBox<String> classCombo = new JComboBox<>();

    private Runnable onChange = () -> {};
    private boolean updating = false;

    public ScopeFilterBar(Services services) {
        this(services.studentService()::getAll);
    }

    public ScopeFilterBar(Supplier<List<Student>> studentReader) {
        this.studentReader = studentReader;
        collegeCombo.setName("scopeCollege");majorCombo.setName("scopeMajor");classCombo.setName("scopeClass");
        setLayout(new FlowLayout(FlowLayout.LEFT, 6, 4));
        setBackground(UiTheme.BACKGROUND);
        add(new JLabel("学院："));
        add(collegeCombo);
        add(new JLabel("专业："));
        add(majorCombo);
        add(new JLabel("班级："));
        add(classCombo);

        collegeCombo.addActionListener(e -> { if (!updating) updateChildren(true); });
        majorCombo.addActionListener(e -> { if (!updating) updateChildren(false); });
        classCombo.addActionListener(e -> { if (!updating) onChange.run(); });
        reloadAll();
    }

    /** 选择变化时回调（用于刷新表格） */
    public void setOnChange(Runnable r) {
        this.onChange = r == null ? () -> {} : r;
    }

    /** 重新加载选项（外部数据变化后调用，如新增学生） */
    public void reloadAll() {
        loader.load(this, () -> List.copyOf(studentReader.get()), loaded -> {
            students = loaded;
            updating = true;
            try { reloadColleges(); reloadMajors(); reloadClasses(); }
            finally { updating = false; }
            onChange.run();
        });
    }

    private void updateChildren(boolean includeMajors) {
        updating=true;
        try { if (includeMajors) reloadMajors();reloadClasses(); }
        finally { updating=false; }
        onChange.run();
    }

    /** Reset the actual group selections, rather than reloading and preserving them. */
    public void reset() {
        updating=true;
        try {
            collegeCombo.setSelectedItem(ALL);reloadMajors();majorCombo.setSelectedItem(ALL);
            reloadClasses();classCombo.setSelectedItem(ALL);
        } finally { updating=false; }
        onChange.run();
    }

    public String selectedCollege() { return val(collegeCombo); }
    public String selectedMajor() { return val(majorCombo); }
    public String selectedClass() { return val(classCombo); }

    private void reloadColleges() {
        String prev = (String) collegeCombo.getSelectedItem();
        collegeCombo.removeAllItems();
        collegeCombo.addItem(ALL);
        for (String c : students.stream().map(Student::getCollege).filter(v -> v != null && !v.isEmpty()).distinct().sorted().toList()) {
            collegeCombo.addItem(c);
        }
        if (prev != null && contains(collegeCombo,prev)) {
            collegeCombo.setSelectedItem(prev);
        }
    }

    private void reloadMajors() {
        String prev = (String) majorCombo.getSelectedItem();
        majorCombo.removeAllItems();
        majorCombo.addItem(ALL);
        for (String m : students.stream()
                .filter(s -> selectedCollege().isEmpty() || selectedCollege().equals(s.getCollege()))
                .map(Student::getMajor).filter(v -> v != null && !v.isEmpty()).distinct().sorted().toList()) {
            majorCombo.addItem(m);
        }
        if (prev != null && contains(majorCombo,prev)) {
            majorCombo.setSelectedItem(prev);
        }
    }

    private void reloadClasses() {
        String prev = (String) classCombo.getSelectedItem();
        classCombo.removeAllItems();
        classCombo.addItem(ALL);
        for (String c : students.stream()
                .filter(s -> selectedCollege().isEmpty() || selectedCollege().equals(s.getCollege()))
                .filter(s -> selectedMajor().isEmpty() || selectedMajor().equals(s.getMajor()))
                .map(Student::getClassName).filter(v -> v != null && !v.isEmpty()).distinct().sorted().toList()) {
            classCombo.addItem(c);
        }
        if (prev != null && contains(classCombo,prev)) {
            classCombo.setSelectedItem(prev);
        }
    }

    private String val(JComboBox<String> c) {
        Object s = c.getSelectedItem();
        return s == null || ALL.equals(s) ? "" : s.toString();
    }
    private static boolean contains(JComboBox<String> combo,String value) {
        for (int i=0;i<combo.getItemCount();i++) if (value.equals(combo.getItemAt(i))) return true;
        return false;
    }
}
