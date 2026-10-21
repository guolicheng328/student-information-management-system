package com.sims.ui.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.text.DecimalFormat;
import java.util.HashSet;
import java.util.Set;

/**
 * 界面小工具：统一表格、按钮、滚动面板样式；并提供“点击表头排序 + 数值列排序”的能力。
 */
public final class UiKit {

    private UiKit() {
    }

    /** 创建不可编辑的表格模型（所有列按字符串处理） */
    public static DefaultTableModel tableModel(String[] columns) {
        return tableModel(columns, new int[0]);
    }

    /**
     * 创建不可编辑的表格模型；numericColumns 指定的列以 {@link Double} 参与排序，
     * 从而让“点击表头排序”对数值列按数值而非字典序排序。
     */
    public static DefaultTableModel tableModel(String[] columns, int[] numericColumns) {
        Set<Integer> num = new HashSet<>();
        for (int c : numericColumns) {
            num.add(c);
        }
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return num.contains(columnIndex) ? Double.class : Object.class;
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

    /** 启用点击表头排序（数值列需配合 {@link #tableModel(String[], int[])} 使用） */
    public static void enableSort(JTable table) {
        table.setAutoCreateRowSorter(true);
    }

    /** 数值列右对齐渲染（#.##，如 5.0 → 5，3.41 → 3.41） */
    public static void renderNumbers(JTable table, int... columns) {
        final DecimalFormat fmt = new DecimalFormat("#.##");
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                if (value instanceof Number) {
                    setText(fmt.format(((Number) value).doubleValue()));
                }
                setHorizontalAlignment(SwingConstants.RIGHT);
                return c;
            }
        };
        for (int col : columns) {
            if (col >= 0 && col < table.getColumnCount()) {
                table.getColumnModel().getColumn(col).setCellRenderer(renderer);
            }
        }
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
        return new FlowLayout(FlowLayout.LEFT, 8, 4);
    }
}
