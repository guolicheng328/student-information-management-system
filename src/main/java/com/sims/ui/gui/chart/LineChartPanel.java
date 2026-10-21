package com.sims.ui.gui.chart;

import com.sims.ui.gui.UiTheme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * 变化折线图（纯 Swing 自绘）：展示各学期均分/绩点的变化趋势，
 * 附总体涨幅标注。
 */
public class LineChartPanel extends JPanel {

    private static final DecimalFormat FMT = new DecimalFormat("#.##");

    private final String title;
    private final List<String> categories = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();
    private String note = "";

    public LineChartPanel(String title, List<String> categories, List<Double> values) {
        this.title = title;
        this.categories.addAll(categories);
        this.values.addAll(values);
        setPreferredSize(new Dimension(780, 430));
        setBackground(Color.WHITE);
        setFont(UiTheme.FONT_BASE);
    }

    /** 附加说明（如涨幅） */
    public void setNote(String note) {
        this.note = note;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int padLeft = 60;
        int padRight = 30;
        int padTop = 60;
        int padBottom = 62;
        int chartW = getWidth() - padLeft - padRight;
        int chartH = getHeight() - padTop - padBottom;

        g2.setFont(UiTheme.FONT_TITLE.deriveFont(17f));
        g2.setColor(UiTheme.TEXT);
        FontMetrics fmTitle = g2.getFontMetrics();
        g2.drawString(title, (getWidth() - fmTitle.stringWidth(title)) / 2, 30);

        if (categories.isEmpty() || values.isEmpty()) {
            return;
        }

        double max = values.stream().max(Double::compareTo).orElse(0.0);
        double min = values.stream().min(Double::compareTo).orElse(0.0);
        double span = max - min;
        double pad = Math.max(span * 0.25, 1.0);
        double top = max + pad;
        double bottom = Math.max(min - pad, 0);

        // 网格线
        g2.setFont(UiTheme.FONT_SMALL);
        int gridLines = 5;
        for (int i = 0; i <= gridLines; i++) {
            double v = bottom + (top - bottom) * i / gridLines;
            int y = padTop + chartH - (int) (chartH * i / (double) gridLines);
            g2.setColor(UiTheme.GRID);
            g2.drawLine(padLeft, y, padLeft + chartW, y);
            g2.setColor(UiTheme.TEXT);
            g2.drawString(FMT.format(v), 14, y + 4);
        }

        int n = values.size();
        int[] xs = new int[n];
        int[] ys = new int[n];
        double step = chartW / (double) (n - 1 > 0 ? n - 1 : 1);
        for (int i = 0; i < n; i++) {
            xs[i] = padLeft + (int) (i * step);
            ys[i] = padTop + chartH - (int) (chartH * (values.get(i) - bottom) / (top - bottom));
        }

        // 面积填充
        g2.setPaint(new java.awt.GradientPaint(0, padTop, new Color(47, 111, 237, 60), 0, padTop + chartH, new Color(47, 111, 237, 10)));
        java.awt.geom.Path2D area = new java.awt.geom.Path2D.Double();
        area.moveTo(xs[0], padTop + chartH);
        for (int i = 0; i < n; i++) {
            area.lineTo(xs[i], ys[i]);
        }
        area.lineTo(xs[n - 1], padTop + chartH);
        area.closePath();
        g2.fill(area);

        // 折线
        g2.setColor(UiTheme.PRIMARY);
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < n - 1; i++) {
            g2.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }

        // 数据点与数值
        g2.setFont(UiTheme.FONT_BOLD);
        for (int i = 0; i < n; i++) {
            g2.setColor(UiTheme.PRIMARY_DARK);
            g2.fillOval(xs[i] - 4, ys[i] - 4, 8, 8);
            g2.setColor(UiTheme.TEXT);
            String label = FMT.format(values.get(i));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, xs[i] - fm.stringWidth(label) / 2, ys[i] - 10);
            // X 轴类别
            g2.setFont(UiTheme.FONT_SMALL);
            String cat = categories.get(i);
            FontMetrics fmc = g2.getFontMetrics();
            g2.drawString(cat, xs[i] - fmc.stringWidth(cat) / 2, padTop + chartH + 24);
            g2.setFont(UiTheme.FONT_BOLD);
        }

        // 坐标轴
        g2.setColor(UiTheme.TEXT);
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawLine(padLeft, padTop, padLeft, padTop + chartH);
        g2.drawLine(padLeft, padTop + chartH, padLeft + chartW, padTop + chartH);

        // 附注（涨幅）
        if (!note.isEmpty()) {
            g2.setFont(UiTheme.FONT_BOLD);
            g2.setColor(UiTheme.GREEN);
            g2.drawString(note, padLeft, getHeight() - 16);
        }
    }
}
