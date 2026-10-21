package com.sims.ui.gui;

import java.awt.Color;
import java.awt.Font;

/**
 * 界面主题：统一颜色与字体，保证四个标签页风格一致。
 */
public final class UiTheme {

    public static final Color PRIMARY = new Color(0x2F, 0x6F, 0xED);
    public static final Color PRIMARY_DARK = new Color(0x1E, 0x50, 0xB5);
    public static final Color BACKGROUND = new Color(0xF5, 0xF7, 0xFA);
    public static final Color PANEL_BG = Color.WHITE;
    public static final Color ACCENT = new Color(0xFF, 0x7D, 0x00);
    public static final Color GREEN = new Color(0x2E, 0xB8, 0x72);
    public static final Color RED = new Color(0xE6, 0x49, 0x49);
    public static final Color TEXT = new Color(0x1F, 0x23, 0x2E);
    public static final Color GRID = new Color(0xDD, 0xE1, 0xE8);

    public static final String FONT_FAMILY = "Microsoft YaHei";
    public static final Font FONT_BASE = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);

    private UiTheme() {
    }
}
