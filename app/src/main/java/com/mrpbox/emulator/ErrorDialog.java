package com.mrpbox.emulator;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.os.Build;
import android.util.Log;
import android.util.TypedValue;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 统一的完整错误信息弹窗，支持一键复制。 */
public final class ErrorDialog {
    private ErrorDialog() {
    }

    public static android.app.Dialog show(Activity activity, String title, Throwable error) {
        return showText(activity, title, describe(activity, error));
    }

    public static android.app.Dialog showText(Activity activity, String title, String text) {
        if (activity == null || activity.isFinishing()) {
            return null;
        }
        AppTheme.Palette palette = AppTheme.palette(activity);
        TextView info = new TextView(activity);
        info.setText(text);
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        info.setTextColor(palette.errorText);
        info.setTypeface(Typeface.MONOSPACE);
        info.setTextIsSelectable(true);
        info.setLineSpacing(activity.getResources().getDisplayMetrics().density * 2f, 1f);
        info.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        android.graphics.drawable.GradientDrawable bg =
                new android.graphics.drawable.GradientDrawable();
        bg.setColor(palette.dangerBg);
        bg.setCornerRadius(dp(activity, 12));
        bg.setStroke(dp(activity, 1), palette.dark ? 0xFF4A2A2A : 0xFFF1D4D4);
        info.setBackground(bg);

        final String copyText = text;
        return new AppDialog.Builder(activity)
                .title(title)
                .subtitle(AppText.ERROR_HINT)
                .content(info)
                .negative(AppText.CLOSE, null)
                .positive(AppText.COPY_ERROR, new Runnable() {
                    @Override
                    public void run() {
                        AppDialog.copyText(activity, AppText.Errors.CLIP_LABEL, copyText);
                    }
                })
                .show();
    }

    public static String describe(Activity activity, Throwable error) {
        StringBuilder sb = new StringBuilder();
        sb.append(AppText.Errors.TIME_LABEL)
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                        .format(new Date()))
                .append('\n');
        sb.append(AppText.Errors.APP_LABEL);
        try {
            PackageInfo info = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0);
            sb.append(info.versionName).append(" (").append(info.versionCode).append(")\n");
        } catch (Exception ignored) {
            sb.append("1.1.0 (8)\n");
        }
        sb.append(AppText.Errors.DEVICE_LABEL).append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        sb.append(AppText.Errors.SYSTEM_LABEL).append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n\n");
        if (error != null) {
            sb.append(Log.getStackTraceString(error));
        } else {
            sb.append(AppText.UNKNOWN_ERROR);
        }
        return sb.toString();
    }

    public static String describe(Throwable error) {
        StringBuilder sb = new StringBuilder();
        sb.append(AppText.Errors.TIME_LABEL)
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                        .format(new Date()))
                .append('\n');
        sb.append(AppText.Errors.DEVICE_LABEL).append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        sb.append(AppText.Errors.SYSTEM_LABEL).append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n\n");
        sb.append(error == null ? AppText.UNKNOWN_ERROR : Log.getStackTraceString(error));
        return sb.toString();
    }

    private static int dp(Activity activity, int value) {
        return Math.round(activity.getResources().getDisplayMetrics().density * value);
    }
}
