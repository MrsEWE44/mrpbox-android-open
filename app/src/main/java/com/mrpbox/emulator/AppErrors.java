package com.mrpbox.emulator;

import android.app.Activity;

/** 统一把异常转成可复制的错误弹窗。 */
public final class AppErrors {
    private AppErrors() {
    }

    public static void report(final Activity activity, final String title,
                              final Throwable error) {
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (!activity.isFinishing()) {
                    ErrorDialog.show(activity, title, error);
                }
            }
        });
    }

    public static void report(final Activity activity, final String title,
                              final String message) {
        if (activity == null) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (!activity.isFinishing()) {
                    ErrorDialog.showText(activity, title,
                            ErrorDialog.describe(activity, null)
                                    + "\n\n" + (message == null ? AppText.UNKNOWN_ERROR : message));
                }
            }
        });
    }
}
