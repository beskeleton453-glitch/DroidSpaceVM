package com.droidspace.core.env;

import java.io.File;

public final class VirtualEnv {
    public final File rootDir;

    public VirtualEnv(File hostFilesDir) {
        this.rootDir = new File(hostFilesDir, "virtual");
        if (!this.rootDir.exists()) this.rootDir.mkdirs();
    }

    public File userDir(int userId) {
        File f = new File(rootDir, "user_" + userId);
        if (!f.exists()) f.mkdirs();
        return f;
    }

    public File appRoot(int userId, String packageName) {
        File f = new File(userDir(userId), packageName);
        if (!f.exists()) f.mkdirs();
        return f;
    }

    public File apkFile(int userId, String packageName) {
        return new File(appRoot(userId, packageName), "base.apk");
    }

    public File nativeLibDir(int userId, String packageName) {
        File f = new File(appRoot(userId, packageName), "lib");
        if (!f.exists()) f.mkdirs();
        return f;
    }

    public File dataDir(int userId, String packageName) {
        File f = new File(appRoot(userId, packageName), "data");
        if (!f.exists()) f.mkdirs();
        return f;
    }

    public File metadataFile(int userId, String packageName) {
        return new File(appRoot(userId, packageName), "meta.properties");
    }
}
