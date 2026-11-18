package com.mrpbox.emulator;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 统一创建圆角背景、文字、按钮、分割线和容器。 */
public final class UiKit {
    private UiKit() {
    }

    public static GradientDrawable rounded(Context context, int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(AppDimens.dp(context, radiusDp));
        return drawable;
    }

    public static GradientDrawable roundedStroke(Context context, int color,
                                                 int radiusDp, int strokeColor) {
        GradientDrawable drawable = rounded(context, color, radiusDp);
        drawable.setStroke(AppDimens.dp(context, 1), strokeColor);
        return drawable;
    }

    public static TextView text(Context context, String text, int sp, int color,
                                boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return view;
    }

    public static TextView button(Context context, String text, boolean primary,
                                  int heightDp, View.OnClickListener listener) {
        AppTheme.Palette palette = AppTheme.palette(context);
        TextView button = text(context, text, AppDimens.TEXT_L,
                primary ? Color.WHITE : palette.accent, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(AppDimens.dp(context, 18), 0,
                AppDimens.dp(context, 18), 0);
        button.setBackground(rounded(context,
                primary ? palette.accent : palette.accentSoft,
                AppDimens.RADIUS_M));
        button.setClickable(true);
        button.setOnClickListener(listener);
        button.setMinimumHeight(AppDimens.dp(context, heightDp));
        return button;
    }

    public static View divider(Context context, int color, int leftDp, int rightDp) {
        View line = new View(context);
        line.setBackgroundColor(color);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, AppDimens.dp(context, 1)));
        params.setMargins(AppDimens.dp(context, leftDp), 0,
                AppDimens.dp(context, rightDp), 0);
        line.setLayoutParams(params);
        return line;
    }

    public static LinearLayout vertical(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    public static LinearLayout horizontal(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    public static LinearLayout.LayoutParams weighted(float weight) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight);
    }
}
