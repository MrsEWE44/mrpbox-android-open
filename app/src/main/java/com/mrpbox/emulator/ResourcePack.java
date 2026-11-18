package com.mrpbox.emulator;

import android.content.Context;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Extracts a resource ZIP into a mythroad directory.
 *
 * <p>Streaming is used instead of {@link java.util.zip.ZipFile} so the same
 * code handles ordinary files and content:// URIs picked through SAF.  Every
 * entry is checked against zip-slip.</p>
 */
public final class ResourcePack {
    private ResourcePack() {
    }

    public static final class Stats {
        public int imported;
        public int skipped;
        public int failed;
    }

    public static Stats importZip(Context context, InputStream raw, File destination,
                                  boolean overwrite, Progress progress) throws IOException {
        if (destination == null) {
            throw new IOException("no destination");
        }
        if (!destination.exists() && !destination.mkdirs()) {
            throw new IOException("cannot create " + destination);
        }
        String root;
        try {
            root = destination.getCanonicalPath() + File.separator;
        } catch (IOException e) {
            root = destination.getAbsolutePath() + File.separator;
        }
        Stats stats = new Stats();
        byte[] buffer = new byte[16384];
        ZipInputStream zip = new ZipInputStream(new BufferedInputStream(raw));
        try {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                if (name == null) {
                    continue;
                }
                name = name.replace('\\', '/');
                if (name.length() == 0 || name.startsWith("/") || name.contains("..")) {
                    stats.failed++;
                    continue;
                }
                File out = new File(destination, name);
                String outPath;
                try {
                    outPath = out.getCanonicalPath();
                } catch (IOException e) {
                    stats.failed++;
                    continue;
                }
                if (!outPath.startsWith(root)) {
                    stats.failed++;
                    continue;
                }
                if (progress != null) {
                    progress.onEntry(name);
                }
                if (!overwrite && out.exists() && out.length() > 0) {
                    stats.skipped++;
                    continue;
                }
                File dir = out.getParentFile();
                if (dir != null && !dir.exists() && !dir.mkdirs()) {
                    stats.failed++;
                    continue;
                }
                try (OutputStream os = new FileOutputStream(out)) {
                    int n;
                    while ((n = zip.read(buffer)) > 0) {
                        os.write(buffer, 0, n);
                    }
                } catch (IOException ignored) {
                    out.delete();
                    stats.failed++;
                    continue;
                }
                stats.imported++;
            }
        } finally {
            try {
                zip.close();
            } catch (IOException ignored) {
            }
        }
        return stats;
    }

    public static Stats importZipFile(Context context, File zip, File destination,
                                      boolean overwrite, Progress progress) throws IOException {
        if (zip == null || !zip.isFile()) {
            throw new IOException("no zip");
        }
        if (destination == null) {
            throw new IOException("no destination");
        }
        if (!destination.exists() && !destination.mkdirs()) {
            throw new IOException("cannot create " + destination);
        }
        String root;
        try {
            root = destination.getCanonicalPath() + File.separator;
        } catch (IOException e) {
            root = destination.getAbsolutePath() + File.separator;
        }
        Stats stats = new Stats();
        byte[] buffer = new byte[16384];
        /*
         * Read the central directory instead of streaming local headers.
         * Stored entries written with a data descriptor (flag bit 3) make
         * ZipInputStream fail with "invalid entry size" on some Android
         * versions, which is why the PvZ resource pack produced 0 files.
         */
        try (java.util.zip.ZipFile zipFile = new java.util.zip.ZipFile(zip)) {
            java.util.Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                if (name == null) {
                    continue;
                }
                name = name.replace('\\', '/');
                if (name.length() == 0 || name.startsWith("/") || name.contains("..")) {
                    stats.failed++;
                    continue;
                }
                File out = new File(destination, name);
                String outPath;
                try {
                    outPath = out.getCanonicalPath();
                } catch (IOException e) {
                    stats.failed++;
                    continue;
                }
                if (!outPath.startsWith(root)) {
                    stats.failed++;
                    continue;
                }
                if (progress != null) {
                    progress.onEntry(name);
                }
                if (!overwrite && out.exists() && out.length() > 0) {
                    stats.skipped++;
                    continue;
                }
                File dir = out.getParentFile();
                if (dir != null && !dir.exists() && !dir.mkdirs()) {
                    stats.failed++;
                    continue;
                }
                try (InputStream in = zipFile.getInputStream(entry);
                     OutputStream os = new FileOutputStream(out)) {
                    int n;
                    while ((n = in.read(buffer)) > 0) {
                        os.write(buffer, 0, n);
                    }
                } catch (IOException ignored) {
                    out.delete();
                    stats.failed++;
                    continue;
                }
                stats.imported++;
            }
        }
        return stats;
    }

    public interface Progress {
        void onEntry(String name);
    }
}
