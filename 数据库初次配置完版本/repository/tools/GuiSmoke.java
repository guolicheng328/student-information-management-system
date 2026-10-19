package com.sims.tools;

import com.sims.dao.DaoFactory;
import com.sims.service.*;
import com.sims.ui.gui.MainFrame;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.file.*;

/** Renders the existing four tabs to images without showing a desktop window. */
public final class GuiSmoke {
    public static void main(String[] args) throws Exception {
        Path output=Path.of("target/gui-smoke"); Files.createDirectories(output);
        try (Services services=new Services(DaoFactory.derby(output.resolve("database")))) {
            DataInitializer.seedIfEmpty(services);
            SwingUtilities.invokeAndWait(()->{
                MainFrame frame=new MainFrame(services);
                try {
                    frame.addNotify(); frame.validate();
                    JTabbedPane tabs=(JTabbedPane)frame.getContentPane().getComponent(0);
                    if (tabs.getTabCount()!=4) throw new AssertionError("Expected four existing tabs");
                    for (int i=0;i<tabs.getTabCount();i++) {
                        tabs.setSelectedIndex(i); frame.validate();
                        Container content=frame.getContentPane();
                        BufferedImage image=new BufferedImage(content.getWidth(),content.getHeight(),BufferedImage.TYPE_INT_RGB);
                        Graphics2D graphics=image.createGraphics();
                        try { content.printAll(graphics); } finally { graphics.dispose(); }
                        try { ImageIO.write(image,"png",output.resolve("tab-"+i+".png").toFile()); }
                        catch (java.io.IOException ex) { throw new RuntimeException(ex); }
                    }
                    System.out.println("Rendered four existing GUI tabs with Derby services.");
                } finally { frame.dispose(); }
            });
        }
    }
}
