package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Resolves the directory that the mythroad runtime uses as its root.
 *
 * <p>The native emulator chdir()s into this directory, so it must contain
 * {@code cfunction.ext} and a {@code mythroad/} sub-directory.  The default is
 * the app's private files directory; users may move it to
 * {@code Android/data/<package>/files} (or another writable path) so the
 * resource packs can be edited with a normal file manager.</p>
 */
public final class DataPaths {
    public static final String MYTHROAD = "mythroad";

    private static final String PREFS = "mrpbox_settings";
    private static final String KEY_DATA_ROOT = "data_root";
    private static final String OVERRIDE_NAME = ".data_root_override";

    private DataPaths() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static File getInternalRoot(Context context) {
        return context.getFilesDir();
    }

    public static File getExternalRoot(Context context) {
        File ext = context.getExternalFilesDir(null);
        return ext != null ? ext : context.getFilesDir();
    }

    /** Path shown to the user for the default external location. */
    public static String externalPathHint(Context context) {
        return "/sdcard/Android/data/" + context.getPackageName() + "/files";
    }

    private static File overrideFile(Context context) {
        return new File(context.getFilesDir(), OVERRIDE_NAME);
    }

    private static String readOverride(Context context) {
        File file = overrideFile(context);
        if (!file.isFile()) {
            return null;
        }
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] data = new byte[(int) Math.min(file.length(), 4096)];
            int n = in.read(data);
            if (n <= 0) {
                return null;
            }
            String value = new String(data, 0, n, java.nio.charset.StandardCharsets.UTF_8).trim();
            return value.length() == 0 ? null : value;
        } catch (Exception e) {
            return null;
        }
    }

    /** Restore-time override: "internal" or an absolute custom path. */
    public static void writeOverride(Context context, String value) {
        File file = overrideFile(context);
        if (value == null || value.length() == 0) {
            file.delete();
            return;
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    public static void clearOverride(Context context) {
        overrideFile(context).delete();
    }

    public static File getRoot(Context context) {
        String override = readOverride(context);
        if (override != null) {
            if ("internal".equals(override)) {
                return getInternalRoot(context);
            }
            File root = new File(override);
            if (root.isDirectory() || root.mkdirs()) {
                return root;
            }
            return getInternalRoot(context);
        }
        String path = prefs(context).getString(KEY_DATA_ROOT, "");
        if (path != null && path.length() > 0) {
            File root = new File(path);
            if (root.isDirectory() || root.mkdirs()) {
                return root;
            }
        }
        return getInternalRoot(context);
    }

    /** The configured root path, without falling back when it is inaccessible. */
    public static String getConfiguredRootPath(Context context) {
        String override = readOverride(context);
        if (override != null) {
            return "internal".equals(override)
                    ? getInternalRoot(context).getAbsolutePath() : override;
        }
        String path = prefs(context).getString(KEY_DATA_ROOT, "");
        return path == null ? "" : path;
    }

    /** True when the root is outside the two app-owned directories. */
    public static boolean isCustomRoot(Context context, File root) {
        return root != null
                && !sameFile(root, getInternalRoot(context))
                && !sameFile(root, getExternalRoot(context));
    }

    public static void setRoot(Context context, File root) {
        if (root == null) {
            return;
        }
        if (!root.exists() && !root.mkdirs()) {
            return;
        }
        clearOverride(context);
        prefs(context).edit().putString(KEY_DATA_ROOT, root.getAbsolutePath()).apply();
    }

    public static void resetRoot(Context context) {
        clearOverride(context);
        prefs(context).edit().remove(KEY_DATA_ROOT).apply();
    }

    public static boolean isInternal(Context context) {
        return sameFile(getRoot(context), getInternalRoot(context));
    }

    public static boolean isExternal(Context context) {
        return sameFile(getRoot(context), getExternalRoot(context));
    }

    public static File getMythroad(Context context) {
        File dir = new File(getRoot(context), MYTHROAD);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static String label(Context context) {
        File root = getRoot(context);
        if (sameFile(root, getInternalRoot(context))) {
            return AppText.Settings.INTERNAL_STORAGE_PRIVATE;
        }
        if (sameFile(root, getExternalRoot(context))) {
            return AppText.Settings.EXTERNAL_STORAGE_ANDROID + context.getPackageName() + "/files）";
        }
        return root.getAbsolutePath();
    }

    /** Short value used in the settings row; the full path stays in the dialog. */
    public static String shortLabel(Context context) {
        File root = getRoot(context);
        if (sameFile(root, getInternalRoot(context))) {
            return AppText.Settings.INTERNAL_STORAGE;
        }
        if (sameFile(root, getExternalRoot(context))) {
            return AppText.Settings.EXTERNAL_STORAGE;
        }
        return AppText.CUSTOM;
    }

    public static String rootDescription(Context context) {
        return getRoot(context).getAbsolutePath();
    }

    private static boolean sameFile(File a, File b) {
        if (a == null || b == null) {
            return false;
        }
        try {
            return a.getCanonicalPath().equals(b.getCanonicalPath());
        } catch (IOException ignored) {
            return a.getAbsolutePath().equals(b.getAbsolutePath());
        }
    }

    public static boolean switchTo(Context context, File newRoot) {
        return moveTo(context, newRoot);
    }

    /**
     * Moves the runtime files (cfunction.ext and mythroad/) to a new root and
     * makes that root current.  Unlike {@link #migrate}, the old copies are
     * removed afterwards so the data lives in one place only.
     */
    public static boolean moveTo(Context context, File newRoot) {
        if (newRoot == null) {
            return false;
        }
        if (!newRoot.exists() && !newRoot.mkdirs()) {
            return false;
        }
        File oldRoot = getRoot(context);
        if (sameFile(oldRoot, newRoot)) {
            AssetInstaller.install(context, newRoot);
            setRoot(context, newRoot);
            return true;
        }
        AssetInstaller.install(context, newRoot);
        File oldCfunction = new File(oldRoot, "cfunction.ext");
        File newCfunction = new File(newRoot, "cfunction.ext");
        if (oldCfunction.isFile()) {
            newCfunction.delete();
            if (!oldCfunction.renameTo(newCfunction)) {
                try {
                    copyFile(oldCfunction, newCfunction);
                    oldCfunction.delete();
                } catch (IOException ignored) {
                }
            }
        }
        moveTree(new File(oldRoot, MYTHROAD), new File(newRoot, MYTHROAD));
        setRoot(context, newRoot);
        AssetInstaller.install(context, newRoot);
        return true;
    }

    private static void moveTree(File src, File dst) {
        if (src == null || !src.isDirectory()) {
            return;
        }
        if (!dst.exists() && !dst.mkdirs()) {
            return;
        }
        File[] children = src.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            File target = new File(dst, child.getName());
            if (child.isDirectory()) {
                moveTree(child, target);
                child.delete();
            } else {
                if (target.exists() && !target.delete()) {
                    continue;
                }
                if (!child.renameTo(target)) {
                    try {
                        copyFile(child, target);
                        child.delete();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        src.delete();
    }

    /** Merges {@code fromRoot} into {@code toRoot} without deleting anything. */
    public static boolean migrate(File fromRoot, File toRoot, Progress progress) {
        if (fromRoot == null || toRoot == null) {
            return false;
        }
        try {
            if (sameFile(fromRoot, toRoot)) {
                return true;
            }
            File fromCfunction = new File(fromRoot, "cfunction.ext");
            File toCfunction = new File(toRoot, "cfunction.ext");
            if (fromCfunction.isFile() && (!toCfunction.isFile() || toCfunction.length() == 0)) {
                copyFile(fromCfunction, toCfunction);
            }
            mergeTree(new File(fromRoot, MYTHROAD), new File(toRoot, MYTHROAD), progress);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void mergeTree(File src, File dst, Progress progress) {
        if (src == null || !src.isDirectory()) {
            return;
        }
        if (!dst.exists() && !dst.mkdirs()) {
            return;
        }
        File[] children = src.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            File target = new File(dst, child.getName());
            if (child.isDirectory()) {
                mergeTree(child, target, progress);
            } else {
                if (progress != null) {
                    progress.onFile(child.getName());
                }
                if (target.isFile() && target.length() > 0) {
                    continue;
                }
                try {
                    copyFile(child, target);
                } catch (IOException ignored) {
                }
            }
        }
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

    public interface Progress {
        void onFile(String name);
    }
}
