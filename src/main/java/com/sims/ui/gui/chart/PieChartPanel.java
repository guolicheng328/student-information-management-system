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
 * 饼图（纯 Swing 自绘，无第三方依赖）：用于及格率、类别占比等比例展示。
 */
public class PieChartPanel extends JPanel {

    private static final DecimalFormat FMT = new DecimalFormat("#.##");
    private static final Color[] PALETTE = {
            UiTheme.PRIMARY, UiTheme.GREEN, UiTheme.ACCENT, UiTheme.RED,
            new Color(0x8B, 0x5C, 0xF6), new Color(0x2A, 0xB3, 0xC8)
    };

    private final String title;
    private final List<String> labels = new ArrayList<>();
    private final List<Double> values = new ArrayList<>();
    private final List<Color> colors = new ArrayList<>();

    public PieChartPanel(String title) {
        this.title = title;
        setPreferredSize(new Dimension(460, 320));
        setBackground(Color.WHITE);
        setFont(UiTheme.FONT_BASE);
    }

    public void addSlice(String label, double value) {
        addSlice(label, value, PALETTE[colors.size() % PALETTE.length]);
    }

    public void addSlice(String label, double value, Color color) {
        labels.add(label);
        values.add(value);
        colors.add(color);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setFont(UiTheme.FONT_TITLE.deriveFont(17f));
        g2.setColor(UiTheme.TEXT);
        FontMetrics fmTitle = g2.getFontMetrics();
        g2.drawString(title, (getWidth() - fmTitle.stringWidth(title)) / 2, 30);

        double total = 0;
        for (double v : values) {
            total += Math.max(v, 0);
        }

        int pieD = Math.min(getWidth(), getHeight()) - 170;
        pieD = Math.max(pieD, 80);
        int pieX = 30;
        int pieY = (getHeight() - pieD) / 2 + 12;

        if (total <= 0) {
            g2.setColor(UiTheme.GRID);
            g2.fillOval(pieX, pieY, pieD, pieD);
            g2.setColor(UiTheme.TEXT);
            g2.setFont(UiTheme.FONT_BASE);
            g2.drawString("暂无数据", pieX + pieD / 2 - 24, pieY + pieD / 2);
            return;
        }

        double start = -90.0; // 从 12 点方向开始
        for (int i = 0; i < values.size(); i++) {
            double v = Math.max(values.get(i), 0);
            double angle = v / total * 360.0;
            g2.setColor(colors.get(i));
            g2.fillArc(pieX, pieY, pieD, pieD, (int) Math.round(start), (int) Math.round(angle));
            start += angle;
        }

        // 分隔线
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2f));
        double start2 = -90.0;
        for (int i = 0; i < values.size(); i++) {
            double v = Math.max(values.get(i), 0);
            double angle = v / total * 360.0;
            if (v > 0 && i < values.size() - 1) {
                double mid = Math.toRadians(start2 + angle);
                int cx = pieX + pieD / 2;
                int cy = pieY + pieD / 2;
                int ex = cx + (int) (Math.cos(mid) * pieD / 2);
                int ey = cy + (int) (Math.sin(mid) * pieD / 2);
                g2.drawLine(cx, cy, ex, ey);
            }
            start2 += angle;
        }

        // 图例
        int lx = pieX + pieD + 26;
        int ly = 70;
        g2.setFont(UiTheme.FONT_BASE);
        for (int i = 0; i < labels.size(); i++) {
            g2.setColor(colors.get(i));
            g2.fillRect(lx, ly - 12, 14, 14);
            g2.setColor(UiTheme.TEXT);
            double pct = total > 0 ? values.get(i) / total * 100 : 0;
            g2.drawString(labels.get(i) + "  " + FMT.format(values.get(i)) + "（" + FMT.format(pct) + "%）",
                    lx + 20, ly);
            ly += 24;
        }
    }
}
