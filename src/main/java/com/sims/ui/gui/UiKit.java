package com.sims.ui.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

/**
 * 界面小工具：统一表格、按钮、滚动面板样式。
 */
public final class UiKit {

    private UiKit() {
    }

    /** 创建不可编辑的表格模型 */
    public static DefaultTableModel tableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(UiTheme.FONT_BASE);
        table.setRowHeight(28);
        table.getTableHeader().setFont(UiTheme.FONT_BOLD);
        table.getTableHeader().setBackground(new Color(0xE8, 0xEE, 0xF7));
        table.getTableHeader().setForeground(UiTheme.TEXT);
        table.setSelectionBackground(UiTheme.PRIMARY);
        table.setSelectionForeground(Color.WHITE);
        table.setFillsViewportHeight(true);
        table.setShowGrid(true);
        table.setGridColor(UiTheme.GRID);
        return table;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(UiTheme.GRID));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    /** 主题按钮 */
    public static JButton button(String text) {
        return button(text, UiTheme.PRIMARY);
    }

    public static JButton button(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(UiTheme.FONT_BASE);
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setMargin(new Insets(6, 14, 6, 14));
        return b;
    }

    /** 次要（描边）按钮 */
    public static JButton ghostButton(String text) {
        JButton b = new JButton(text);
        b.setFont(UiTheme.FONT_BASE);
        b.setBackground(Color.WHITE);
        b.setForeground(UiTheme.PRIMARY);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(UiTheme.PRIMARY));
        b.setMargin(new Insets(6, 14, 6, 14));
        return b;
    }

    /** 面板统一背景与边距 */
    public static void stylePanel(JComponent c) {
        c.setBackground(UiTheme.BACKGROUND);
        c.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
    }

    public static JScrollPane box(JComponent content) {
        JScrollPane sp = new JScrollPane(content);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static FlowLayout flowLeft() {
        FlowLayout fl = new FlowLayout(FlowLayout.LEFT, 8, 4);
        return fl;
    }
}
