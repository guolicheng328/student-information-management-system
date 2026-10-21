package com.sims.util;

import java.io.File;

/**
 * 数据目录工具：统一数据文件存放位置，保证“无需手动配置”。
 * 数据目录默认为运行目录下的 data/，首次使用时自动创建。
 */
public final class DataDir {

    private DataDir() {
    }

    public static File dataDir() {
        // 测试环境可通过系统属性 sims.data.dir 重定向数据目录，实现测试隔离
        String custom = System.getProperty("sims.data.dir");
        File dir = (custom != null && !custom.isEmpty())
                ? new File(custom)
                : new File(System.getProperty("user.dir"), "data");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File file(String name) {
        return new File(dataDir(), name);
    }
}
