package com.sims.ui.gui.panel;

import com.sims.model.GroupStats;
import com.sims.service.Services;
import com.sims.ui.gui.UiKit;
import com.sims.ui.gui.UiTheme;
import com.sims.ui.gui.chart.BarChartPanel;
import com.sims.ui.gui.chart.ChartKit;
import com.sims.ui.gui.chart.LineChartPanel;
import com.sims.ui.gui.chart.PieChartPanel;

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

/**
 * 仪表盘：系统总览指标（人数/课程/成绩/平均GPA/平均分/学分完成率）+ 多图表
 * （成绩分布直方图、及格率饼图、专业/班级/学院对比、学期均分走势）。
 */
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
        JLabel title = new JLabel("系统总览 Dashboard");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT);
        bar.add(title);
        JButton refresh = UiKit.ghostButton("刷新");
        refresh.addActionListener(e -> refresh());
        bar.add(refresh);
        return bar;
    }

    private JPanel buildCards() {
        JPanel cards = new JPanel(new GridLayout(1, 6, 10, 10));
        cards.setBackground(UiTheme.BACKGROUND);
        cards.add(card("学生总数", cardStudents, UiTheme.PRIMARY));
        cards.add(card("课程总数", cardCourses, UiTheme.PRIMARY_DARK));
        cards.add(card("成绩条数", cardGrades, UiTheme.ACCENT));
        cards.add(card("平均 GPA", cardGpa, UiTheme.GREEN));
        cards.add(card("平均分", cardScore, UiTheme.PRIMARY));
        cards.add(card("学分完成率", cardCompletion, UiTheme.GREEN));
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

    // ============ 刷新 ============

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
            chartGrid.add(chartCard("成绩分布",ChartKit.bar("成绩分布",view.distribution(),UiTheme.PRIMARY)));
            chartGrid.add(chartCard("及格成绩占比",ChartKit.pie("及格成绩占比",view.passFail())));
            chartGrid.add(chartCard("各专业平均分",bar("各专业平均分",scoreMap(view.majors()),"平均分",UiTheme.PRIMARY)));
            chartGrid.add(chartCard("各专业平均 GPA",bar("各专业平均 GPA",gpaMap(view.majors()),"GPA",UiTheme.GREEN)));
            chartGrid.add(chartCard("各班级平均分",bar("各班级平均分",scoreMap(view.classes()),"平均分",UiTheme.ACCENT)));
            chartGrid.add(chartCard("各学院平均分",bar("各学院平均分",scoreMap(view.colleges()),"平均分",UiTheme.PRIMARY_DARK)));
            chartGrid.add(chartCard("学期均分走势",new LineChartPanel("学期均分走势",new ArrayList<>(view.trend().keySet()),new ArrayList<>(view.trend().values()))));
            chartGrid.add(chartCard("学生性别分布",ChartKit.pie("学生性别分布",view.genders())));
            chartGrid.add(chartCard("奖惩类型分布",ChartKit.pie("奖惩类型分布",view.rewards())));
            chartGrid.add(chartCard("各班级学生人数",ChartKit.bar("各班级学生人数",view.sizes(),UiTheme.PRIMARY)));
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

    private JComponent histogram() {
        Map<String, Integer> dist = services.reportService().scoreDistribution();
        List<String> cats = new ArrayList<>(dist.keySet());
        List<Double> vals = new ArrayList<>();
        for (String c : cats) {
            vals.add(dist.get(c).doubleValue());
        }
        BarChartPanel chart = new BarChartPanel("成绩分数段分布", cats);
        chart.addSeries("人数", vals, UiTheme.ACCENT);
        return sized(chart);
    }

    private JComponent pie() {
        Map<String, Integer> pf = services.reportService().passFail();
        PieChartPanel chart = new PieChartPanel("及格率占比");
        chart.addSlice("及格", pf.getOrDefault("及格", 0), UiTheme.GREEN);
        chart.addSlice("不及格", pf.getOrDefault("不及格", 0), UiTheme.RED);
        return sized(chart);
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

    private JComponent trend() {
        Map<String, Double> data = services.gradeService().averageBySemester(null);
        LineChartPanel chart = new LineChartPanel("全体学生各学期平均分",
                new ArrayList<>(data.keySet()), new ArrayList<>(data.values()));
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
