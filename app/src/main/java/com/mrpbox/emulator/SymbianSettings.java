package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Global display / control parameters of the bundled Symbian (EKA2L1) runtime.
 *
 * <p>These values are shared by every Symbian app; the virtual keypad layout
 * itself is stored by {@link KeypadView} so it is identical to the MRP and
 * J2ME runtimes.</p>
 */
public final class SymbianSettings {
    private static final String PREFS = "mrpbox_symbian";

    // Scale types, matching EKA2L1's screen-scale entries.
    public static final int SCALE_FILL = 0;
    public static final int SCALE_FIT = 1;
    public static final int SCALE_NONE = 2;

    private static final String KEY_SCALE_TYPE = "scale_type";
    private static final String KEY_SCALE_RATIO = "scale_ratio";
    private static final String KEY_GRAVITY = "gravity";
    private static final String KEY_ORIENTATION = "orientation";
    private static final String KEY_TOUCH = "touch_input";
    private static final String KEY_VIBRATION = "vibration";
    private static final String KEY_SHOW_BUILTIN = "show_builtin_apps";
    private static final String KEY_DEVICE = "device_index";
    private static final String KEY_BACKGROUND = "background_color";

    private SymbianSettings() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getScaleType(Context context) {
        int value = prefs(context).getInt(KEY_SCALE_TYPE, SCALE_FIT);
        return value < SCALE_FILL || value > SCALE_NONE ? SCALE_FIT : value;
    }

    public static void setScaleType(Context context, int value) {
        if (value < SCALE_FILL || value > SCALE_NONE) {
            value = SCALE_FIT;
        }
        prefs(context).edit().putInt(KEY_SCALE_TYPE, value).apply();
    }

    public static String scaleTypeName(int value) {
        switch (value) {
            case SCALE_FILL:
                return AppText.Symbian.SCALE_FILL;
            case SCALE_NONE:
                return AppText.Symbian.SCALE_NONE;
            case SCALE_FIT:
            default:
                return AppText.Symbian.SCALE_FIT;
        }
    }

    public static int getScaleRatio(Context context) {
        return clamp(prefs(context).getInt(KEY_SCALE_RATIO, 100), 50, 200);
    }

    public static void setScaleRatio(Context context, int value) {
        prefs(context).edit().putInt(KEY_SCALE_RATIO, clamp(value, 50, 200)).apply();
    }

    /** 0 left, 1 top, 2 center, 3 right, 4 bottom (EKA2L1 order). */
    public static int getGravity(Context context) {
        // Default to top like the MRP / J2ME players: on tall screens a
        // centred 3:4 Symbian screen leaves a large black band above it.
        int value = prefs(context).getInt(KEY_GRAVITY, 1);
        return clamp(value, 0, 4);
    }

    public static void setGravity(Context context, int value) {
        prefs(context).edit().putInt(KEY_GRAVITY, clamp(value, 0, 4)).apply();
    }

    public static int getOrientation(Context context) {
        int value = prefs(context).getInt(KEY_ORIENTATION, AppSettings.ORIENTATION_PORTRAIT);
        if (value < AppSettings.ORIENTATION_PORTRAIT || value > AppSettings.ORIENTATION_AUTO) {
            return AppSettings.ORIENTATION_PORTRAIT;
        }
        return value;
    }

    public static void setOrientation(Context context, int value) {
        prefs(context).edit().putInt(KEY_ORIENTATION, value).apply();
    }

    public static boolean isTouchInput(Context context) {
        return prefs(context).getBoolean(KEY_TOUCH, false);
    }

    public static void setTouchInput(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_TOUCH, value).apply();
    }

    public static boolean isVibration(Context context) {
        return prefs(context).getBoolean(KEY_VIBRATION, true);
    }

    public static void setVibration(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_VIBRATION, value).apply();
    }

    public static boolean isShowBuiltinApps(Context context) {
        return prefs(context).getBoolean(KEY_SHOW_BUILTIN, false);
    }

    public static void setShowBuiltinApps(Context context, boolean value) {
        prefs(context).edit().putBoolean(KEY_SHOW_BUILTIN, value).apply();
    }

    public static int getDeviceIndex(Context context) {
        return Math.max(0, prefs(context).getInt(KEY_DEVICE, 0));
    }

    public static void setDeviceIndex(Context context, int value) {
        prefs(context).edit().putInt(KEY_DEVICE, Math.max(0, value)).apply();
    }

    public static int getBackgroundColor(Context context) {
        return prefs(context).getInt(KEY_BACKGROUND, 0xFF000000);
    }

    public static void setBackgroundColor(Context context, int value) {
        prefs(context).edit().putInt(KEY_BACKGROUND, value).apply();
    }

    public static void reset(Context context) {
        prefs(context).edit().clear().apply();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
