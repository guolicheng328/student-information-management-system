package com.sims;

import com.sims.dao.DaoFactory;
import com.sims.dao.jdbc.PersistenceException;
import com.sims.service.*;
import com.sims.ui.cui.ConsoleApp;
import com.sims.ui.gui.MainFrame;
import com.sims.ui.gui.UiTheme;
import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.*;

/** The existing GUI/CUI with explicit storage selection and safe initialization. */
public final class App {
    public static void main(String[] args) {
        Locale.setDefault(Locale.ENGLISH);
        String action=args.length==0?"gui":args[0].toLowerCase(Locale.ROOT);
        if (action.equals("help") || action.equals("--help")) { help(); return; }
        if (!Set.of("gui","cui","init","demo","migrate","preview").contains(action)) {
            System.err.println("Unknown command; use help"); System.exit(1); return;
        }
        if (args.length>((action.equals("migrate")||action.equals("preview"))?2:1)) {
            System.err.println("Wrong number of arguments; use help"); System.exit(1); return;
        }
        if (System.getProperty("sims.storage")==null) System.setProperty("sims.storage",action.equals("cui")?"file":"derby");
        Services services=null;
        try {
            services=Services.get();
            Services opened=services;
            Runtime.getRuntime().addShutdownHook(new Thread(()->{
                try { opened.close(); } catch (RuntimeException ex) { System.err.println("Database close failed: "+ex.getMessage()); }
            },"sims-database-close"));
            switch (action) {
                case "init" -> { System.out.println("Data storage is ready: "+services.storageDescription()); services.close(); }
                case "demo" -> { DataInitializer.seedIfEmpty(services); System.out.println("Demo data operation complete; existing data was left unchanged."); services.close(); }
                case "migrate" -> {
                    var counts=CsvImportService.importInto(DaoFactory.getInstance(),Path.of(args.length==2?args[1]:"sample-csv"));
                    System.out.println("CSV migration complete: "+counts); services.close();
                }
                case "cui" -> { new ConsoleApp(services).run(); services.close(); }
                case "preview" -> {
                    DaoFactory f=DaoFactory.getInstance();
                    if (f.studentDao().findAll().isEmpty() && f.courseDao().findAll().isEmpty() && f.gradeDao().findAll().isEmpty()
                            && f.enrollmentDao().findAll().isEmpty() && f.classInfoDao().findAll().isEmpty() && f.rewardPunishmentDao().findAll().isEmpty()
                            && f.deleteLogDao().findAll().isEmpty() && f.gradeChangeDao().findAll().isEmpty())
                        System.out.println("First preview migration: "+CsvImportService.importInto(f,Path.of(args.length==2?args[1]:"sample-csv")));
                    launchGui(services);
                }
                case "gui" -> launchGui(services);
            }
        } catch (RuntimeException | ExceptionInInitializerError ex) {
            Throwable detail=ex;
            while (detail instanceof ExceptionInInitializerError && detail.getCause()!=null) detail=detail.getCause();
            String message=detail.getMessage()==null?detail.getClass().getSimpleName():detail.getMessage();
            System.err.println("Startup or operation failed: "+message);
            if (Boolean.getBoolean("sims.debug")) ex.printStackTrace(System.err);
            if (services!=null) try { services.close(); } catch (RuntimeException ignored) { }
            if (action.equals("gui") && !GraphicsEnvironment.isHeadless())
                JOptionPane.showMessageDialog(null,"Could not start: "+message,"Data storage error",JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
    private static void launchGui(Services services) {
        UiTheme.install();
        Toolkit.getDefaultToolkit().getSystemEventQueue().push(new EventQueue() {
            protected void dispatchEvent(AWTEvent event) {
                try { super.dispatchEvent(event); }
                catch (PersistenceException ex) {
                    JOptionPane.showMessageDialog(null,ex.getMessage(),"Database operation failed",JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        SwingUtilities.invokeLater(()->new MainFrame(services).setVisible(true));
    }
    private static void help() {
        System.out.println("""
                Project 2 Student Information Management System (JDK 21+)
                  java -jar target/student-information-system.jar          GUI + Derby (A2)
                  java -jar target/student-information-system.jar cui      CUI + CSV (A1)
                  java -jar target/student-information-system.jar preview  Preview after migrating A1 data once; existing data is preserved
                  java -jar target/student-information-system.jar init     Initialize an empty database without demo data
                  java -jar target/student-information-system.jar demo     Add demo data to completely empty storage
                  java -jar target/student-information-system.jar migrate sample-csv
                Optional properties before -jar:
                  -Dsims.storage=derby or file   Override default storage mode
                  -Dsims.db=database-directory           Custom Derby database path
                  -Dsims.data.dir=csv-directory       Custom file storage path
                  -Dsims.debug=true            Print stack traces for debugging
                Default CSV: data/; default Derby: data/derby-project2. New storage does not automatically include demo data.
                """);
    }
}
