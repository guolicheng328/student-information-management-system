package com.sims.ui.gui.chart;

import com.sims.ui.gui.UiTheme;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 图表工具：把「名称 → 数值」的统计数据直接转成柱状图 / 饼图，并弹窗展示多个图表。
 * 供各模块「图表」按钮复用，避免重复代码。
 */
public final class ChartKit {

    private ChartKit() {
    }

    /** 柱状图（单系列，数值为数量） */
    public static BarChartPanel bar(String title, Map<String, ? extends Number> data, Color color) {
        List<String> cats = new ArrayList<>(data.keySet());
        List<Double> vals = new ArrayList<>();
        for (String c : cats) {
            vals.add(data.get(c).doubleValue());
        }
        BarChartPanel p = new BarChartPanel(title, cats);
        p.addSeries("数量", vals, color);
        p.setPreferredSize(new Dimension(460, 320));
        return p;
    }

    /** 饼图（占比） */
    public static PieChartPanel pie(String title, Map<String, ? extends Number> data) {
        PieChartPanel p = new PieChartPanel(title);
        for (Map.Entry<String, ? extends Number> e : data.entrySet()) {
            p.addSlice(e.getKey(), e.getValue().doubleValue());
        }
        p.setPreferredSize(new Dimension(460, 320));
        return p;
    }

    /** 弹窗展示一个或多个图表（2 列网格） */
    public static void showDialog(Component parent, String title, JComponent... charts) {
        JPanel grid = new JPanel(new GridLayout(0, Math.min(charts.length, 2), 16, 16));
        grid.setBackground(Color.WHITE);
        for (JComponent c : charts) {
            grid.add(c);
        }
        JDialog dialog = new JDialog((JFrame) null, title, true);
        dialog.setContentPane(new JScrollPane(grid));
        dialog.setSize(1040, 620);
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}
