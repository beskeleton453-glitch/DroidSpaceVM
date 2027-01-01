package com.droidspace.core.model;

public final class CompatReport {
    public final int sdkInt;
    public final int pageSizeBytes;
    public final int pageSizeKb;
    public final boolean nativeLoaded;
    public final boolean dclReadOnlyRequired;
    public final boolean staticFinalLocked;
    public final boolean balHardened;

    public CompatReport(
            int sdkInt,
            int pageSizeBytes,
            boolean nativeLoaded,
            boolean dclReadOnlyRequired,
            boolean staticFinalLocked,
            boolean balHardened) {
        this.sdkInt = sdkInt;
        this.pageSizeBytes = pageSizeBytes;
        this.pageSizeKb = pageSizeBytes / 1024;
        this.nativeLoaded = nativeLoaded;
        this.dclReadOnlyRequired = dclReadOnlyRequired;
        this.staticFinalLocked = staticFinalLocked;
        this.balHardened = balHardened;
    }
}
