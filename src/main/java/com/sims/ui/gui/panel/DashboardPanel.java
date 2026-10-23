package com.sims.ui.gui.panel;

import com.sims.model.GroupStats;
import com.sims.service.Services;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;
import com.sims.ui.gui.chart.BarChartPanel;
import com.sims.ui.gui.chart.ChartKit;
import com.sims.ui.gui.chart.LineChartPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class DashboardPanel extends JPanel {

    private static final DecimalFormat FMT = new DecimalFormat("#.##");

    private final UiKit.Loader loader=new UiKit.Loader();
    private final Services services;

    private final JLabel cardStudents = value();
    private final JLabel cardCourses = value();
    private final JLabel cardGrades = value();
    private final JLabel cardGpa = value();
    private final JLabel cardScore = value();
    private final JLabel cardCompletion = value();

    private final JPanel chartGrid = new JPanel(new GridLayout(0, 2, 16, 16));

    public DashboardPanel(Services services) {
        this.services = services;
        setLayout(new BorderLayout());
        UiKit.stylePanel(this);
        add(buildTop(), BorderLayout.NORTH);

        chartGrid.setBackground(UiTheme.BACKGROUND);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBackground(UiTheme.BACKGROUND);
        center.add(buildCards());
        center.add(Box.createVerticalStrut(16));
        center.add(chartGrid);
        add(UiKit.box(center), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildTop() {
        JPanel bar = new JPanel(UiKit.flowLeft());
        bar.setBackground(UiTheme.BACKGROUND);
        JLabel title = new JLabel("System overview");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        bar.add(title);
        JButton refresh = UiKit.ghostButton("Refresh");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        return bar;
    }

    private JPanel buildCards() {
        JPanel cards = new JPanel(new GridLayout(1, 6, 10, 10));
        cards.setBackground(UiTheme.BACKGROUND);
        cards.add(card("Students", cardStudents, UiTheme.PRIMARY));
        cards.add(card("Courses", cardCourses, UiTheme.PRIMARY_DARK));
        cards.add(card("Grade records", cardGrades, UiTheme.ACCENT));
        cards.add(card("Average GPA", cardGpa, UiTheme.GREEN));
        cards.add(card("Average score", cardScore, UiTheme.PRIMARY));
        cards.add(card("Credit completion rate", cardCompletion, UiTheme.GREEN));
        return cards;
    }

    private JPanel card(String title, JLabel value, Color color) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel t = new JLabel(title);
        t.setFont(UiTheme.FONT_SMALL);
        t.setForeground(UiTheme.GRID.darker());
        value.setForeground(color);
        value.setAlignmentX(LEFT_ALIGNMENT);
        t.setAlignmentX(LEFT_ALIGNMENT);
        p.add(t);
        p.add(Box.createVerticalStrut(4));
        p.add(value);
        return p;
    }

    private static JLabel value() {
        JLabel l = new JLabel("0");
        l.setFont(new java.awt.Font(UiTheme.FONT_FAMILY, java.awt.Font.BOLD, 22));
        return l;
    }



    private record DashboardView(int students,int courses,int grades,double gpa,double score,double completion,
            Map<String,Integer> distribution,Map<String,Integer> passFail,List<GroupStats> majors,List<GroupStats> classes,
            List<GroupStats> colleges,Map<String,Double> trend,Map<String,Integer> genders,Map<String,Integer> rewards,Map<String,Integer> sizes) { }
    private void refresh() {
        loader.load(this,() -> services.transaction(() -> new DashboardView(services.reportService().studentCount(),services.reportService().courseCount(),services.reportService().gradeCount(),
                services.reportService().overallAverageGpa(),services.reportService().overallAverageScore(),services.reportService().overallCompletionRate(),
                services.reportService().scoreDistribution(),services.reportService().passFail(),services.reportService().statsByMajor(),services.reportService().statsByClass(),services.reportService().statsByCollege(),
                services.gradeService().averageBySemester(null),services.reportService().studentGenderDistribution(),services.reportService().rewardsByType(),services.reportService().studentsByClass())),view -> {
            cardStudents.setText(String.valueOf(view.students()));cardCourses.setText(String.valueOf(view.courses()));cardGrades.setText(String.valueOf(view.grades()));
            cardGpa.setText(FMT.format(view.gpa()));cardScore.setText(FMT.format(view.score()));cardCompletion.setText(FMT.format(view.completion()*100)+"%");
            chartGrid.removeAll();
            chartGrid.add(chartCard("Grade distribution",ChartKit.bar("Grade distribution",view.distribution(),UiTheme.PRIMARY)));
            chartGrid.add(chartCard("Pass rate",ChartKit.pie("Pass rate",view.passFail())));
            chartGrid.add(chartCard("Average score by major",bar("Average score by major",scoreMap(view.majors()),"Average score",UiTheme.PRIMARY)));
            chartGrid.add(chartCard("Average GPA by major",bar("Average GPA by major",gpaMap(view.majors()),"GPA",UiTheme.GREEN)));
            chartGrid.add(chartCard("Average score by class",bar("Average score by class",scoreMap(view.classes()),"Average score",UiTheme.ACCENT)));
            chartGrid.add(chartCard("Average score by college",bar("Average score by college",scoreMap(view.colleges()),"Average score",UiTheme.PRIMARY_DARK)));
            chartGrid.add(chartCard("Average score by semester",new LineChartPanel("Average score by semester",new ArrayList<>(view.trend().keySet()),new ArrayList<>(view.trend().values()))));
            chartGrid.add(chartCard("Gender distribution",ChartKit.pie("Gender distribution",view.genders())));
            chartGrid.add(chartCard("Award and discipline types",ChartKit.pie("Award and discipline types",view.rewards())));
            chartGrid.add(chartCard("Students by class",ChartKit.bar("Students by class",view.sizes(),UiTheme.PRIMARY)));
            chartGrid.revalidate();chartGrid.repaint();
        });
    }

    private JPanel chartCard(String title, JComponent chart) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(chart, BorderLayout.CENTER);
        return p;
    }

    private JComponent bar(String title, Map<String, Double> data, String series, Color color) {
        List<String> cats = new ArrayList<>(data.keySet());
        List<Double> vals = new ArrayList<>();
        for (String c : cats) {
            vals.add(data.get(c));
        }
        BarChartPanel chart = new BarChartPanel(title, cats);
        chart.addSeries(series, vals, color);
        return sized(chart);
    }

    private JComponent sized(JComponent chart) {
        chart.setPreferredSize(new Dimension(480, 300));
        return chart;
    }

    private static Map<String, Double> scoreMap(List<GroupStats> list) {
        Map<String, Double> m = new LinkedHashMap<>();
        for (GroupStats g : list) {
            m.put(g.getName(), g.getAverageScore());
        }
        return m;
    }

    private static Map<String, Double> gpaMap(List<GroupStats> list) {
        Map<String, Double> m = new LinkedHashMap<>();
        for (GroupStats g : list) {
            m.put(g.getName(), g.getAverageGpa());
        }
        return m;
    }
    public void refreshView() { refresh(); }
}
