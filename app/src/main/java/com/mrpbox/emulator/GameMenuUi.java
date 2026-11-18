package com.mrpbox.emulator;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 游戏内「≡」菜单和「更多」菜单的公共行组件。 */
public final class GameMenuUi {
    private GameMenuUi() {
    }

    public static void addHeader(Context context, LinearLayout panel, String title,
                                 String subtitle, AppTheme.Palette palette,
                                 View.OnClickListener closeListener) {
        LinearLayout box = UiKit.vertical(context);
        box.setPadding(AppDimens.dp(context, 12), AppDimens.dp(context, 8),
                AppDimens.dp(context, 8), AppDimens.dp(context, 8));

        LinearLayout row = UiKit.horizontal(context);
        TextView titleView = UiKit.text(context, title, 17, palette.text, true);
        row.addView(titleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = UiKit.text(context, "×", 22, palette.sub, false);
        close.setGravity(Gravity.CENTER);
        close.setPadding(AppDimens.dp(context, 8), 0, AppDimens.dp(context, 4), 0);
        close.setOnClickListener(closeListener);
        row.addView(close, new LinearLayout.LayoutParams(
                AppDimens.dp(context, 34), AppDimens.dp(context, 34)));
        box.addView(row);

        if (subtitle != null && subtitle.length() > 0) {
            TextView subtitleView = UiKit.text(context, subtitle, AppDimens.TEXT_S,
                    palette.sub, false);
            subtitleView.setSingleLine(true);
            subtitleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            subtitleView.setPadding(0, AppDimens.dp(context, 2), 0, 0);
            box.addView(subtitleView);
        }
        panel.addView(box, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public static void addItem(Context context, LinearLayout panel, String title,
                               String value, AppTheme.Palette palette,
                               View.OnClickListener listener) {
        LinearLayout row = UiKit.horizontal(context);
        row.setPadding(AppDimens.dp(context, 13), AppDimens.dp(context, 9),
                AppDimens.dp(context, 10), AppDimens.dp(context, 9));
        row.setClickable(true);
        row.setOnClickListener(listener);

        TextView titleView = UiKit.text(context, title, 15, palette.text, false);
        row.addView(titleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView valueView = UiKit.text(context, value == null ? "" : value,
                AppDimens.TEXT_S, palette.sub, false);
        valueView.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        valueView.setPadding(AppDimens.dp(context, 8), 0,
                AppDimens.dp(context, 4), 0);
        row.addView(valueView);

        TextView chevron = UiKit.text(context, "›", 20, palette.muted, false);
        chevron.setGravity(Gravity.CENTER);
        row.addView(chevron, new LinearLayout.LayoutParams(
                AppDimens.dp(context, 18), AppDimens.dp(context, 32)));

        panel.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public static void addDivider(Context context, LinearLayout panel,
                                  AppTheme.Palette palette) {
        panel.addView(UiKit.divider(context, palette.divider, 13, 13));
    }
}
