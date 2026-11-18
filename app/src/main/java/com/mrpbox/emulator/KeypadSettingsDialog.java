package com.mrpbox.emulator;

import android.app.Activity;

/** 「键」按钮弹出的按键设置入口，MRP 与 J2ME 共用。 */
public final class KeypadSettingsDialog {
    public interface Listener {
        String modeLabel();

        String scaleLabel();

        String opacityLabel();

        void chooseLayout();

        void editLayout();

        void chooseScale();

        void chooseOpacity();

        void saveLayout();

        void resetLayout();
    }

    private KeypadSettingsDialog() {
    }

    public static void show(final Activity activity, final Listener listener) {
        new AppDialog.Builder(activity)
                .title(AppText.KEYPAD_SETTINGS)
                .subtitle(AppText.KEYPAD_SUBTITLE)
                .item(AppText.CHOOSE_LAYOUT, listener.modeLabel(), new Runnable() {
                    @Override
                    public void run() {
                        listener.chooseLayout();
                    }
                })
                .item(AppText.EDIT_CUSTOM_LAYOUT, AppText.Keypad.EDIT_HINT, new Runnable() {
                    @Override
                    public void run() {
                        listener.editLayout();
                    }
                })
                .item(AppText.KEYPAD_SCALE, listener.scaleLabel(), new Runnable() {
                    @Override
                    public void run() {
                        listener.chooseScale();
                    }
                })
                .item(AppText.KEYPAD_OPACITY, listener.opacityLabel(), new Runnable() {
                    @Override
                    public void run() {
                        listener.chooseOpacity();
                    }
                })
                .item(AppText.SAVE_LAYOUT, AppText.Keypad.SAVE_NOW, new Runnable() {
                    @Override
                    public void run() {
                        listener.saveLayout();
                    }
                })
                .item(AppText.RESET_LAYOUT, AppText.Keypad.RESTORE_TEMPLATE, new Runnable() {
                    @Override
                    public void run() {
                        listener.resetLayout();
                    }
                })
                .negative(AppText.CLOSE, null)
                .show();
    }

    public static void showSingleKey(Activity activity, final KeypadView keypadView,
                                     final int code, String label, int scalePercent) {
        AppDialog.showSlider(activity, AppText.SINGLE_KEY_SCALE, AppText.Keypad.KEY_PREFIX + label,
                40, 220, 1, scalePercent, "%", false,
                AppText.SINGLE_KEY_SCALE_NOTE, AppText.RESTORE_DEFAULT,
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        keypadView.setKeyScale(code, value);
                    }
                },
                null,
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        keypadView.setKeyScale(code, 100);
                    }
                });
    }
}
