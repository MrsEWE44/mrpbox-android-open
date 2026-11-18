package com.mrpbox.emulator;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Directory listing that tolerates file names which are not valid UTF-8.
 *
 * <p>The MRP runtime writes file names using the bytes supplied by the MRP
 * (usually GBK on Chinese Windows).  Android's {@code File.listFiles()} hands
 * those bytes to JNI {@code NewStringUTF}, which aborts the whole process when
 * a name is not valid modified UTF-8.  Listing through native {@code readdir}
 * and decoding the raw bytes here lets us skip such entries instead of
 * crashing.</p>
 */
final class SafeFiles {
    static final class Listing {
        final File[] files;
        final int skipped;

        Listing(File[] files, int skipped) {
            this.files = files;
            this.skipped = skipped;
        }
    }

    static {
        System.loadLibrary("mrpbox");
    }

    private static native byte[][] nativeListDir(String path);

    private SafeFiles() {
    }

    static Listing list(File dir) {
        if (dir == null || !dir.isDirectory()) {
            return new Listing(new File[0], 0);
        }
        byte[][] names;
        try {
            names = nativeListDir(dir.getAbsolutePath());
        } catch (Throwable t) {
            names = null;
        }
        if (names == null) {
            return new Listing(new File[0], 0);
        }
        List<File> files = new ArrayList<File>(names.length);
        int skipped = 0;
        for (byte[] raw : names) {
            String name = decodeName(raw);
            if (name == null) {
                skipped++;
                continue;
            }
            files.add(new File(dir, name));
        }
        return new Listing(files.toArray(new File[0]), skipped);
    }

    private static String decodeName(byte[] raw) {
        if (raw == null || raw.length == 0) {
            return null;
        }
        String name = new String(raw, StandardCharsets.UTF_8);
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)
                || name.indexOf('/') >= 0 || name.indexOf('\0') >= 0) {
            return null;
        }
        if (!Arrays.equals(raw, name.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        return name;
    }
}
