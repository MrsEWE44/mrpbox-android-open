package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.github.eka2l1.emu.Emulator;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Keeps the J2ME and Symbian data directories together with the MRP data
 * directory, so switching the storage root moves all three runtimes.
 *
 * <p>Layout inside the data root:</p>
 * <pre>
 *   mythroad/       MRP runtime
 *   j2me/           J2ME-Loader apps + database
 *   symbian/        EKA2L1 firmware, drives and configuration
 * </pre>
 *
 * <p>Older installs keep J2ME and Symbian data next to
 * {@code Android/data/<package>/files} ({@code j2me/}) or directly inside it
 * (EKA2L1).  Those locations are adopted the first time the user switches the
 * data directory.</p>
 */
public final class DataRoots {
    public static final String J2ME_DIR = "j2me";
    public static final String SYMBIAN_DIR = "symbian";

    private DataRoots() {
    }

    public static File j2meDir(Context context) {
        return new File(DataPaths.getRoot(context), J2ME_DIR);
    }

    public static File symbianDir(Context context) {
        return new File(DataPaths.getRoot(context), SYMBIAN_DIR);
    }

    /**
     * Points the runtimes at directories inside the current data root when
     * those directories already exist.  Called on every app start; does
     * nothing for installs that never switched the data directory.
     */
    public static void apply(Context context) {
        File j2me = j2meDir(context);
        if (j2me.isDirectory()) {
            try {
                ru.playsoftware.j2meloader.config.Config.setEmulatorDir(j2me.getAbsolutePath());
            } catch (Throwable ignored) {
            }
        }
        applySymbian(context);
    }

    /** Same as {@link #apply} but only the Symbian side (used by the core). */
    public static void applySymbian(Context context) {
        File dir = symbianDir(context);
        if (!new File(dir, "version").isFile()) {
            return;
        }
        try {
            Emulator.setEmulatorDirOverride(context, dir.getAbsolutePath() + "/");
        } catch (Throwable ignored) {
        }
    }

    /**
     * Moves the J2ME and Symbian trees into {@code newRoot}.  Called after the
     * MRP tree has been moved; the caller must restart the process afterwards
     * because the native cores may still hold handles to the old paths.
     */
    public static void relocate(Context context, File oldRoot, File newRoot) {
        if (newRoot == null) {
            return;
        }
        relocateJ2me(context, newRoot);
        relocateSymbian(context, newRoot);
    }

    private static void relocateJ2me(Context context, File newRoot) {
        File target = new File(newRoot, J2ME_DIR);
        File source = null;
        try {
            String current = ru.playsoftware.j2meloader.config.Config.getEmulatorDir();
            if (current != null && current.length() > 0) {
                source = new File(current);
            }
        } catch (Throwable ignored) {
        }
        if (source == null) {
            File external = context.getExternalFilesDir(null);
            source = new File(external != null ? external : context.getFilesDir(), J2ME_DIR);
        }
        moveDir(source, target);
        if (target.isDirectory()) {
            persistJ2meDir(context, target);
        }
    }

    /** EKA2L1-owned entries that live directly in the external files root. */
    private static final String[] LEGACY_SYMBIAN_ENTRIES = {
            "data", "config.yml", "version", "scripts", "patch", "compat",
            "resources", "android", "fonts", "devices.yml", "cache",
            "EKA2L1.log", "EKA2L1_TakeThis.log"
    };

    private static void relocateSymbian(Context context, File newRoot) {
        File target = new File(newRoot, SYMBIAN_DIR);
        File source = symbianDir(context);
        boolean legacy = false;
        if (!new File(source, "version").isFile()) {
            // Legacy location: EKA2L1 used the external files root directly,
            // sharing it with the MRP/J2ME folders.
            File external = context.getExternalFilesDir(null);
            if (external != null && new File(external, "version").isFile()) {
                source = external;
                legacy = true;
            }
        }
        if (!new File(source, "version").isFile()) {
            return;
        }
        if (!target.exists() && source.renameTo(target)) {
            // Same volume: the whole directory moved at once.
        } else {
            if (!target.exists()) {
                target.mkdirs();
            }
            if (legacy) {
                for (String name : LEGACY_SYMBIAN_ENTRIES) {
                    movePath(new File(source, name), new File(target, name));
                }
            } else {
                mergeDir(source, target);
            }
        }
        if (new File(target, "version").isFile()) {
            try {
                Emulator.setEmulatorDirOverride(context, target.getAbsolutePath() + "/");
            } catch (Throwable ignored) {
            }
        }
    }

    private static void movePath(File source, File target) {
        if (source == null || !source.exists()) {
            return;
        }
        if (samePath(source, target)) {
            return;
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        if (source.renameTo(target)) {
            return;
        }
        if (source.isDirectory()) {
            if (!target.exists() && !target.mkdirs()) {
                return;
            }
            mergeDir(source, target);
        } else {
            try {
                copyFile(source, target);
                source.delete();
            } catch (IOException ignored) {
            }
        }
    }

    private static void persistJ2meDir(Context context, File dir) {
        try {
            SharedPreferences preferences =
                    PreferenceManager.getDefaultSharedPreferences(context);
            preferences.edit()
                    .putString(ru.playsoftware.j2meloader.util.Constants.PREF_EMULATOR_DIR,
                            dir.getAbsolutePath())
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    /**
     * Moves {@code source} to {@code target}.  A rename is instant on the same
     * volume; across volumes the tree is copied file by file.
     */
    private static void moveDir(File source, File target) {
        if (source == null || target == null) {
            return;
        }
        if (samePath(source, target) || !source.isDirectory()) {
            return;
        }
        if (target.isDirectory()) {
            // Already populated by a previous switch: copy only what is missing.
            mergeDir(source, target);
            return;
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        if (source.renameTo(target)) {
            return;
        }
        if (!target.mkdirs()) {
            return;
        }
        mergeDir(source, target);
    }

    private static void mergeDir(File source, File target) {
        File[] children = source.listFiles();
        if (children == null) {
            return;
        }
        if (!target.exists()) {
            target.mkdirs();
        }
        for (File child : children) {
            File dst = new File(target, child.getName());
            if (child.isDirectory()) {
                mergeDir(child, dst);
            } else {
                if (dst.isFile() && dst.length() > 0) {
                    continue;
                }
                try {
                    copyFile(child, dst);
                    child.delete();
                } catch (IOException ignored) {
                }
            }
        }
        File[] left = source.listFiles();
        if (left != null && left.length == 0) {
            source.delete();
        }
    }

    private static void copyFile(File source, File target) throws IOException {
        try (FileInputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        }
    }

    private static boolean samePath(File a, File b) {
        try {
            return a.getCanonicalPath().equals(b.getCanonicalPath());
        } catch (Exception e) {
            return a.getAbsolutePath().equals(b.getAbsolutePath());
        }
    }
}
