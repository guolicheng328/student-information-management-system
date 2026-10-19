package com.sims;

import com.sims.service.DataInitializer;
import com.sims.service.Services;
import com.sims.ui.cui.ConsoleApp;
import com.sims.ui.gui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Locale;

/**
 * 程序入口。
 * <p>
 * 用法：
 * <pre>
 *   java -jar student-information-system-1.0.0.jar          # 启动 GUI（默认）
 *   java -jar student-information-system-1.0.0.jar cui      # 启动 CUI 控制台（Project 1 的 1.3 实现）
 *   mvn exec:java                                           # Maven 方式启动 GUI
 *   mvn exec:java -Dexec.args="cui"                        # Maven 方式启动 CUI
 * </pre>
 * 首次运行自动写入演示数据，后续数据持久化于运行目录 data/ 下。
 */
public class App {

    public static void main(String[] args) {
        Locale.setDefault(Locale.CHINA);
        Services services = Services.get();
        DataInitializer.seedIfEmpty(services);

        boolean cui = args.length > 0 && "cui".equalsIgnoreCase(args[0]);
        if (cui) {
            new ConsoleApp(services).run();
        } else {
            launchGui(services);
        }
    }

    private static void launchGui(Services services) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // 保留默认外观
        }
        SwingUtilities.invokeLater(() -> new MainFrame(services).setVisible(true));
    }
}
