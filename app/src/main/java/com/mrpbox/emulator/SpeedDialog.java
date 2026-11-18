package com.mrpbox.emulator;

import android.app.Activity;
import android.text.InputType;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Speed picker used by both the global settings and every per-MRP config.
 *
 * <p>The slider covers 25% - 2000% (0.25x - 20x).  The "自定义" button opens a
 * numeric multiplier input so values such as 10x or 12.5x can be entered
 * directly without being limited to slider steps.</p>
 */
public final class SpeedDialog {
    public interface Listener {
        void onSpeedSelected(int percent);
    }

    private SpeedDialog() {
    }

    public static void show(final Activity activity, int current, final Listener listener) {
        int value = AppSettings.clampSpeed(current);
        SliderDialog.show(activity, AppText.Speed.TITLE,
                AppSettings.MIN_SPEED_PERCENT, AppSettings.MAX_SPEED_PERCENT, 5,
                value, "%", false,
                AppText.Speed.NOTE1
                        + AppText.Speed.NOTE2,
                AppText.Speed.CUSTOM_BUTTON,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int selected) {
                        showCustom(activity, selected, listener);
                    }
                },
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int selected) {
                        listener.onSpeedSelected(selected);
                    }
                });
    }

    private static void showCustom(final Activity activity, int current,
                                   final Listener listener) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(SettingsUi.dp(activity, 22), SettingsUi.dp(activity, 10),
                SettingsUi.dp(activity, 22), SettingsUi.dp(activity, 4));

        TextView hint = new TextView(activity);
        hint.setText(AppText.Speed.INPUT_HINT_EXACT
                + AppText.Speed.RANGE_PREFIX
                + formatMultiplier(AppSettings.MIN_SPEED_PERCENT) + "～"
                + formatMultiplier(AppSettings.MAX_SPEED_PERCENT) + AppText.Speed.INPUT_HINT2);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setTextColor(AppTheme.palette(activity).sub);
        hint.setLineSpacing(SettingsUi.dp(activity, 1), 1f);
        box.addView(hint);

        final EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint(AppText.Speed.INPUT_EXAMPLE);
        input.setText(formatMultiplier(current));
        input.setSelectAllOnFocus(true);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        input.setTextColor(AppTheme.palette(activity).text);
        input.setHintTextColor(AppTheme.palette(activity).muted);
        input.setPadding(SettingsUi.dp(activity, 14), SettingsUi.dp(activity, 10),
                SettingsUi.dp(activity, 14), SettingsUi.dp(activity, 10));
        android.graphics.drawable.GradientDrawable field =
                new android.graphics.drawable.GradientDrawable();
        field.setColor(AppTheme.palette(activity).fieldBg);
        field.setCornerRadius(SettingsUi.dp(activity, 12));
        field.setStroke(SettingsUi.dp(activity, 1),
                AppTheme.palette(activity).fieldStroke);
        input.setBackground(field);
        box.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AppDialog.Builder(activity)
                .title(AppText.Speed.CUSTOM_TITLE)
                .subtitle(AppText.Speed.INPUT_SUBTITLE)
                .content(box)
                .negative(AppText.CANCEL, null)
                .positive(AppText.APPLY, new Runnable() {
                    @Override
                    public void run() {
                        String text = input.getText().toString().trim()
                                .replace(',', '.');
                        try {
                            float multiplier = Float.parseFloat(text);
                            int percent = Math.round(multiplier * 100f);
                            if (percent < AppSettings.MIN_SPEED_PERCENT
                                    || percent > AppSettings.MAX_SPEED_PERCENT) {
                                Toast.makeText(activity,
                                        AppText.Speed.OUT_OF_RANGE
                                                + formatMultiplier(AppSettings.MIN_SPEED_PERCENT)
                                                + "～"
                                                + formatMultiplier(AppSettings.MAX_SPEED_PERCENT)
                                                + AppText.Speed.OUT_OF_RANGE2,
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            listener.onSpeedSelected(percent);
                        } catch (NumberFormatException e) {
                            Toast.makeText(activity, AppText.Speed.INVALID_NUMBER,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private static String formatMultiplier(int percent) {
        float value = percent / 100f;
        if (value == Math.round(value)) {
            return String.valueOf(Math.round(value));
        }
        return String.format(Locale.US, "%.2f", value);
    }
}
