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


public final class ChartKit {

    private ChartKit() {
    }


    public static BarChartPanel bar(String title, Map<String, ? extends Number> data, Color color) {
        List<String> cats = new ArrayList<>(data.keySet());
        List<Double> vals = new ArrayList<>();
        for (String c : cats) {
            vals.add(data.get(c).doubleValue());
        }
        BarChartPanel p = new BarChartPanel(title, cats);
        p.addSeries("Count", vals, color);
        p.setPreferredSize(new Dimension(460, 320));
        return p;
    }


    public static PieChartPanel pie(String title, Map<String, ? extends Number> data) {
        PieChartPanel p = new PieChartPanel(title);
        for (Map.Entry<String, ? extends Number> e : data.entrySet()) {
            p.addSlice(e.getKey(), e.getValue().doubleValue());
        }
        p.setPreferredSize(new Dimension(460, 320));
        return p;
    }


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
