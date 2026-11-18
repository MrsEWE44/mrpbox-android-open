package com.mrpbox.emulator;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Small recursive file operations used by the dual-pane file manager. */
public final class FileOps {
    private FileOps() {
    }

    public static List<File> list(File dir) {
        List<File> out = new ArrayList<>();
        File[] files = dir == null ? null : dir.listFiles();
        if (files == null) {
            return out;
        }
        out.addAll(Arrays.asList(files));
        out.sort(new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                if (a.isDirectory() != b.isDirectory()) {
                    return a.isDirectory() ? -1 : 1;
                }
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        return out;
    }

    public static long size(File file) {
        if (file == null) {
            return 0;
        }
        if (file.isFile()) {
            return file.length();
        }
        long total = 0;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                total += size(child);
            }
        }
        return total;
    }

    public static boolean delete(File file) {
        if (file == null) {
            return false;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    delete(child);
                }
            }
        }
        return file.delete();
    }

    /** Copies a file or directory into {@code target}. */
    public static boolean copy(File source, File target) {
        if (source == null || target == null) {
            return false;
        }
        try {
            if (source.isDirectory()) {
                if (!target.exists() && !target.mkdirs()) {
                    return false;
                }
                File[] children = source.listFiles();
                if (children != null) {
                    for (File child : children) {
                        if (!copy(child, new File(target, child.getName()))) {
                            return false;
                        }
                    }
                }
                return true;
            }
            copyFile(source, target);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    /** Returns a non-existing target inside {@code dir} based on {@code name}. */
    public static File uniqueTarget(File dir, String name) {
        File target = new File(dir, name);
        if (!target.exists()) {
            return target;
        }
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        for (int i = 1; i < 10000; i++) {
            target = new File(dir, base + " (" + i + ")" + ext);
            if (!target.exists()) {
                return target;
            }
        }
        return new File(dir, name + "." + System.currentTimeMillis());
    }

    /** Moves a file/directory, falling back to copy+delete across volumes. */
    public static boolean move(File source, File target) {
        if (source == null || target == null) {
            return false;
        }
        if (source.renameTo(target)) {
            return true;
        }
        if (copy(source, target)) {
            delete(source);
            return true;
        }
        return false;
    }

    public static void copyFile(File source, File target) throws IOException {
        File parent = target.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("mkdir failed: " + parent);
        }
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new FileInputStream(source);
            out = new FileOutputStream(target);
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    public static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        if (bytes < 1024L * 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    public static String formatTime(long millis) {
        if (millis <= 0) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(millis));
    }

    public static String relativeTo(File root, File file) {
        if (root == null || file == null) {
            return "";
        }
        String base;
        try {
            base = root.getCanonicalPath();
        } catch (IOException ignored) {
            base = root.getAbsolutePath();
        }
        String path;
        try {
            path = file.getCanonicalPath();
        } catch (IOException ignored) {
            path = file.getAbsolutePath();
        }
        if (path.equals(base)) {
            return "/";
        }
        if (path.startsWith(base)) {
            return path.substring(base.length());
        }
        return path;
    }
}
