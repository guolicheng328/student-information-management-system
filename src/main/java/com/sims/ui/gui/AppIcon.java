package com.sims.ui.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

/** Resolution-independent student-record badge, rendered locally without external assets. */
public final class AppIcon {
    private static final List<Image> IMAGES = List.of(
            render(16), render(20), render(24), render(32), render(48), render(64),
            render(128), render(256));

    private AppIcon() { }

    public static List<Image> images() {
        return IMAGES;
    }

    private static BufferedImage render(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.scale(size / 64.0, size / 64.0);
            g.setColor(UiTheme.PRIMARY);
            g.fill(new RoundRectangle2D.Double(2, 2, 60, 60, 15, 15));
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Double(12, 17, 40, 32, 5, 5));
            g.setColor(UiTheme.PRIMARY_DARK);
            g.fillOval(19, 24, 9, 9);
            g.fill(new RoundRectangle2D.Double(16, 35, 15, 8, 6, 6));
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(36, 27, 45, 27);
            g.drawLine(36, 34, 45, 34);
            g.drawLine(36, 41, 42, 41);
        } finally {
            g.dispose();
        }
        return image;
    }
}
