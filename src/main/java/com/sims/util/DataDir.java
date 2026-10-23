package com.sims.util;

import java.io.File;


public final class DataDir {

    private DataDir() {
    }

    public static File dataDir() {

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
