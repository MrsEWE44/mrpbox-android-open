package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Extracts the emulator runtime files (cfunction.ext, fonts, plugins) from assets
 * into the app's private files directory.  The native emulator chdir()s there.
 */
public final class AssetInstaller {
    private static final int VERSION = 17;

    private AssetInstaller() {
    }

    public static void install(Context context) {
        install(context, DataPaths.getRoot(context));
    }

    public static void install(Context context, File root) {
        if (root == null) {
            root = context.getFilesDir();
        }
        SharedPreferences sp = context.getSharedPreferences("mrpbox", Context.MODE_PRIVATE);
        File marker = new File(root, "mythroad/system/gb16.uc2");
        File cfunction = new File(root, "cfunction.ext");
        String storedRoot = sp.getString("asset_root", "");
        if (sp.getInt("asset_version", 0) == VERSION
                && storedRoot.equals(root.getAbsolutePath())
                && marker.exists() && cfunction.exists()) {
            return;
        }
        try {
            copyDir(context.getAssets(), "fs", root);
            sp.edit().putInt("asset_version", VERSION)
                    .putString("asset_root", root.getAbsolutePath()).apply();
        } catch (IOException ignored) {
        }
    }

    private static void copyDir(AssetManager am, String path, File dest) throws IOException {
        String[] children = am.list(path);
        if (children == null || children.length == 0) {
            copyFile(am, path, dest);
            return;
        }
        if (!dest.exists() && !dest.mkdirs()) {
            throw new IOException("mkdir failed: " + dest);
        }
        for (String child : children) {
            copyDir(am, path + "/" + child, new File(dest, child));
        }
    }

    private static void copyFile(AssetManager am, String assetPath, File dest) throws IOException {
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("mkdir failed: " + parent);
        }
        InputStream in = null;
        OutputStream out = null;
        try {
            in = am.open(assetPath);
            out = new FileOutputStream(dest);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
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
}

