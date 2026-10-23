package com.sims.ui.gui.panel;

import com.sims.model.Course;
import com.sims.model.Grade;
import com.sims.model.GroupStats;
import com.sims.model.Student;
import com.sims.service.Services;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;
import com.sims.util.CsvExporter;
import com.sims.util.DataDir;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;


public class ReportPanel extends JPanel {

    private static final DecimalFormat FMT = new DecimalFormat("#.##");
    private static final String[] STAT_COLS = {"Group", "Students", "Grade records", "Average score", "Average GPA", "Pass rate (%)"};
    private static final int[] STAT_NUM = {1, 2, 3, 4, 5};
    private static final String[] TRAN_COLS = {"Semester", "Course ID", "Course name", "credits", "Category", "Grade", "Grade point", "Credit points"};
    private static final int[] TRAN_NUM = {3, 5, 6, 7};

    private final UiKit.Loader statsLoader=new UiKit.Loader(),transcriptLoader=new UiKit.Loader(),studentComboLoader=new UiKit.Loader();
    private final Services services;
    private final Supplier<List<Student>> studentReader;

    private final JComboBox<String> groupCombo = new JComboBox<>(new String[]{"By major", "By class", "By college"});
    private final DefaultTableModel statsModel = UiKit.tableModel(STAT_COLS, STAT_NUM);
    private final JTable statsTable = UiKit.table(statsModel);

    private final JComboBox<String> studentCombo = new JComboBox<>();
    private final JLabel transcriptSummary = new JLabel();
    private final DefaultTableModel transcriptModel = UiKit.tableModel(TRAN_COLS, TRAN_NUM);
    private final JTable transcriptTable = UiKit.table(transcriptModel);

    public ReportPanel(Services services) {
        this(services, services.studentService()::getAll);
    }

    ReportPanel(Services services, Supplier<List<Student>> studentReader) {
        this.services = services;
        this.studentReader = studentReader;
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);
        tabs.addTab("Statistics", buildStatsTab());
        tabs.addTab("Transcripts", buildTranscriptTab());
        tabs.addTab("Data export", buildExportTab());
        add(tabs, BorderLayout.CENTER);

        UiKit.renderNumbers(statsTable, STAT_NUM);
        UiKit.enableSort(statsTable);
        UiKit.renderNumbers(transcriptTable, TRAN_NUM);
        UiKit.enableSort(transcriptTable);
        reloadStudentCombo();
        refreshStats();
    }



    private JPanel buildStatsTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UiTheme.BACKGROUND);
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(UiKit.field("Group by:",groupCombo));
        JButton refresh = UiKit.button("Refresh");
        refresh.addActionListener(e -> refreshStats());
        bar.add(refresh);
        JButton export = UiKit.button("Export statistics CSV");
        export.addActionListener(e -> exportStats(export));
        bar.add(export);
        p.add(bar, BorderLayout.NORTH);
        p.add(UiKit.scroll(statsTable), BorderLayout.CENTER);
        return p;
    }

    private void refreshStats() {
        String selection=(String)groupCombo.getSelectedItem();statsModel.setRowCount(0);
        statsLoader.load(this,() -> "By class".equals(selection)?services.reportService().statsByClass():"By college".equals(selection)?services.reportService().statsByCollege():services.reportService().statsByMajor(),rows -> {
            statsModel.setRowCount(0);for (GroupStats g:rows) statsModel.addRow(new Object[]{g.getName(),(double)g.getStudentCount(),(double)g.getGradeCount(),g.getAverageScore(),g.getAverageGpa(),g.getPassRate()*100});
        });
    }

    private void exportStats(javax.swing.AbstractButton trigger) {
        com.sims.service.CsvExportService.Mode mode=UiKit.chooseCsvExportMode(this);if(mode==null)return;
        String dimension=(String)groupCombo.getSelectedItem();
        File out=new File(exportsDir(),"statistics_"+dimension.toLowerCase(java.util.Locale.ROOT).replace(' ','_')+".csv");
        if (!UiKit.confirmExportOverwrite(this,List.of(out))) return;
        UiKit.run(this,trigger,"Exporting...",() -> {
            List<GroupStats> list=services.transaction(() -> "By class".equals(dimension)?services.reportService().statsByClass():"By college".equals(dimension)?services.reportService().statsByCollege():services.reportService().statsByMajor());
            List<String[]> rows=new ArrayList<>();java.text.DecimalFormat format=new java.text.DecimalFormat("#.##");
            for (GroupStats g:list) rows.add(new String[]{g.getName(),String.valueOf(g.getStudentCount()),String.valueOf(g.getGradeCount()),format.format(g.getAverageScore()),format.format(g.getAverageGpa()),format.format(g.getPassRate()*100)});
            CsvExporter.write(out,STAT_COLS,rows,mode);return out;
        },file -> JOptionPane.showMessageDialog(this,"Exported to:\n"+file.getAbsolutePath(),"Export complete",JOptionPane.INFORMATION_MESSAGE));
    }



    private JPanel buildTranscriptTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(UiTheme.BACKGROUND);
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        bar.add(UiKit.field("Student:",studentCombo));
        JButton preview = UiKit.button("Preview transcript");
        preview.addActionListener(e -> refreshTranscript());
        bar.add(preview);
        JButton export = UiKit.button("Export transcript CSV");
        export.addActionListener(e -> exportTranscript(export));
        bar.add(export);
        p.add(bar, BorderLayout.NORTH);
        p.add(UiKit.scroll(transcriptTable), BorderLayout.CENTER);

        JPanel summary = new JPanel(UiKit.flowLeft());
        summary.setBackground(UiTheme.BACKGROUND);
        transcriptSummary.setFont(UiTheme.FONT_BOLD);
        transcriptSummary.setForeground(UiTheme.PRIMARY_DARK);
        summary.add(transcriptSummary);
        p.add(summary, BorderLayout.SOUTH);
        return p;
    }

    void reloadStudentCombo() {
        studentComboLoader.load(studentCombo, studentReader, students -> {
            String selectedId = selectedStudentId();
            studentCombo.removeAllItems();
            int selectedIndex = -1;
            for (Student s : students) {
                studentCombo.addItem(s.getId() + "  " + s.getName());
                if (s.getId().equals(selectedId)) selectedIndex = studentCombo.getItemCount() - 1;
            }
            if (selectedIndex >= 0) studentCombo.setSelectedIndex(selectedIndex);
        });
    }

    private String selectedStudentId() {
        Object sel = studentCombo.getSelectedItem();
        return sel == null ? "" : sel.toString().split("\\s+")[0];
    }

    private record TranscriptView(List<Object[]> rows,double gpa,double average,double credits) { }
    private void refreshTranscript() {
        String sid=selectedStudentId();transcriptModel.setRowCount(0);
        transcriptLoader.load(this,() -> services.transaction(() -> {
            List<Object[]> rows=new ArrayList<>();
            for (Grade g:services.gradeService().getByStudent(sid)) {
                Course c=services.courseService().findById(g.getCourseId()).orElse(null);double point=services.gradeService().toGradePoint(g.getScore());
                rows.add(new Object[]{g.getSemester(),g.getCourseId(),c==null?g.getCourseId():c.getCourseName(),c==null?0:c.getCredit(),c==null||c.getCategory()==null?"":c.getCategory().getLabel(),g.getScore(),point,c==null?0:point*c.getCredit()});
            }
            return new TranscriptView(rows,services.gradeService().gpa(sid),services.gradeService().averageScore(sid),services.gradeService().earnedCredits(sid));
        }),view -> {
            transcriptModel.setRowCount(0);view.rows().forEach(transcriptModel::addRow);
            transcriptSummary.setText("GPA:"+FMT.format(view.gpa())+"    Average score: "+FMT.format(view.average())+"    Earned credits: "+FMT.format(view.credits()));
        });
    }

    private void exportTranscript(javax.swing.AbstractButton trigger) {
        String sid=selectedStudentId();
        if (sid.isEmpty()) { JOptionPane.showMessageDialog(this,"Select a student first.");return; }
        com.sims.service.CsvExportService.Mode mode=UiKit.chooseCsvExportMode(this);if(mode==null)return;
        File directory=exportsDir();
        UiKit.run(this,trigger,"Loading...",() -> services.reportService().transcriptExportFile(sid,directory),
                target -> runExport(trigger,target,() -> services.reportService().exportTranscriptToFile(sid,target,mode)));
    }



    private JPanel buildExportTab() {
        JPanel p = new JPanel();
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.Y_AXIS));
        p.setBackground(UiTheme.BACKGROUND);
        p.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JLabel hint = new JLabel("Export database records as comma-separated UTF-8 CSV files for Excel or other tools.");
        hint.setFont(UiTheme.FONT_BASE);
        hint.setAlignmentX(LEFT_ALIGNMENT);
        p.add(hint);
        p.add(javax.swing.Box.createVerticalStrut(8));
        JLabel dir = new JLabel("Export directory: " + exportsDir().getAbsolutePath());
        dir.setFont(UiTheme.FONT_SMALL);
        dir.setForeground(UiTheme.GRID.darker());
        dir.setAlignmentX(LEFT_ALIGNMENT);
        p.add(dir);
        p.add(javax.swing.Box.createVerticalStrut(16));

        JButton all = UiKit.button("Export all data (students / courses / grades / enrollments / awards / classes)");
        all.setAlignmentX(LEFT_ALIGNMENT);
        all.addActionListener(e -> exportAll(all));
        p.add(all);
        p.add(javax.swing.Box.createVerticalStrut(10));

        JPanel row = new JPanel(UiKit.flowLeft());
        row.setBackground(UiTheme.BACKGROUND);
        row.setAlignmentX(LEFT_ALIGNMENT);
        JButton stu = UiKit.ghostButton("Export students");
        stu.addActionListener(e -> exportSingle(stu,"students_export.csv",services.reportService()::exportStudents));
        JButton cou = UiKit.ghostButton("Export courses");
        cou.addActionListener(e -> exportSingle(cou,"courses_export.csv",services.reportService()::exportCourses));
        JButton gra = UiKit.ghostButton("Export grades");
        gra.addActionListener(e -> exportSingle(gra,"grades_export.csv",services.reportService()::exportGrades));
        JButton enr = UiKit.ghostButton("Export enrollments");
        enr.addActionListener(e -> exportSingle(enr,"enrollments_export.csv",services.reportService()::exportEnrollments));
        row.add(stu);
        row.add(cou);
        row.add(gra);
        row.add(enr);
        p.add(row);
        return p;
    }

    private void exportAll(javax.swing.AbstractButton trigger) {
        com.sims.service.CsvExportService.Mode mode=UiKit.chooseCsvExportMode(this);if(mode==null)return;
        List<File> expected=List.of("students_export.csv","courses_export.csv","grades_export.csv","enrollments_export.csv","rewards_export.csv","classes_export.csv").stream().map(name -> new File(exportsDir(),name)).toList();
        if (!UiKit.confirmExportOverwrite(this,expected)) return;
        UiKit.run(this,trigger,"Exporting...",() -> services.reportService().exportAll(exportsDir(),mode),files ->
                JOptionPane.showMessageDialog(this,"Exported "+files.size()+" files:\n"+fileList(files),"Export complete",JOptionPane.INFORMATION_MESSAGE));
    }

    @FunctionalInterface
    private interface FileExporter { File write(File directory,com.sims.service.CsvExportService.Mode mode) throws IOException; }

    private void exportSingle(javax.swing.AbstractButton trigger,String filename,FileExporter exporter) {
        com.sims.service.CsvExportService.Mode mode=UiKit.chooseCsvExportMode(this);if(mode==null)return;
        File directory=exportsDir();
        runExport(trigger,new File(directory,filename),() -> exporter.write(directory,mode));
    }

    private void runExport(javax.swing.AbstractButton trigger,File target,java.util.concurrent.Callable<File> action) {
        if (!UiKit.confirmExportOverwrite(this,List.of(target))) return;
        UiKit.run(this,trigger,"Exporting...",action,file ->
                JOptionPane.showMessageDialog(this,"Exported to:\n"+file.getAbsolutePath(),"Export complete",JOptionPane.INFORMATION_MESSAGE));
    }

    private static String fileList(List<File> files) {
        StringBuilder sb = new StringBuilder();
        for (File f : files) {
            sb.append("· ").append(f.getName()).append('\n');
        }
        return sb.toString();
    }

    private static File exportsDir() {
        return new File(System.getProperty("sims.exports.dir","exports"));
    }
    public void refreshView() { reloadStudentCombo();refreshStats();refreshTranscript(); }
}
