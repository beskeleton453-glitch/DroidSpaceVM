package com.droidspace.core.compat;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Pure-Java ELF64 program-header checker to detect whether extracted .so
 * libraries have PT_LOAD p_align >= 16384 (2^14) for Android 15-17 devices.
 */
public final class Elf16kChecker {
    private static final int ELF_MAGIC = 0x464C457F;
    private static final int ELFCLASS64 = 2;
    private static final int PT_LOAD = 1;
    private static final long ALIGN_16K = 16384L;

    private Elf16kChecker() {}

    public static boolean isDirectory16KbAligned(File libDir) {
        if (libDir == null || !libDir.exists()) return true;
        File[] files = libDir.listFiles();
        if (files == null || files.length == 0) return true;
        for (File f : files) {
            if (f.isDirectory()) {
                if (!isDirectory16KbAligned(f)) return false;
            } else if (f.getName().endsWith(".so")) {
                if (!isElf16KbAligned(f)) return false;
            }
        }
        return true;
    }

    public static boolean isElf16KbAligned(File file) {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            if (raf.length() < 64) return false;
            byte[] ehdr = new byte[64];
            raf.readFully(ehdr);
            ByteBuffer buf = ByteBuffer.wrap(ehdr).order(ByteOrder.LITTLE_ENDIAN);
            if (buf.getInt(0) != ELF_MAGIC) return false;
            int eiClass = buf.get(4) & 0xFF;
            if (eiClass != ELFCLASS64) return true;

            long ePhoff = buf.getLong(32);
            int ePhentsize = buf.getShort(54) & 0xFFFF;
            int ePhnum = buf.getShort(56) & 0xFFFF;

            byte[] phBuf = new byte[ePhentsize];
            for (int i = 0; i < ePhnum; i++) {
                raf.seek(ePhoff + (long) i * ePhentsize);
                raf.readFully(phBuf);
                ByteBuffer p = ByteBuffer.wrap(phBuf).order(ByteOrder.LITTLE_ENDIAN);
                int pType = p.getInt(0);
                if (pType == PT_LOAD) {
                    long pAlign = p.getLong(48);
                    if (pAlign < ALIGN_16K) return false;
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
