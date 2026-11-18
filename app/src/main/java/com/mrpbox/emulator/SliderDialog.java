package com.mrpbox.emulator;

import android.app.Activity;

/** Reusable slider dialog shared by the global and per-game settings screens. */
public final class SliderDialog {
    public interface Listener {
        void onValue(int value);
    }

    private SliderDialog() {
    }

    public static void show(Activity activity, String title, int min, int max, int step,
                            int current, String suffix, boolean opacityScale, String note,
                            Listener listener) {
        show(activity, title, min, max, step, current, suffix, opacityScale, note,
                null, null, listener);
    }

    /**
     * @param neutralText     optional third button (for example "恢复默认")
     * @param neutralListener receives the currently selected value
     */
    public static void show(Activity activity, String title, int min, int max, int step,
                            int current, final String suffix, final boolean opacityScale,
                            String note, String neutralText, final Listener neutralListener,
                            final Listener listener) {
        AppDialog.showSlider(activity, title, null, min, max, step, current, suffix,
                opacityScale, note, neutralText, null,
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        if (listener != null) {
                            listener.onValue(value);
                        }
                    }
                },
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        if (neutralListener != null) {
                            neutralListener.onValue(value);
                        }
                    }
                });
    }
}
