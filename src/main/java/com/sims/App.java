package com.sims;

import com.sims.service.DataInitializer;
import com.sims.service.Services;
import com.sims.ui.cui.ConsoleApp;
import com.sims.ui.gui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Locale;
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
