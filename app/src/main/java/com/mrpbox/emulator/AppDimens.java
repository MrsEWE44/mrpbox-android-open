package com.mrpbox.emulator;

import android.content.Context;

/** 统一管理界面尺寸、间距、圆角和字号。 */
public final class AppDimens {
    public static final int GAP_XS = 4;
    public static final int GAP_S = 6;
    public static final int GAP_M = 8;
    public static final int GAP_L = 12;
    public static final int GAP_XL = 16;
    public static final int GAP_XXL = 20;
    public static final int GAP_XXXL = 24;

    public static final int RADIUS_S = 10;
    public static final int RADIUS_M = 12;
    public static final int RADIUS_L = 16;
    public static final int RADIUS_XL = 18;

    public static final int TEXT_XS = 10;
    public static final int TEXT_S = 11;
    public static final int TEXT_M = 12;
    public static final int TEXT_N = 13;
    public static final int TEXT_L = 14;
    public static final int TEXT_XL = 15;
    public static final int TEXT_TITLE = 19;
    public static final int TEXT_HEADER = 20;

    public static final int BUTTON_HEIGHT = 44;
    public static final int BUTTON_HEIGHT_SMALL = 38;

    private AppDimens() {
    }

    public static int dp(Context context, int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }
}
