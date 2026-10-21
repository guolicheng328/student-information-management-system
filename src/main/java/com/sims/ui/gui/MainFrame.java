package com.sims.ui.gui;

import com.sims.service.Services;
import com.sims.ui.gui.panel.CoursePanel;
import com.sims.ui.gui.panel.EnrollmentPanel;
import com.sims.ui.gui.panel.GradePanel;
import com.sims.ui.gui.panel.StudentPanel;
import com.sims.ui.gui.panel.*;

import javax.swing.*;
import java.awt.*;

/**
 * Four existing business views in a sidebar shell. Services remain independent of presentation.
 */
public class MainFrame extends JFrame {

    private final CardLayout pages = new CardLayout();
    private final JPanel workspace = new JPanel(pages);
    private final JLabel breadcrumb = new JLabel();
    private final JLabel heading = new JLabel();
    private final JLabel description = new JLabel();
    private final JToggleButton[] navigation = new JToggleButton[8];
    private final Runnable[] refreshViews=new Runnable[8];
    private final java.util.List<java.util.function.Supplier<JPanel>> factories;
    private static final String[] TITLES = {"学生管理", "成绩管理", "课程管理", "学生课程", "奖惩信息", "班级概览", "仪表盘", "报表与导出"};
    private static final String[] DESCRIPTIONS = {
        "维护学生档案，查询基本信息与删除记录。",
        "查看课程成绩、绩点与学期变化，管理成绩录入。",
        "查询课程安排，维护课程信息与学分。",
        "管理学生选课，查看已修学分与修读进度。",
        "维护处分、奖学金和竞赛获奖，支持按院系和学年筛选。",
        "维护班级联系信息，查看学生名单。",
        "汇总学生、课程和成绩，查看学业统计。",
        "查看分组统计与成绩单，导出业务数据。"
    };

    public MainFrame(Services services) {
        setTitle("学生信息管理系统 Student Information Management System");
        setIconImages(AppIcon.images());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 780));
        setSize(1380, 860);
        setLocationRelativeTo(null);
        factories=java.util.List.of(
            (java.util.function.Supplier<JPanel>)() -> new StudentPanel(services),
            (java.util.function.Supplier<JPanel>)() -> new GradePanel(services),
            (java.util.function.Supplier<JPanel>)() -> new CoursePanel(services),
            (java.util.function.Supplier<JPanel>)() -> new EnrollmentPanel(services),
            (java.util.function.Supplier<JPanel>)() -> new RewardPunishmentPanel(services),
            (java.util.function.Supplier<JPanel>)() -> new ClassOverviewPanel(services),
            (java.util.function.Supplier<JPanel>)() -> new DashboardPanel(services),
            (java.util.function.Supplier<JPanel>)() -> new ReportPanel(services));
        workspace.setOpaque(false);

        JPanel shell = new JPanel(new BorderLayout());
        shell.add(buildSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UiTheme.BACKGROUND);
        main.add(buildHeader(services), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(0, 22));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(25, 28, 24, 28));
        JPanel title = new JPanel(new BorderLayout(0, 7));
        title.setOpaque(false);
        heading.setFont(UiTheme.FONT_TITLE);
        description.setForeground(UiTheme.MUTED);
        title.add(heading, BorderLayout.NORTH);
        title.add(description, BorderLayout.SOUTH);
        body.add(title, BorderLayout.NORTH);
        body.add(workspace, BorderLayout.CENTER);
        main.add(body, BorderLayout.CENTER);
        shell.add(main, BorderLayout.CENTER);
        setContentPane(shell);
        selectPage(0);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UiTheme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(208, 0));
        JPanel brand = new JPanel(new BorderLayout(0, 6));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(29, 24, 29, 12));
        JLabel name = new JLabel("学生信息管理");
        name.setForeground(Color.WHITE);
        name.setFont(UiTheme.FONT_TITLE.deriveFont(19f));
        JLabel caption = new JLabel("STUDENT RECORDS");
        caption.setFont(UiTheme.FONT_SMALL.deriveFont(10f));
        caption.setForeground(UiTheme.SIDEBAR_MUTED);
        brand.add(name, BorderLayout.NORTH); brand.add(caption, BorderLayout.SOUTH);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));
        JLabel group = new JLabel("教务管理");
        group.setForeground(UiTheme.SIDEBAR_MUTED);
        group.setFont(UiTheme.FONT_SMALL);
        group.setBorder(BorderFactory.createEmptyBorder(0, 13, 16, 0));
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(group);
        ButtonGroup choices = new ButtonGroup();
        for (int i = 0; i < TITLES.length; i++) {
            int index = i;
            JToggleButton item = new JToggleButton(TITLES[i], new NavIcon(i));
            item.setName("nav-" + i);
            item.setHorizontalAlignment(SwingConstants.LEFT);
            item.setIconTextGap(15);
            item.setForeground(new Color(0xCFD8E6));
            item.setFont(UiTheme.FONT_BASE.deriveFont(14f));
            item.putClientProperty("FlatLaf.style", "arc: 8; borderWidth: 0; background: #17273F; "
                    + "selectedBackground: #294B79; selectedForeground: #FFFFFF; "
                    + "hoverBackground: #223954; focusedBackground: #223954; margin: 10,14,10,14");
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 47));
            item.setPreferredSize(new Dimension(184, 47));
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            item.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            item.addActionListener(e -> selectPage(index));
            choices.add(item); navigation[i] = item;
            menu.add(item); menu.add(Box.createVerticalStrut(8));
        }
        JScrollPane menuScroll=new JScrollPane(menu);
        menuScroll.setBorder(null);menuScroll.setOpaque(false);menuScroll.getViewport().setOpaque(false);
        menuScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sidebar.add(menuScroll, BorderLayout.CENTER);
        JLabel note = new JLabel("<html>学生档案 · 课程与成绩<br><br>更改即时保存</html>");
        note.setForeground(UiTheme.SIDEBAR_MUTED);
        note.setFont(UiTheme.FONT_SMALL);
        note.setBorder(BorderFactory.createEmptyBorder(20, 24, 28, 16));
        sidebar.add(note, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildHeader(Services services) {
        JPanel header = new JPanel(new BorderLayout());
        header.setPreferredSize(new Dimension(0, 64));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.GRID),
                BorderFactory.createEmptyBorder(0, 28, 0, 28)));
        breadcrumb.setFont(UiTheme.FONT_SMALL);
        breadcrumb.setForeground(UiTheme.MUTED);
        header.add(breadcrumb, BorderLayout.WEST);
        JLabel status = new JLabel("●  数据已连接");
        status.setForeground(UiTheme.GREEN);
        status.setFont(UiTheme.FONT_SMALL);
        status.setToolTipText(services.storageDescription());
        header.add(status, BorderLayout.EAST);
        return header;
    }

    /** One navigation entry point, also used by the actual Swing preview harness. */
    public void selectPage(int index) {
        if (index < 0 || index >= TITLES.length) throw new IllegalArgumentException("Unknown page");
        if (refreshViews[index]==null) {
            JPanel panel=factories.get(index).get();workspace.add(panel,Integer.toString(index));
            refreshViews[index]=() -> {
                if (panel instanceof StudentPanel v) v.refreshView();
                else if (panel instanceof GradePanel v) v.refreshView();
                else if (panel instanceof CoursePanel v) v.refreshView();
                else if (panel instanceof EnrollmentPanel v) v.refreshView();
                else if (panel instanceof RewardPunishmentPanel v) v.refreshView();
                else if (panel instanceof ClassOverviewPanel v) v.refreshView();
                else if (panel instanceof DashboardPanel v) v.refreshView();
                else if (panel instanceof ReportPanel v) v.refreshView();
            };
        } else refreshViews[index].run();
        pages.show(workspace, Integer.toString(index));
        navigation[index].setSelected(true);
        breadcrumb.setText("教务管理    /    " + TITLES[index]);
        heading.setText(TITLES[index]);
        description.setText(DESCRIPTIONS[index]);
    }
}
