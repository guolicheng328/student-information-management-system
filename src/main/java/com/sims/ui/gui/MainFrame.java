package com.sims.ui.gui;

import com.sims.service.Services;
import com.sims.ui.gui.panel.ClassOverviewPanel;
import com.sims.ui.gui.panel.CoursePanel;
import com.sims.ui.gui.panel.DashboardPanel;
import com.sims.ui.gui.panel.EnrollmentPanel;
import com.sims.ui.gui.panel.GradePanel;
import com.sims.ui.gui.panel.ReportPanel;
import com.sims.ui.gui.panel.RewardPunishmentPanel;
import com.sims.ui.gui.panel.StudentPanel;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;

/**
 * 主窗口：以标签页组织四大功能模块（学生管理 / 成绩管理 / 课程管理 / 学生课程）。
 */
public class MainFrame extends JFrame {

    private final Services services;

    public MainFrame(Services services) {
        this.services = services;
        setTitle("学生信息管理系统 Student Information Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 720));
        setSize(1180, 780);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);
        tabs.addTab("仪表盘", new DashboardPanel(services));
        tabs.addTab("学生管理", new StudentPanel(services));
        tabs.addTab("成绩管理", new GradePanel(services));
        tabs.addTab("课程管理", new CoursePanel(services));
        tabs.addTab("学生课程", new EnrollmentPanel(services));
        tabs.addTab("奖惩信息", new RewardPunishmentPanel(services));
        tabs.addTab("班级概览", new ClassOverviewPanel(services));
        tabs.addTab("报表与导出", new ReportPanel(services));

        add(tabs, BorderLayout.CENTER);

        JLabel status = new JLabel("  COMP603/ENSE600 · 学生信息管理系统 · 数据存储：data/（CSV） · 报表导出：data/exports/");
        status.setFont(UiTheme.FONT_SMALL);
        status.setBackground(new java.awt.Color(0xE8, 0xEE, 0xF7));
        status.setOpaque(true);
        add(status, BorderLayout.SOUTH);
    }
}
