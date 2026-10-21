package com.sims.ui.gui;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;

/** Shared, restrained light theme for the Swing views and dialogs. */
public final class UiTheme {
    public static final Color PRIMARY = new Color(0x2D63C8);
    public static final Color PRIMARY_DARK = new Color(0x214FA9);
    public static final Color BACKGROUND = new Color(0xF3F5F9);
    public static final Color PANEL_BG = Color.WHITE;
    public static final Color ACCENT = new Color(0xA36B1C);
    public static final Color GREEN = new Color(0x218564);
    public static final Color RED = new Color(0xC34242);
    public static final Color TEXT = new Color(0x24324A);
    public static final Color MUTED = new Color(0x778398);
    public static final Color GRID = new Color(0xE6EAF0);
    public static final Color SIDEBAR = new Color(0x17273F);
    public static final Color SIDEBAR_MUTED = new Color(0x9BAAC1);
    public static final Color SELECTION = new Color(0xEAF1FF);
    public static final String FONT_FAMILY = "Microsoft YaHei";
    public static final Font FONT_BASE = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);

    private UiTheme() { }

    /** Install before constructing any Swing components, including preview tools. */
    public static void install() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new FontUIResource(FONT_BASE));
        UIManager.put("Panel.background", PANEL_BG);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Component.accentColor", PRIMARY);
        UIManager.put("Component.focusColor", PRIMARY);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.minimumHeight", 34);
        UIManager.put("Button.arc", 8);
        UIManager.put("Button.margin", new Insets(7, 16, 7, 16));
        UIManager.put("TextField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("ComboBox.padding", new Insets(5, 10, 5, 10));
        UIManager.put("TableHeader.height", 42);
        UIManager.put("Table.selectionBackground", SELECTION);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("TableHeader.background", new Color(0xF7F9FC));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 10);
        UIManager.put("ProgressBar.arc", 8);
        UIManager.put("ProgressBar.foreground", PRIMARY);
        UIManager.put("ProgressBar.background", GRID);
        UIManager.put("TitlePane.unifiedBackground", true);
    }
}
