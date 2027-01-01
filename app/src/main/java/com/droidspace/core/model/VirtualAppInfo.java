package com.droidspace.core.model;

public final class VirtualAppInfo {
    public final String packageName;
    public final String label;
    public final int userId;
    public final int assignedSlot;
    public final String apkPath;
    public final String dataDir;
    public final String sizeMb;
    public final boolean is16KbAligned;
    public final long installedAt;

    public VirtualAppInfo(
            String packageName,
            String label,
            int userId,
            int assignedSlot,
            String apkPath,
            String dataDir,
            String sizeMb,
            boolean is16KbAligned,
            long installedAt) {
        this.packageName = packageName;
        this.label = label;
        this.userId = userId;
        this.assignedSlot = assignedSlot;
        this.apkPath = apkPath;
        this.dataDir = dataDir;
        this.sizeMb = sizeMb;
        this.is16KbAligned = is16KbAligned;
        this.installedAt = installedAt;
    }
}
