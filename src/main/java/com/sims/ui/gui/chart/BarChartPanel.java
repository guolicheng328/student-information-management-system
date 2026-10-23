package com.sims.ui.gui.chart;

import com.sims.ui.gui.UiTheme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;


public class BarChartPanel extends JPanel {

    private static final DecimalFormat FMT = new DecimalFormat("#.#");
    private static final Color[] SERIES_COLORS = {UiTheme.PRIMARY, UiTheme.ACCENT, UiTheme.GREEN};

    private final String title;
    private final List<String> categories = new ArrayList<>();
    private final List<String> seriesNames = new ArrayList<>();
    private final List<List<Double>> seriesValues = new ArrayList<>();
    private final List<Color> seriesColors = new ArrayList<>();

    public BarChartPanel(String title, List<String> categories) {
        this.title = title;
        this.categories.addAll(categories);
        setPreferredSize(new Dimension(780, 430));
        setBackground(Color.WHITE);
        setFont(UiTheme.FONT_BASE);
    }


    public void addSeries(String name, List<Double> values, Color color) {
        seriesNames.add(name);
        seriesValues.add(new ArrayList<>(values));
        seriesColors.add(color);
    }

    public void addSeries(String name, List<Double> values) {
        addSeries(name, values, SERIES_COLORS[seriesNames.size() % SERIES_COLORS.length]);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int padLeft = 60;
        int padRight = 24;
        int padTop = 56;
        int padBottom = 56;
        int chartW = getWidth() - padLeft - padRight;
        int chartH = getHeight() - padTop - padBottom;


        g2.setFont(UiTheme.FONT_TITLE.deriveFont(17f));
        g2.setColor(UiTheme.TEXT);
        FontMetrics fmTitle = g2.getFontMetrics();
        g2.drawString(title, (getWidth() - fmTitle.stringWidth(title)) / 2, 30);

        if (categories.isEmpty() || seriesValues.isEmpty()) {
            return;
        }


        double max = 0;
        for (List<Double> s : seriesValues) {
            for (double v : s) {
                max = Math.max(max, v);
            }
        }
        double niceMax = niceCeil(max);


        g2.setFont(UiTheme.FONT_SMALL);
        g2.setColor(UiTheme.GRID);
        int gridLines = 5;
        for (int i = 0; i <= gridLines; i++) {
            double v = niceMax * i / gridLines;
            int y = padTop + chartH - (int) (chartH * i / (double) gridLines);
            g2.setColor(UiTheme.GRID);
            g2.drawLine(padLeft, y, padLeft + chartW, y);
            g2.setColor(UiTheme.TEXT);
            g2.drawString(FMT.format(v), 14, y + 4);
        }


        int groupCount = categories.size();
        int seriesCount = seriesValues.size();
        double groupW = chartW / (double) groupCount;
        double barW = Math.min(46, groupW / (seriesCount + 0.8));
        double groupGap = (groupW - barW * seriesCount) / 2;

        for (int ci = 0; ci < groupCount; ci++) {
            int x0 = padLeft + (int) (ci * groupW + groupGap);
            for (int si = 0; si < seriesCount; si++) {
                double value = si < seriesValues.size() && ci < seriesValues.get(si).size()
                        ? seriesValues.get(si).get(ci) : 0;
                int barH = (int) (chartH * value / niceMax);
                int bx = x0 + (int) (si * barW);
                int by = padTop + chartH - barH;

                Color c = seriesColors.get(si);
                g2.setPaint(new GradientPaint(bx, by, c, bx, padTop + chartH, c.darker()));
                g2.fillRoundRect(bx, by, (int) barW, Math.max(barH, 1), 6, 6);


                g2.setColor(UiTheme.TEXT);
                g2.setFont(UiTheme.FONT_SMALL);
                String label = FMT.format(value);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(label, bx + (int) (barW - fm.stringWidth(label)) / 2, by - 6);
            }

            g2.setColor(UiTheme.TEXT);
            String cat = categories.get(ci);
            FontMetrics fm = g2.getFontMetrics();
            int cx = padLeft + (int) (ci * groupW + groupW / 2) - fm.stringWidth(cat) / 2;
            g2.drawString(cat, cx, padTop + chartH + 22);
        }


        g2.setColor(UiTheme.TEXT);
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawLine(padLeft, padTop, padLeft, padTop + chartH);
        g2.drawLine(padLeft, padTop + chartH, padLeft + chartW, padTop + chartH);


        if (seriesNames.size() > 1) {
            int lx = padLeft;
            int ly = getHeight() - 24;
            g2.setFont(UiTheme.FONT_SMALL);
            for (int si = 0; si < seriesNames.size(); si++) {
                g2.setColor(seriesColors.get(si));
                g2.fillRect(lx, ly - 10, 16, 16);
                g2.setColor(UiTheme.TEXT);
                g2.drawString(seriesNames.get(si), lx + 22, ly);
                lx += 22 + g2.getFontMetrics().stringWidth(seriesNames.get(si)) + 30;
            }
        }
    }


    private static double niceCeil(double max) {
        if (max <= 0) {
            return 10;
        }
        double exp = Math.floor(Math.log10(max));
        double base = Math.pow(10, exp);
        double ratio = max / base;
        double nice;
        if (ratio <= 1) nice = 1;
        else if (ratio <= 2) nice = 2;
        else if (ratio <= 5) nice = 5;
        else nice = 10;
        return nice * base;
    }
}
