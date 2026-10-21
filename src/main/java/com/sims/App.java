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
        Locale.setDefault(Locale.CHINA);
        String action=args.length==0?"gui":args[0].toLowerCase(Locale.ROOT);
        if (action.equals("help") || action.equals("--help")) { help(); return; }
        if (!Set.of("gui","cui","init","demo","migrate","preview").contains(action)) {
            System.err.println("未知命令，使用 help 查看用法"); System.exit(1); return;
        }
        if (args.length>((action.equals("migrate")||action.equals("preview"))?2:1)) {
            System.err.println("参数数量错误，使用 help 查看用法"); System.exit(1); return;
        }
        if (System.getProperty("sims.storage")==null) System.setProperty("sims.storage",action.equals("cui")?"file":"derby");
        Services services=null;
        try {
            services=Services.get();
            Services opened=services;
            Runtime.getRuntime().addShutdownHook(new Thread(()->{
                try { opened.close(); } catch (RuntimeException ex) { System.err.println("数据库关闭失败："+ex.getMessage()); }
            },"sims-database-close"));
            switch (action) {
                case "init" -> { System.out.println("数据存储已就绪："+services.storageDescription()); services.close(); }
                case "demo" -> { DataInitializer.seedIfEmpty(services); System.out.println("演示数据操作完成；已有数据时保持不变。"); services.close(); }
                case "migrate" -> {
                    var counts=CsvImportService.importInto(DaoFactory.getInstance(),Path.of(args.length==2?args[1]:"sample-csv"));
                    System.out.println("CSV迁移完成："+counts); services.close();
                }
                case "cui" -> { new ConsoleApp(services).run(); services.close(); }
                case "preview" -> {
                    DaoFactory f=DaoFactory.getInstance();
                    if (f.studentDao().findAll().isEmpty() && f.courseDao().findAll().isEmpty() && f.gradeDao().findAll().isEmpty()
                            && f.enrollmentDao().findAll().isEmpty() && f.classInfoDao().findAll().isEmpty() && f.rewardPunishmentDao().findAll().isEmpty()
                            && f.deleteLogDao().findAll().isEmpty() && f.gradeChangeDao().findAll().isEmpty())
                        System.out.println("首次预览迁移："+CsvImportService.importInto(f,Path.of(args.length==2?args[1]:"sample-csv")));
                    launchGui(services);
                }
                case "gui" -> launchGui(services);
            }
        } catch (RuntimeException | ExceptionInInitializerError ex) {
            Throwable detail=ex;
            while (detail instanceof ExceptionInInitializerError && detail.getCause()!=null) detail=detail.getCause();
            String message=detail.getMessage()==null?detail.getClass().getSimpleName():detail.getMessage();
            System.err.println("启动或操作失败："+message);
            if (Boolean.getBoolean("sims.debug")) ex.printStackTrace(System.err);
            if (services!=null) try { services.close(); } catch (RuntimeException ignored) { }
            if (action.equals("gui") && !GraphicsEnvironment.isHeadless())
                JOptionPane.showMessageDialog(null,"无法启动："+message,"数据存储错误",JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
    private static void launchGui(Services services) {
        UiTheme.install();
        Toolkit.getDefaultToolkit().getSystemEventQueue().push(new EventQueue() {
            protected void dispatchEvent(AWTEvent event) {
                try { super.dispatchEvent(event); }
                catch (PersistenceException ex) {
                    JOptionPane.showMessageDialog(null,ex.getMessage(),"数据库操作失败",JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        SwingUtilities.invokeLater(()->new MainFrame(services).setVisible(true));
    }
    private static void help() {
        System.out.println("""
                Project 2 学生信息管理系统（JDK 21+）
                  java -jar target/student-information-system.jar          GUI + Derby（A2）
                  java -jar target/student-information-system.jar cui      CUI + CSV（A1）
                  java -jar target/student-information-system.jar preview  首次迁移A1数据后预览，不覆盖已有数据
                  java -jar target/student-information-system.jar init     仅建空库，不导入演示数据
                  java -jar target/student-information-system.jar demo     向全空存储添加演示数据
                  java -jar target/student-information-system.jar migrate sample-csv
                -jar 前可配置：
                  -Dsims.storage=derby 或 file   覆盖默认存储方式
                  -Dsims.db=数据库目录           自定义整合版 Derby 路径
                  -Dsims.data.dir=CSV目录       自定义文件存储目录
                  -Dsims.debug=true            输出故障堆栈便于排查
                默认CSV：data/；默认Derby：data/derby-project2；新建存储不会自动填演示数据。
                """);
    }
}
