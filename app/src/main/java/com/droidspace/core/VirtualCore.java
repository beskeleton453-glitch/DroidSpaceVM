package com.droidspace.core;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import com.droidspace.core.compat.Elf16kChecker;
import com.droidspace.core.env.VirtualEnv;
import com.droidspace.core.model.CompatReport;
import com.droidspace.core.model.VirtualAppInfo;
import com.droidspace.core.nativebridge.NativeSandbox;
import com.droidspace.core.proxy.ProxyActivity;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class VirtualCore {
    private static volatile VirtualCore instance;
    private Context hostContext;
    private VirtualEnv env;

    private VirtualCore() {}

    public static VirtualCore get() {
        if (instance == null) {
            synchronized (VirtualCore.class) {
                if (instance == null) instance = new VirtualCore();
            }
        }
        return instance;
    }

    public void attach(Context context) {
        this.hostContext = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        this.env = new VirtualEnv(this.hostContext.getFilesDir());
    }

    public void initialize() {
        if (env != null) {
            NativeSandbox.initIoSandbox(env.rootDir.getAbsolutePath());
        }
    }

    public CompatReport runCompatibilityCheck() {
        int sdk = Build.VERSION.SDK_INT;
        int pageSize = NativeSandbox.getPageSizeBytes();
        return new CompatReport(
                sdk,
                pageSize,
                NativeSandbox.isLoaded(),
                sdk >= 34,
                sdk >= 37,
                sdk >= 35
        );
    }

    public Drawable loadAppIcon(String packageName, String apkPath) {
        PackageManager pm = hostContext.getPackageManager();
        try {
            return pm.getApplicationIcon(packageName);
        } catch (Throwable ignored) {}
        try {
            if (apkPath != null && new File(apkPath).exists()) {
                PackageInfo pi = pm.getPackageArchiveInfo(apkPath, 0);
                if (pi != null && pi.applicationInfo != null) {
                    pi.applicationInfo.sourceDir = apkPath;
                    pi.applicationInfo.publicSourceDir = apkPath;
                    return pm.getApplicationIcon(pi.applicationInfo);
                }
            }
        } catch (Throwable ignored) {}
        return hostContext.getApplicationInfo().loadIcon(pm);
    }

    public VirtualAppInfo installFromHost(String packageName, int userId) throws Exception {
        PackageManager pm = hostContext.getPackageManager();
        ApplicationInfo appInfo = Build.VERSION.SDK_INT >= 33
                ? pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
                : pm.getApplicationInfo(packageName, 0);
        String label = pm.getApplicationLabel(appInfo).toString();
        return installApkFile(new File(appInfo.sourceDir), packageName, label, userId);
    }

    public VirtualAppInfo installFromUri(Uri uri, int userId) throws Exception {
        File tmpApk = new File(hostContext.getCacheDir(), "import_" + System.currentTimeMillis() + ".apk");
        try (InputStream in = hostContext.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(tmpApk)) {
            if (in == null) throw new IllegalStateException("Không đọc được file APK đã chọn");
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
        }
        PackageManager pm = hostContext.getPackageManager();
        PackageInfo pi = pm.getPackageArchiveInfo(tmpApk.getAbsolutePath(), 0);
        if (pi == null || pi.packageName == null) {
            tmpApk.delete();
            throw new IllegalArgumentException("File không phải APK hợp lệ");
        }
        String label = pi.packageName;
        if (pi.applicationInfo != null) {
            pi.applicationInfo.sourceDir = tmpApk.getAbsolutePath();
            pi.applicationInfo.publicSourceDir = tmpApk.getAbsolutePath();
            CharSequence l = pm.getApplicationLabel(pi.applicationInfo);
            if (l != null) label = l.toString();
        }
        try {
            return installApkFile(tmpApk, pi.packageName, label, userId);
        } finally {
            tmpApk.delete();
        }
    }

    private VirtualAppInfo installApkFile(File srcApk, String packageName, String label, int userId) throws Exception {
        File dstApk = env.apkFile(userId, packageName);
        if (dstApk.exists()) dstApk.setWritable(true);
        try (InputStream in = new FileInputStream(srcApk);
             FileOutputStream out = new FileOutputStream(dstApk)) {
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
        }

        File libDir = env.nativeLibDir(userId, packageName);
        deleteRecursive(libDir);
        libDir.mkdirs();

        long libSize = 0;
        try (ZipFile zip = new ZipFile(dstApk)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.startsWith("lib/arm64-v8a/") && name.endsWith(".so")) {
                    String fileName = name.substring(name.lastIndexOf('/') + 1);
                    File outSo = new File(libDir, fileName);
                    try (InputStream in = zip.getInputStream(entry);
                         FileOutputStream out = new FileOutputStream(outSo)) {
                        byte[] buf = new byte[16384];
                        int r;
                        while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
                    }
                    libSize += outSo.length();
                    outSo.setReadOnly();
                    NativeSandbox.markReadOnly(outSo.getAbsolutePath());
                }
            }
        }

        // Safer DCL for Android 14-17
        dstApk.setReadOnly();
        NativeSandbox.markReadOnly(dstApk.getAbsolutePath());

        boolean aligned16k = Elf16kChecker.isDirectory16KbAligned(libDir);
        int slot = Math.abs(packageName.hashCode()) % 4;
        String sizeMb = String.format(Locale.US, "%.1f", (dstApk.length() + libSize) / (1024.0 * 1024.0));
        long now = System.currentTimeMillis();

        Properties props = new Properties();
        props.setProperty("pkg", packageName);
        props.setProperty("label", label);
        props.setProperty("slot", String.valueOf(slot));
        props.setProperty("aligned16k", String.valueOf(aligned16k));
        props.setProperty("sizeMb", sizeMb);
        props.setProperty("installedAt", String.valueOf(now));
        try (FileOutputStream out = new FileOutputStream(env.metadataFile(userId, packageName))) {
            props.store(out, "DroidSpaceVM");
        }

        return new VirtualAppInfo(
                packageName,
                label,
                userId,
                slot,
                dstApk.getAbsolutePath(),
                env.dataDir(userId, packageName).getAbsolutePath(),
                sizeMb,
                aligned16k,
                now
        );
    }

    public List<VirtualAppInfo> listClonedApps(int userId) {
        List<VirtualAppInfo> out = new ArrayList<>();
        File dir = env.userDir(userId);
        File[] children = dir.listFiles();
        if (children == null) return out;
        for (File pkgDir : children) {
            if (!pkgDir.isDirectory()) continue;
            File meta = new File(pkgDir, "meta.properties");
            if (!meta.exists()) continue;
            try (FileInputStream in = new FileInputStream(meta)) {
                Properties props = new Properties();
                props.load(in);
                String pkg = props.getProperty("pkg");
                if (pkg == null) continue;
                out.add(new VirtualAppInfo(
                        pkg,
                        props.getProperty("label", pkgDir.getName()),
                        userId,
                        Integer.parseInt(props.getProperty("slot", "0")),
                        new File(pkgDir, "base.apk").getAbsolutePath(),
                        new File(pkgDir, "data").getAbsolutePath(),
                        props.getProperty("sizeMb", "0.0"),
                        Boolean.parseBoolean(props.getProperty("aligned16k", "true")),
                        Long.parseLong(props.getProperty("installedAt", "0"))
                ));
            } catch (Throwable ignored) {}
        }
        out.sort(Comparator.comparingLong((VirtualAppInfo a) -> a.installedAt).reversed());
        return out;
    }

    public boolean uninstallVirtualApp(String packageName, int userId) {
        return deleteRecursive(env.appRoot(userId, packageName));
    }

    public boolean launchVirtualApp(Context context, String packageName, int userId) {
        VirtualAppInfo target = null;
        for (VirtualAppInfo info : listClonedApps(userId)) {
            if (info.packageName.equals(packageName)) {
                target = info;
                break;
            }
        }
        if (target == null) return false;
        Intent intent = new Intent(context, ProxyActivity.forSlot(target.assignedSlot));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra(ProxyActivity.EXTRA_TARGET_PKG, target.packageName);
        intent.putExtra(ProxyActivity.EXTRA_TARGET_LABEL, target.label);
        intent.putExtra(ProxyActivity.EXTRA_USER_ID, target.userId);
        intent.putExtra(ProxyActivity.EXTRA_APK_PATH, target.apkPath);
        intent.putExtra(ProxyActivity.EXTRA_DATA_DIR, target.dataDir);

        Bundle options = null;
        if (Build.VERSION.SDK_INT >= 36) {
            options = ActivityOptions.makeBasic()
                    .setPendingIntentCreatorBackgroundActivityStartMode(
                            4 /* ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE (API 36+) */)
                    .toBundle();
        }
        context.startActivity(intent, options);
        return true;
    }

    private boolean deleteRecursive(File f) {
        if (f == null || !f.exists()) return false;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteRecursive(c);
            }
        }
        f.setWritable(true);
        return f.delete();
    }
}
