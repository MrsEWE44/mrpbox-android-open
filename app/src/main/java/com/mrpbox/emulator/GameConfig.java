package com.mrpbox.emulator;

import android.content.Context;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Per-MRP configuration.  Every MRP file owns one JSON file so two games can
 * use different resolutions, orientations, keypad layouts and speeds without
 * changing the global defaults.
 *
 * <p>The file is stored below the app's private files directory by
 * {@link GameConfigStore}; this keeps it writable even when the MRP itself is
 * on a read-only volume and makes it part of the normal backup ZIP.</p>
 */
public final class GameConfig {
    public static final int VERSION = 1;

    public String mrpPath = "";
    public String fileName = "";
    public String gameName = "";

    public int screenWidth = AppSettings.DEFAULT_SCREEN_WIDTH;
    public int screenHeight = AppSettings.DEFAULT_SCREEN_HEIGHT;
    public int orientation = AppSettings.ORIENTATION_PORTRAIT;
    public int displayMode = AppSettings.DISPLAY_FIT_TOP;
    public int speedPercent = 100;
    public int memoryMb = 8;

    public int keypadMode = KeypadView.MODE_FULL;
    public int keypadOpacity = 255;
    public int keypadScaleCustom = 100;
    public String keypadLayoutFull = "";
    public String keypadLayoutFullSwapped = "";
    public String keypadLayoutSimple = "";
    public String keypadLayoutT9 = "";
    public String keypadLayoutCustom = "";

    public boolean soundEnabled = true;
    public boolean smoothScaling = false;
    public boolean showFps = false;
    public boolean keepScreenOn = true;

    /** Absolute path of the JSON file backing this configuration. */
    public String configPath = "";
    /** False when the file does not exist yet and the values are defaults. */
    public boolean configExists = false;
    public long updatedAt = 0L;

    public static GameConfig createDefault(Context context, String mrpPath) {
        GameConfig config = new GameConfig();
        config.mrpPath = mrpPath == null ? "" : mrpPath;
        File file = new File(config.mrpPath);
        config.fileName = file.getName();
        MrpInfo info = MrpInfoReader.read(file);
        config.gameName = info.displayName();
        config.configPath = GameConfigStore.configFile(context, config.mrpPath)
                .getAbsolutePath();

        config.screenWidth = AppSettings.getScreenWidth(context);
        config.screenHeight = AppSettings.getScreenHeight(context);
        config.orientation = AppSettings.getOrientation(context);
        config.displayMode = AppSettings.getDisplayMode(context);
        config.speedPercent = AppSettings.getSpeedPercent(context);
        config.memoryMb = AppSettings.getMemoryMb(context);

        config.keypadMode = KeypadView.getSavedMode(context);
        config.keypadOpacity = KeypadView.getSavedOpacity(context);
        config.keypadScaleCustom = KeypadView.getSavedCustomScale(context);
        config.keypadLayoutFull = KeypadView.getSavedLayout(context, KeypadView.MODE_FULL);
        config.keypadLayoutFullSwapped = KeypadView.getSavedLayout(
                context, KeypadView.MODE_FULL_SWAPPED);
        config.keypadLayoutSimple = KeypadView.getSavedLayout(context, KeypadView.MODE_SIMPLE);
        config.keypadLayoutT9 = KeypadView.getSavedLayout(context, KeypadView.MODE_T9);
        config.keypadLayoutCustom = KeypadView.getSavedLayout(context, KeypadView.MODE_CUSTOM);

        config.soundEnabled = AppSettings.isSoundEnabled(context);
        config.smoothScaling = AppSettings.isSmoothScaling(context);
        config.showFps = AppSettings.isShowFps(context);
        config.keepScreenOn = AppSettings.isKeepScreenOn(context);
        return config;
    }

    /** Global values used when the activity was started without an MRP path. */
    public static GameConfig createGlobalDefaults(Context context) {
        return createDefault(context, "");
    }

    public static GameConfig read(File file) {
        if (file == null || !file.isFile()) {
            return null;
        }
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            JSONObject object = new JSONObject(
                    new String(out.toByteArray(), StandardCharsets.UTF_8));
            GameConfig config = new GameConfig();
            config.mrpPath = object.optString("mrpPath", "");
            config.fileName = object.optString("fileName", "");
            config.gameName = object.optString("gameName", "");
            config.screenWidth = AppSettings.clampSize(object.optInt("screenWidth",
                    AppSettings.DEFAULT_SCREEN_WIDTH));
            config.screenHeight = AppSettings.clampSize(object.optInt("screenHeight",
                    AppSettings.DEFAULT_SCREEN_HEIGHT));
            config.orientation = clamp(object.optInt("orientation",
                    AppSettings.ORIENTATION_PORTRAIT),
                    AppSettings.ORIENTATION_PORTRAIT, AppSettings.ORIENTATION_AUTO);
            config.displayMode = clamp(object.optInt("displayMode",
                    AppSettings.DISPLAY_FIT_TOP),
                    AppSettings.DISPLAY_FIT_TOP, AppSettings.DISPLAY_CROP);
            config.speedPercent = AppSettings.clampSpeed(
                    object.optInt("speedPercent", 100));
            config.memoryMb = clamp(object.optInt("memoryMb", 8), 2, 128);
            config.keypadMode = clamp(object.optInt("keypadMode", KeypadView.MODE_FULL),
                    KeypadView.MODE_HIDDEN, KeypadView.MODE_FULL_SWAPPED);
            config.keypadOpacity = clamp(object.optInt("keypadOpacity", 255), 20, 255);
            config.keypadScaleCustom = clamp(object.optInt("keypadScaleCustom", 100), 50, 180);
            config.keypadLayoutFull = object.optString("keypadLayoutFull", "");
            config.keypadLayoutFullSwapped = object.optString(
                    "keypadLayoutFullSwapped", "");
            config.keypadLayoutSimple = object.optString("keypadLayoutSimple", "");
            config.keypadLayoutT9 = object.optString("keypadLayoutT9", "");
            config.keypadLayoutCustom = object.optString("keypadLayoutCustom", "");
            config.soundEnabled = object.optBoolean("soundEnabled", true);
            config.smoothScaling = object.optBoolean("smoothScaling", false);
            config.showFps = object.optBoolean("showFps", false);
            config.keepScreenOn = object.optBoolean("keepScreenOn", true);
            config.updatedAt = object.optLong("updatedAt", 0L);
            config.configPath = file.getAbsolutePath();
            config.configExists = true;
            return config;
        } catch (Exception ignored) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("version", VERSION);
        object.put("mrpPath", mrpPath == null ? "" : mrpPath);
        object.put("fileName", fileName == null ? "" : fileName);
        object.put("gameName", gameName == null ? "" : gameName);
        object.put("screenWidth", screenWidth);
        object.put("screenHeight", screenHeight);
        object.put("orientation", orientation);
        object.put("displayMode", displayMode);
        object.put("speedPercent", speedPercent);
        object.put("memoryMb", memoryMb);
        object.put("keypadMode", keypadMode);
        object.put("keypadOpacity", keypadOpacity);
        object.put("keypadScaleCustom", keypadScaleCustom);
        object.put("keypadLayoutFull", keypadLayoutFull == null ? "" : keypadLayoutFull);
        object.put("keypadLayoutFullSwapped",
                keypadLayoutFullSwapped == null ? "" : keypadLayoutFullSwapped);
        object.put("keypadLayoutSimple", keypadLayoutSimple == null ? "" : keypadLayoutSimple);
        object.put("keypadLayoutT9", keypadLayoutT9 == null ? "" : keypadLayoutT9);
        object.put("keypadLayoutCustom", keypadLayoutCustom == null ? "" : keypadLayoutCustom);
        object.put("soundEnabled", soundEnabled);
        object.put("smoothScaling", smoothScaling);
        object.put("showFps", showFps);
        object.put("keepScreenOn", keepScreenOn);
        object.put("updatedAt", updatedAt);
        return object;
    }

    /**
     * Writes the JSON file atomically.  Any failure is reported through the
     * return value; the in-memory configuration remains usable either way.
     */
    public synchronized boolean save(Context context) {
        if (context == null) {
            return false;
        }
        File file = configPath == null || configPath.length() == 0
                ? GameConfigStore.configFile(context, mrpPath)
                : new File(configPath);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false;
        }
        updatedAt = System.currentTimeMillis();
        File temp = new File(parent, file.getName() + ".tmp");
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(temp);
            out.write(toJson().toString(2).getBytes(StandardCharsets.UTF_8));
            out.close();
            out = null;
            if (!temp.renameTo(file)) {
                file.delete();
                if (!temp.renameTo(file)) {
                    temp.delete();
                    return false;
                }
            }
            configPath = file.getAbsolutePath();
            configExists = true;
            return true;
        } catch (Exception ignored) {
            temp.delete();
            return false;
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public String getKeypadLayout(int mode) {
        String value;
        if (mode == KeypadView.MODE_SIMPLE) {
            value = keypadLayoutSimple;
        } else if (mode == KeypadView.MODE_T9) {
            value = keypadLayoutT9;
        } else if (mode == KeypadView.MODE_FULL_SWAPPED) {
            value = keypadLayoutFullSwapped;
        } else if (mode == KeypadView.MODE_CUSTOM) {
            value = keypadLayoutCustom;
        } else {
            value = keypadLayoutFull;
        }
        return value == null ? "" : value;
    }

    public void setKeypadLayout(int mode, String layout) {
        if (mode == KeypadView.MODE_SIMPLE) {
            keypadLayoutSimple = layout == null ? "" : layout;
        } else if (mode == KeypadView.MODE_T9) {
            keypadLayoutT9 = layout == null ? "" : layout;
        } else if (mode == KeypadView.MODE_FULL_SWAPPED) {
            keypadLayoutFullSwapped = layout == null ? "" : layout;
        } else if (mode == KeypadView.MODE_CUSTOM) {
            keypadLayoutCustom = layout == null ? "" : layout;
        } else {
            keypadLayoutFull = layout == null ? "" : layout;
        }
    }

    public void copySettingsFrom(GameConfig other) {
        if (other == null) {
            return;
        }
        screenWidth = other.screenWidth;
        screenHeight = other.screenHeight;
        orientation = other.orientation;
        displayMode = other.displayMode;
        speedPercent = other.speedPercent;
        memoryMb = other.memoryMb;
        keypadMode = other.keypadMode;
        keypadOpacity = other.keypadOpacity;
        keypadScaleCustom = other.keypadScaleCustom;
        keypadLayoutFull = other.keypadLayoutFull;
        keypadLayoutFullSwapped = other.keypadLayoutFullSwapped;
        keypadLayoutSimple = other.keypadLayoutSimple;
        keypadLayoutT9 = other.keypadLayoutT9;
        keypadLayoutCustom = other.keypadLayoutCustom;
        soundEnabled = other.soundEnabled;
        smoothScaling = other.smoothScaling;
        showFps = other.showFps;
        keepScreenOn = other.keepScreenOn;
    }

    private static int clamp(int value, int min, int max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }
}
