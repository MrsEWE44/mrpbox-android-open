package com.mrpbox.emulator;

import android.app.Activity;
import android.text.InputType;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Shared resolution preset + custom-size picker. */
public final class ResolutionDialog {
    public interface Listener {
        void onResolutionSelected(int width, int height);
    }

    private ResolutionDialog() {
    }

    public static void show(final Activity activity, int currentWidth, int currentHeight,
                            final Listener listener) {
        final int[][] presets = AppSettings.RESOLUTION_PRESETS;
        final String[] names = new String[presets.length + 1];
        int checked = -1;
        for (int i = 0; i < presets.length; i++) {
            names[i] = AppSettings.resolutionName(presets[i][0], presets[i][1]);
            if (presets[i][0] == currentWidth && presets[i][1] == currentHeight) {
                checked = i;
            }
        }
        names[presets.length] = AppText.Speed.CUSTOM_BUTTON;
        if (checked < 0) {
            checked = presets.length;
        }

        AppDialog.showChoice(activity, AppText.Config.RESOLUTION,
                AppText.Options.RESOLUTION_HINT,
                names, checked, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        if (which == presets.length) {
                            showCustom(activity, currentWidth, currentHeight, listener);
                        } else {
                            listener.onResolutionSelected(
                                    presets[which][0], presets[which][1]);
                        }
                    }
                });
    }

    private static void showCustom(final Activity activity, int currentWidth,
                                   int currentHeight, final Listener listener) {
        AppTheme.Palette palette = AppTheme.palette(activity);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, SettingsUi.dp(activity, 4), 0, 0);

        TextView hint = new TextView(activity);
        hint.setText(AppText.Glue.WIDTH_RANGE_PREFIX + AppSettings.MIN_SCREEN_SIZE
                + "–" + AppSettings.MAX_SCREEN_SIZE + AppText.Glue.PIXEL_SUFFIX);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setTextColor(palette.sub);
        hint.setPadding(0, 0, 0, SettingsUi.dp(activity, 8));
        box.addView(hint);

        final EditText widthInput = field(activity, AppText.Options.WIDTH, currentWidth);
        box.addView(widthInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final EditText heightInput = field(activity, AppText.Options.HEIGHT, currentHeight);
        LinearLayout.LayoutParams heightParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heightParams.topMargin = SettingsUi.dp(activity, 8);
        box.addView(heightInput, heightParams);

        new AppDialog.Builder(activity)
                .title(AppText.Options.CUSTOM_RESOLUTION)
                .subtitle(AppText.Options.RESOLUTION_INPUT_HINT)
                .content(box)
                .negative(AppText.CANCEL, null)
                .positive(AppText.APPLY, new Runnable() {
                    @Override
                    public void run() {
                        try {
                            int width = Integer.parseInt(
                                    widthInput.getText().toString().trim());
                            int height = Integer.parseInt(
                                    heightInput.getText().toString().trim());
                            if (width < AppSettings.MIN_SCREEN_SIZE
                                    || width > AppSettings.MAX_SCREEN_SIZE
                                    || height < AppSettings.MIN_SCREEN_SIZE
                                    || height > AppSettings.MAX_SCREEN_SIZE) {
                                Toast.makeText(activity, AppText.Options.RESOLUTION_OUT_OF_RANGE,
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }
                            listener.onResolutionSelected(width, height);
                        } catch (NumberFormatException e) {
                            Toast.makeText(activity, AppText.Speed.INVALID_NUMBER,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private static EditText field(Activity activity, String hint, int value) {
        AppTheme.Palette palette = AppTheme.palette(activity);
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(hint);
        input.setText(String.valueOf(value));
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        input.setTextColor(palette.text);
        input.setHintTextColor(palette.muted);
        input.setPadding(SettingsUi.dp(activity, 14), SettingsUi.dp(activity, 10),
                SettingsUi.dp(activity, 14), SettingsUi.dp(activity, 10));
        input.setBackground(UiKit.roundedStroke(activity, palette.fieldBg,
                AppDimens.RADIUS_M, palette.fieldStroke));
        return input;
    }
}
