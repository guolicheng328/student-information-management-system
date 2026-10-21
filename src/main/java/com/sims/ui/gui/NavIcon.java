package com.sims.ui.gui;

import javax.swing.Icon;
import java.awt.*;

/** Small vector icons painted locally; no image assets or downloaded templates. */
final class NavIcon implements Icon {
    private final int kind;
    NavIcon(int kind) { this.kind = kind; }
    public int getIconWidth() { return 20; }
    public int getIconHeight() { return 20; }
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(component.getForeground());
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case 0 -> {
                g.drawOval(6, 2, 7, 7);
                g.drawArc(3, 11, 13, 12, 0, 180);
                g.drawArc(1, 4, 4, 6, 90, 180);
                g.drawArc(0, 12, 4, 8, 0, 90);
            }
            case 1 -> {
                g.drawRoundRect(3, 2, 14, 16, 2, 2);
                g.drawLine(7, 7, 13, 7); g.drawLine(7, 11, 13, 11);
                g.drawLine(7, 15, 10, 15);
            }
            case 2 -> {
                g.drawRoundRect(2, 3, 16, 14, 2, 2);
                g.drawLine(10, 3, 10, 17); g.drawLine(5, 7, 7, 7);
                g.drawLine(13, 7, 15, 7); g.drawLine(5, 11, 7, 11);
                g.drawLine(13, 11, 15, 11);
            }
            case 4 -> { g.drawOval(5,1,10,10);g.drawLine(7,11,5,19);g.drawLine(13,11,15,19);g.drawLine(5,19,10,16);g.drawLine(15,19,10,16); }
            case 5 -> { g.drawRect(2,3,16,14);g.drawLine(2,8,18,8);g.drawOval(5,10,3,3);g.drawLine(11,11,15,11);g.drawLine(11,14,15,14); }
            case 6 -> { g.drawRect(2,2,6,6);g.drawRect(12,2,6,6);g.drawRect(2,12,6,6);g.drawRect(12,12,6,6); }
            case 7 -> { g.drawRoundRect(4,1,12,18,2,2);g.drawLine(7,6,13,6);g.drawLine(7,10,13,10);g.drawLine(7,14,13,14); }
            default -> {
                g.drawRoundRect(2, 4, 16, 14, 2, 2);
                g.drawLine(2, 9, 18, 9); g.drawLine(6, 2, 6, 6);
                g.drawLine(14, 2, 14, 6); g.drawLine(6, 13, 9, 15);
                g.drawLine(9, 15, 14, 11);
            }
        }
        g.dispose();
    }
}
