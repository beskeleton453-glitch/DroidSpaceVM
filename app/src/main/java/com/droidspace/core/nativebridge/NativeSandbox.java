package com.droidspace.core.nativebridge;

public final class NativeSandbox {
    private static boolean loaded = false;

    static {
        try {
            System.loadLibrary("droidspace_native");
            loaded = true;
        } catch (Throwable ignored) {
            loaded = false;
        }
    }

    private NativeSandbox() {}

    public static boolean isLoaded() {
        return loaded;
    }

    public static int getPageSizeBytes() {
        return loaded ? nativeGetPageSize() : 4096;
    }

    public static boolean initIoSandbox(String virtualRoot) {
        return loaded && nativeInitIoSandbox(virtualRoot);
    }

    public static boolean markReadOnly(String path) {
        return loaded && nativeSetReadOnly(path);
    }

    private static native int nativeGetPageSize();
    private static native boolean nativeInitIoSandbox(String virtualRoot);
    private static native boolean nativeSetReadOnly(String path);
}
