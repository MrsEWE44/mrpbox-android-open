package com.mrpbox.emulator;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.Window;

/**
 * 自绘主题系统：不依赖 Android 10 的系统深色模式，Android 5.1 起可用。
 * 所有界面、弹窗、卡片和系统栏都从这里取色。
 */
public final class AppTheme {
    private static final String PREFS = "mrpbox_theme";
    private static final String KEY_MODE = "mode";
    private static final String KEY_LEGACY_DARK = "dark";

    public enum Mode {
        LIGHT,
        DARK,
        SYSTEM
    }

    public static final class Palette {
        public final boolean dark;
        public final int bg;
        public final int card;
        public final int cardStroke;
        public final int text;
        public final int sub;
        public final int muted;
        public final int accent;
        public final int accentSoft;
        public final int divider;
        public final int fieldBg;
        public final int fieldStroke;
        public final int danger;
        public final int dangerBg;
        public final int errorText;
        public final int warnText;
        public final int warnBg;
        public final int scrim;
        public final int statusBar;
        public final int navigationBar;
        public final boolean lightSystemIcons;

        Palette(boolean dark, int bg, int card, int cardStroke, int text, int sub,
                int muted, int accent, int accentSoft, int divider, int fieldBg,
                int fieldStroke, int danger, int dangerBg, int errorText,
                int warnText, int warnBg, int scrim, int statusBar, int navigationBar,
                boolean lightSystemIcons) {
            this.dark = dark;
            this.bg = bg;
            this.card = card;
            this.cardStroke = cardStroke;
            this.text = text;
            this.sub = sub;
            this.muted = muted;
            this.accent = accent;
            this.accentSoft = accentSoft;
            this.divider = divider;
            this.fieldBg = fieldBg;
            this.fieldStroke = fieldStroke;
            this.danger = danger;
            this.dangerBg = dangerBg;
            this.errorText = errorText;
            this.warnText = warnText;
            this.warnBg = warnBg;
            this.scrim = scrim;
            this.statusBar = statusBar;
            this.navigationBar = navigationBar;
            this.lightSystemIcons = lightSystemIcons;
        }
    }

    private static final Palette LIGHT = new Palette(
            false,
            0xFFF3F5F9, // bg
            0xFFFFFFFF, // card
            0xFFE9EDF2, // card stroke
            0xFF1F2937, // text
            0xFF6B7280, // sub
            0xFF9CA3AF, // muted
            0xFF1565C0, // accent
            0xFFEEF2FF, // accent soft
            0xFFEEF0F4, // divider
            0xFFF7F8FA, // field bg
            0xFFDDE3EC, // field stroke
            0xFFB91C1C, // danger
            0xFFFFF7F7, // danger bg
            0xFF7F1D1D, // error text
            0xFF8A5A00, // warning text
            0xFFFFF3E0, // warning bg
            0x66000000, // scrim
            0xFFFFFFFF, // status bar
            0xFFF3F5F9, // navigation bar
            true);

    private static final Palette DARK = new Palette(
            true,
            0xFF12151C, // bg
            0xFF1B2029, // card
            0xFF2C3340, // card stroke
            0xFFE8EDF5, // text
            0xFFA9B3C1, // sub
            0xFF7D8798, // muted
            0xFF6BA6FF, // accent
            0xFF22314A, // accent soft
            0xFF2A313C, // divider
            0xFF151A22, // field bg
            0xFF39424F, // field stroke
            0xFFFF7B7B, // danger
            0xFF2A1719, // danger bg
            0xFFFFB4B4, // error text
            0xFFFFC66D, // warning text
            0xFF33260F, // warning bg
            0xB3000000, // scrim
            0xFF12151C, // status bar
            0xFF0E1117, // navigation bar
            false);

    private AppTheme() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static Mode getMode(Context context) {
        SharedPreferences p = prefs(context);
        String value = p.getString(KEY_MODE, null);
        if ("dark".equals(value)) {
            return Mode.DARK;
        }
        if ("light".equals(value)) {
            return Mode.LIGHT;
        }
        if ("system".equals(value)) {
            return Mode.SYSTEM;
        }
        // Migrate the old boolean setting.  "false" becomes follow-system so
        // users on Android 10+ pick up dark mode automatically.
        if (p.contains(KEY_LEGACY_DARK)) {
            return p.getBoolean(KEY_LEGACY_DARK, false) ? Mode.DARK : Mode.SYSTEM;
        }
        return Mode.SYSTEM;
    }

    public static void setMode(Context context, Mode mode) {
        prefs(context).edit()
                .putString(KEY_MODE, mode == Mode.DARK ? "dark"
                        : mode == Mode.LIGHT ? "light" : "system")
                .remove(KEY_LEGACY_DARK)
                .apply();
    }

    /** True when the system currently reports night mode (Android 10+). */
    public static boolean isSystemDark(Context context) {
        int mode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static boolean isDark(Context context) {
        Mode mode = getMode(context);
        if (mode == Mode.DARK) {
            return true;
        }
        if (mode == Mode.LIGHT) {
            return false;
        }
        return isSystemDark(context);
    }

    /** Resolves the effective dark state using a configuration supplied by the system. */
    public static boolean isDark(Context context, Configuration configuration) {
        Mode mode = getMode(context);
        if (mode == Mode.DARK) {
            return true;
        }
        if (mode == Mode.LIGHT) {
            return false;
        }
        int night = configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    public static Palette palette(boolean dark) {
        return dark ? DARK : LIGHT;
    }

    public static void setDark(Context context, boolean dark) {
        setMode(context, dark ? Mode.DARK : Mode.LIGHT);
    }

    public static Palette palette(Context context) {
        return isDark(context) ? DARK : LIGHT;
    }

    public static String name(Context context) {
        Mode mode = getMode(context);
        if (mode == Mode.DARK) {
            return AppText.THEME_DARK_SHORT;
        }
        if (mode == Mode.LIGHT) {
            return AppText.THEME_LIGHT_SHORT;
        }
        return AppText.THEME_SYSTEM;
    }

    /** Applies a matching status/navigation bar on Android 5.1 and newer. */
    public static void applySystemBars(Activity activity) {
        Palette p = palette(activity);
        Window window = activity.getWindow();
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if (Build.VERSION.SDK_INT >= 23) {
            window.setStatusBarColor(p.statusBar);
            if (p.lightSystemIcons) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
        } else {
            window.setStatusBarColor(p.dark ? 0xFF0B0E14 : 0xFF1565C0);
        }
        if (Build.VERSION.SDK_INT >= 26) {
            window.setNavigationBarColor(p.navigationBar);
            if (p.lightSystemIcons) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        } else {
            window.setNavigationBarColor(Color.BLACK);
        }
        window.getDecorView().setSystemUiVisibility(flags);
    }
}
