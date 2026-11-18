package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;

/** Central storage for every user-visible emulator option. */
public final class AppSettings {
    public static final int DISPLAY_FIT_TOP = 0;
    public static final int DISPLAY_FIT_CENTER = 1;
    public static final int DISPLAY_STRETCH = 2;
    public static final int DISPLAY_CROP = 3;

    public static final int SORT_NAME = 0;
    public static final int SORT_RECENT = 1;
    public static final int SORT_SIZE = 2;

    public static final int ORIENTATION_PORTRAIT = 0;
    public static final int ORIENTATION_LANDSCAPE = 1;
    public static final int ORIENTATION_AUTO = 2;

    /** New MRP and Java games start at the classic feature-phone size. */
    public static final int DEFAULT_SCREEN_WIDTH = 240;
    public static final int DEFAULT_SCREEN_HEIGHT = 320;

    /** Old feature-phone screens never exceeded this size. */
    public static final int MIN_SCREEN_SIZE = 120;
    /* 480x800 is a common MRP resolution and some titles ship a 480ui.bin. */
    public static final int MAX_SCREEN_SIZE = 1280;

    /** 25% = 0.25x slow motion, 2000% = 20x fast forward. */
    public static final int MIN_SPEED_PERCENT = 25;
    public static final int MAX_SPEED_PERCENT = 2000;

    /**
     * Common MRP resolutions.  Only sizes that actually existed on the
     * original feature-phone / early Android hardware are listed; portrait
     * presets come first, followed by the matching landscape sizes.
     */
    public static final int[][] RESOLUTION_PRESETS = {
            {128, 128},
            {128, 160},
            {132, 176},
            {176, 220},
            {240, 320},
            {240, 400},
            {320, 480},
            {360, 640},
            {480, 640},
            {480, 800},
            {320, 240},
            {400, 240},
            {480, 320},
            {640, 360},
            {640, 480},
            {800, 480}
    };

    private static final String PREFS = "mrpbox_settings";
    private static final String KEY_DISPLAY_MODE = "display_mode";
    private static final String KEY_SMOOTH_SCALING = "smooth_scaling";
    private static final String KEY_SHOW_FPS = "show_fps";
    private static final String KEY_KEEP_SCREEN_ON = "keep_screen_on";
    private static final String KEY_SPEED = "speed_percent";
    private static final String KEY_MEMORY = "memory_mb";
    private static final String KEY_SOUND = "sound_enabled";
    private static final String KEY_CONFIRM_EXIT = "confirm_exit";
    private static final String KEY_SORT = "sort_mode";
    private static final String KEY_LAST_TAB = "last_tab";
    private static final String KEY_SCREEN_WIDTH = "screen_width";
    private static final String KEY_SCREEN_HEIGHT = "screen_height";
    private static final String KEY_ORIENTATION = "screen_orientation";
    private static final String KEY_OVERLAY_HIDE_SECONDS = "overlay_hide_seconds";

    private AppSettings() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Seconds without interaction before the floating game buttons hide. */
    public static int getOverlayHideSeconds(Context context) {
        return prefs(context).getInt(KEY_OVERLAY_HIDE_SECONDS, 3);
    }

    public static void setOverlayHideSeconds(Context context, int seconds) {
        prefs(context).edit().putInt(KEY_OVERLAY_HIDE_SECONDS,
                Math.max(0, seconds)).apply();
    }

    public static String overlayHideLabel(Context context) {
        int seconds = getOverlayHideSeconds(context);
        return seconds <= 0 ? AppText.Settings.OVERLAY_OFF
                : seconds + AppText.Settings.OVERLAY_SECONDS;
    }

    public static int getDisplayMode(Context context) {
        int value = prefs(context).getInt(KEY_DISPLAY_MODE, DISPLAY_FIT_TOP);
        return value < DISPLAY_FIT_TOP || value > DISPLAY_CROP ? DISPLAY_FIT_TOP : value;
    }

    public static void setDisplayMode(Context context, int value) {
        prefs(context).edit().putInt(KEY_DISPLAY_MODE, value).apply();
    }

    public static String displayModeName(int value) {
        switch (value) {
            case DISPLAY_FIT_CENTER:
                return AppText.Options.FIT_CENTER;
            case DISPLAY_STRETCH:
                return AppText.Options.STRETCH;
            case DISPLAY_CROP:
                return AppText.Options.CROP;
            case DISPLAY_FIT_TOP:
            default:
                return AppText.Options.FIT_TOP;
        }
    }

    public static boolean isSmoothScaling(Context context) {
        return prefs(context).getBoolean(KEY_SMOOTH_SCALING, false);
    }

    public static void setSmoothScaling(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_SMOOTH_SCALING, value).apply();
    }

    public static boolean isShowFps(Context context) {
        return prefs(context).getBoolean(KEY_SHOW_FPS, false);
    }

    public static void setShowFps(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_SHOW_FPS, value).apply();
    }

    public static boolean isKeepScreenOn(Context context) {
        return prefs(context).getBoolean(KEY_KEEP_SCREEN_ON, true);
    }

    public static void setKeepScreenOn(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply();
    }

    public static int getSpeedPercent(Context context) {
        return clampSpeed(prefs(context).getInt(KEY_SPEED, 100));
    }

    public static void setSpeedPercent(Context context, int value) {
        prefs(context).edit().putInt(KEY_SPEED, clampSpeed(value)).apply();
    }

    public static int clampSpeed(int value) {
        if (value < MIN_SPEED_PERCENT) {
            return MIN_SPEED_PERCENT;
        }
        if (value > MAX_SPEED_PERCENT) {
            return MAX_SPEED_PERCENT;
        }
        return value;
    }

    /** Shows both the percentage and a multiplier, for example "1000%（10×）". */
    public static String speedLabel(int percent) {
        int value = clampSpeed(percent);
        if (value >= 200 && value % 100 == 0) {
            return value + "%（" + (value / 100) + "×）";
        }
        return value + "%";
    }

    public static int getMemoryMb(Context context) {
        int value = prefs(context).getInt(KEY_MEMORY, 8);
        if (value < 2) {
            value = 2;
        } else if (value > 128) {
            value = 128;
        }
        return value;
    }

    public static void setMemoryMb(Context context, int value) {
        if (value < 2) {
            value = 2;
        } else if (value > 128) {
            value = 128;
        }
        prefs(context).edit().putInt(KEY_MEMORY, value).apply();
    }

    public static boolean isSoundEnabled(Context context) {
        return prefs(context).getBoolean(KEY_SOUND, true);
    }

    public static void setSoundEnabled(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_SOUND, value).apply();
    }

    public static boolean isConfirmExit(Context context) {
        return prefs(context).getBoolean(KEY_CONFIRM_EXIT, true);
    }

    public static void setConfirmExit(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_CONFIRM_EXIT, value).apply();
    }

    public static int getSortMode(Context context) {
        int value = prefs(context).getInt(KEY_SORT, SORT_NAME);
        return value < SORT_NAME || value > SORT_SIZE ? SORT_NAME : value;
    }

    public static void setSortMode(Context context, int value) {
        prefs(context).edit().putInt(KEY_SORT, value).apply();
    }

    public static String sortName(int value) {
        switch (value) {
            case SORT_RECENT:
                return AppText.Main.RECENT;
            case SORT_SIZE:
                return AppText.Main.FILE_SIZE;
            case SORT_NAME:
            default:
                return AppText.Main.GAME_NAME;
        }
    }

    public static int getLastTab(Context context) {
        int value = prefs(context).getInt(KEY_LAST_TAB, 0);
        return value == 1 ? 1 : 0;
    }

    public static void setLastTab(Context context, int value) {
        prefs(context).edit().putInt(KEY_LAST_TAB, value == 1 ? 1 : 0).apply();
    }

    // ------------------------------------------------------------------
    // Game resolution
    // ------------------------------------------------------------------

    public static int getScreenWidth(Context context) {
        return clampSize(prefs(context).getInt(KEY_SCREEN_WIDTH,
                DEFAULT_SCREEN_WIDTH));
    }

    public static int getScreenHeight(Context context) {
        return clampSize(prefs(context).getInt(KEY_SCREEN_HEIGHT,
                DEFAULT_SCREEN_HEIGHT));
    }

    public static void setScreenResolution(Context context, int width, int height) {
        width = clampSize(width);
        height = clampSize(height);
        prefs(context).edit()
                .putInt(KEY_SCREEN_WIDTH, width)
                .putInt(KEY_SCREEN_HEIGHT, height)
                .apply();
    }

    public static int clampSize(int value) {
        if (value < MIN_SCREEN_SIZE) {
            return MIN_SCREEN_SIZE;
        }
        if (value > MAX_SCREEN_SIZE) {
            return MAX_SCREEN_SIZE;
        }
        return value;
    }

    public static String resolutionName(int width, int height) {
        return width + " × " + height;
    }

    /** Converts the stored 0-255 keypad alpha into a readable percentage. */
    public static String opacityPercent(int raw) {
        return Math.round(raw * 100f / 255f) + "%";
    }

    public static String screenResolutionName(Context context) {
        return resolutionName(getScreenWidth(context), getScreenHeight(context));
    }

    public static int findResolutionPreset(Context context) {
        int width = getScreenWidth(context);
        int height = getScreenHeight(context);
        for (int i = 0; i < RESOLUTION_PRESETS.length; i++) {
            if (RESOLUTION_PRESETS[i][0] == width
                    && RESOLUTION_PRESETS[i][1] == height) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Screen orientation
    // ------------------------------------------------------------------

    public static int getOrientation(Context context) {
        int value = prefs(context).getInt(KEY_ORIENTATION, ORIENTATION_PORTRAIT);
        if (value < ORIENTATION_PORTRAIT || value > ORIENTATION_AUTO) {
            return ORIENTATION_PORTRAIT;
        }
        return value;
    }

    public static void setOrientation(Context context, int value) {
        if (value < ORIENTATION_PORTRAIT || value > ORIENTATION_AUTO) {
            value = ORIENTATION_PORTRAIT;
        }
        prefs(context).edit().putInt(KEY_ORIENTATION, value).apply();
    }

    public static String orientationName(int value) {
        switch (value) {
            case ORIENTATION_LANDSCAPE:
                return AppText.Options.LANDSCAPE;
            case ORIENTATION_AUTO:
                return AppText.Options.AUTO_ROTATE;
            case ORIENTATION_PORTRAIT:
            default:
                return AppText.Options.PORTRAIT;
        }
    }
}
