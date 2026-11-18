package com.mrpbox.emulator;

import android.os.Handler;
import android.os.Looper;
import android.view.View;

/**
 * Auto-hides the floating game-menu and keypad buttons when neither button has
 * been clicked for the configured period.  Hidden buttons become fully
 * transparent and stop receiving touches.  A back press restores them
 * (handled by the game activities).
 */
public final class OverlayButtonAutoHide {
    private static final float VISIBLE_ALPHA = 0.88f;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final View[] buttons;
    private final Runnable hideTask = new Runnable() {
        @Override
        public void run() {
            hideNow();
        }
    };

    private int delayMillis;
    private boolean hidden;

    public OverlayButtonAutoHide(View... buttons) {
        this.buttons = buttons;
    }

    public void setDelayMillis(int delayMillis) {
        this.delayMillis = Math.max(0, delayMillis);
        if (this.delayMillis == 0) {
            show();
        } else {
            restart();
        }
    }

    public boolean isHidden() {
        return hidden;
    }

    /** Restores the buttons and starts a new countdown. */
    public void show() {
        hidden = false;
        applyState(true);
        restart();
    }

    /** Restarts the countdown after one of the buttons is clicked. */
    public void reset() {
        if (hidden) {
            return;
        }
        restart();
    }

    /** Stops the countdown without changing the current state (menus open). */
    public void cancel() {
        handler.removeCallbacks(hideTask);
    }

    public void release() {
        handler.removeCallbacks(hideTask);
    }

    private void restart() {
        handler.removeCallbacks(hideTask);
        if (delayMillis <= 0 || hidden) {
            return;
        }
        boolean visible = false;
        for (View button : buttons) {
            if (button != null && button.getVisibility() == View.VISIBLE) {
                visible = true;
                break;
            }
        }
        if (visible) {
            handler.postDelayed(hideTask, delayMillis);
        }
    }

    private void hideNow() {
        hidden = true;
        cancel();
        applyState(false);
    }

    private void applyState(boolean visible) {
        for (View button : buttons) {
            if (button == null) {
                continue;
            }
            button.setAlpha(visible ? VISIBLE_ALPHA : 0f);
            button.setClickable(visible);
            button.setEnabled(visible);
        }
    }
}
