package com.sims.util;

import java.io.File;

/**
 * 数据目录工具：统一数据文件存放位置，保证“无需手动配置”。
 * <p>
 * 数据目录优先取系统属性 {@code sims.data.dir}（测试隔离用）；否则定位到「项目根目录」下的
 * {@code data/}——项目根目录通过从类路径（jar/classes）位置向上查找 {@code pom.xml} 或 {@code src}
 * 确定，回退到 {@code user.dir}。这样无论是 {@code java -jar}、{@code mvn exec:java} 还是 IDE 运行，
 * 都使用同一份 data/，避免出现多份数据。
 */
public final class DataDir {

    private DataDir() {
    }

    public static File dataDir() {
        // 测试环境可通过系统属性 sims.data.dir 重定向数据目录，实现测试隔离
        String custom = System.getProperty("sims.data.dir");
        File dir = (custom != null && !custom.isEmpty())
                ? new File(custom)
                : new File(projectRoot(), "data");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File file(String name) {
        return new File(dataDir(), name);
    }

    /** 定位项目根目录：从类路径位置向上找到含 pom.xml 或 src 的目录，回退到 user.dir。 */
    private static File projectRoot() {
        try {
            File loc = new File(DataDir.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File cur = loc.isDirectory() ? loc : loc.getParentFile();
            while (cur != null) {
                if (new File(cur, "pom.xml").isFile() || new File(cur, "src").isDirectory()) {
                    return cur;
                }
                cur = cur.getParentFile();
            }
        } catch (Exception ignored) {
            // 回退到 user.dir
        }
        return new File(System.getProperty("user.dir"));
    }
}
