package com.mrpbox.emulator;

import android.content.Context;

import java.io.File;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Locates the per-MRP configuration file.
 *
 * <p>One JSON file is stored for every MRP path below
 * {@code files/game_configs/}.  The file name is the SHA-1 of the canonical
 * MRP path, so Chinese file names and paths of any length are supported and
 * two different games never share a configuration.</p>
 */
public final class GameConfigStore {
    private static final String DIR_NAME = "game_configs";
    private static final String SUFFIX = ".mrpbox.json";

    private GameConfigStore() {
    }

    public static GameConfig load(Context context, String mrpPath) {
        return loadInternal(context, mrpPath, false);
    }

    /** Loads the configuration and creates the JSON file when it is missing. */
    public static GameConfig loadOrCreate(Context context, String mrpPath) {
        return loadInternal(context, mrpPath, true);
    }

    private static GameConfig loadInternal(Context context, String mrpPath,
                                           boolean create) {
        String canonical = canonicalPath(mrpPath);
        File file = configFile(context, canonical);
        GameConfig config = null;
        if (file.isFile()) {
            config = GameConfig.read(file);
        }
        if (config == null) {
            config = GameConfig.createDefault(context, canonical);
        }
        config.mrpPath = canonical;
        config.fileName = new File(canonical).getName();
        if (config.gameName == null || config.gameName.trim().length() == 0) {
            config.gameName = MrpInfo.stripExtension(config.fileName);
        }
        config.configPath = file.getAbsolutePath();
        config.configExists = file.isFile();
        if (create && !file.isFile()) {
            config.save(context);
        }
        return config;
    }

    public static File configFile(Context context, String mrpPath) {
        String canonical = canonicalPath(mrpPath);
        return new File(new File(context.getFilesDir(), DIR_NAME),
                sha1(canonical) + SUFFIX);
    }

    public static String configPath(Context context, String mrpPath) {
        return configFile(context, mrpPath).getAbsolutePath();
    }

    public static void delete(Context context, String mrpPath) {
        File file = configFile(context, mrpPath);
        if (file.isFile()) {
            file.delete();
        }
    }

    /**
     * Applies a global keypad layout choice to every MRP game configuration so
     * the settings page and the individual games stay in sync.
     */
    public static void applyKeypadModeToAll(Context context, int mode) {
        File dir = new File(context.getFilesDir(), DIR_NAME);
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (!file.isFile() || !file.getName().endsWith(SUFFIX)) {
                continue;
            }
            GameConfig config = GameConfig.read(file);
            if (config == null) {
                continue;
            }
            config.keypadMode = mode;
            config.save(context);
        }
    }

    /** Clears every per-game keypad layout override after a global reset. */
    public static void resetKeypadLayoutsForAll(Context context) {
        File dir = new File(context.getFilesDir(), DIR_NAME);
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (!file.isFile() || !file.getName().endsWith(SUFFIX)) {
                continue;
            }
            GameConfig config = GameConfig.read(file);
            if (config == null) {
                continue;
            }
            config.keypadLayoutFull = "";
            config.keypadLayoutFullSwapped = "";
            config.keypadLayoutSimple = "";
            config.keypadLayoutT9 = "";
            config.keypadLayoutCustom = "";
            config.save(context);
        }
    }

    public static String canonicalPath(String path) {
        if (path == null || path.length() == 0) {
            return "";
        }
        try {
            return new File(path).getCanonicalPath();
        } catch (Exception ignored) {
            return new File(path).getAbsolutePath();
        }
    }

    private static String sha1(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(text.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte value : bytes) {
                sb.append(String.format(Locale.US, "%02x", value & 0xFF));
            }
            return sb.toString();
        } catch (Exception ignored) {
            return String.format(Locale.US, "%08x", text.hashCode());
        }
    }
}
