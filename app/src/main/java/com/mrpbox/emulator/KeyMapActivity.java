package com.mrpbox.emulator;

import android.app.Activity;
import android.os.Bundle;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Global physical-key mapping editor.  Tap an action, then press a hardware
 * key; the binding is stored for every MRP/J2ME game.
 */
public class KeyMapActivity extends Activity {
    private SettingsUi ui;
    private SettingsUi.Page page;
    private SparseIntArray map;
    private final SparseArray<TextView> values = new SparseArray<>();
    private TextView captureHint;
    private int capturingAction = -1;
    private boolean builtDarkTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        builtDarkTheme = AppTheme.isDark(this);
        map = KeyMapSettings.load(this);
        ui = new SettingsUi(this);
        ui.applyLightSystemBars();
        setContentView(buildRoot());
        refreshValues();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (builtDarkTheme != AppTheme.isDark(this)) {
            recreate();
        }
    }

    private View buildRoot() {
        page = ui.buildPage(AppText.Settings.KEY_MAP_TITLE,
                AppText.Settings.KEY_MAP_SUBTITLE, 32);

        captureHint = UiKit.text(this, AppText.Settings.KEY_MAP_PRESS,
                13, AppTheme.palette(this).accent, true);
        captureHint.setGravity(Gravity.CENTER);
        captureHint.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12));
        captureHint.setBackgroundColor(AppTheme.palette(this).accentSoft);
        captureHint.setVisibility(View.GONE);
        page.root.addView(captureHint, 1, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        ui.addSection(page.content, AppText.Settings.HARDWARE_KEYS);
        LinearLayout card = ui.addCard(page.content);
        for (final int action : KeyMapSettings.ACTIONS) {
            TextView value = ui.addRow(card, KeyMapSettings.actionLabel(action),
                    null, "", new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            startCapture(action);
                        }
                    });
            values.put(action, value);
        }
        ui.addNote(page.content, AppText.Settings.KEY_MAP_NOTE);

        ui.addSection(page.content, AppText.RESET);
        LinearLayout resetCard = ui.addCard(page.content);
        ui.addRow(resetCard, AppText.Settings.KEY_MAP_RESET, null, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmReset();
                    }
                });
        return page.root;
    }

    private void startCapture(int action) {
        capturingAction = action;
        captureHint.setVisibility(View.VISIBLE);
        page.root.requestFocus();
        // Keep the selected row visible.
        for (int i = 0; i < KeyMapSettings.ACTIONS.length; i++) {
            if (KeyMapSettings.ACTIONS[i] == action) {
                final TextView value = values.get(action);
                if (value != null) {
                    value.post(new Runnable() {
                        @Override
                        public void run() {
                            value.requestRectangleOnScreen(
                                    new android.graphics.Rect(0, 0,
                                            value.getWidth(), value.getHeight()), true);
                        }
                    });
                }
                break;
            }
        }
    }

    private void cancelCapture() {
        if (capturingAction < 0) {
            return;
        }
        capturingAction = -1;
        captureHint.setVisibility(View.GONE);
    }

    private void assign(int keyCode) {
        KeyMapSettings.assign(map, capturingAction, keyCode);
        KeyMapSettings.save(this, map);
        refreshValues();
        cancelCapture();
        Toast.makeText(this, AppText.Settings.KEY_MAP_SAVED, Toast.LENGTH_SHORT).show();
    }

    private void refreshValues() {
        for (int i = 0; i < KeyMapSettings.ACTIONS.length; i++) {
            int action = KeyMapSettings.ACTIONS[i];
            TextView view = values.get(action);
            if (view == null) {
                continue;
            }
            int keyCode = KeyMapSettings.keyForAction(map, action);
            view.setText(keyCode == Integer.MIN_VALUE
                    ? AppText.Settings.KEY_MAP_UNSET
                    : KeyMapSettings.keyName(keyCode));
        }
    }

    private void confirmReset() {
        AppDialog.showConfirm(this, AppText.Settings.KEY_MAP_RESET,
                AppText.Settings.KEY_MAP_RESET_CONFIRM, AppText.RESTORE,
                new Runnable() {
                    @Override
                    public void run() {
                        KeyMapSettings.reset(KeyMapActivity.this);
                        map = KeyMapSettings.load(KeyMapActivity.this);
                        refreshValues();
                        Toast.makeText(KeyMapActivity.this,
                                AppText.Settings.KEY_MAP_SAVED,
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (capturingAction >= 0) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                return true;
            }
            int keyCode = event.getKeyCode();
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                cancelCapture();
                Toast.makeText(this, AppText.Settings.KEY_MAP_CANCELED,
                        Toast.LENGTH_SHORT).show();
                return true;
            }
            if (!KeyMapSettings.isCapturable(keyCode)) {
                return true;
            }
            assign(keyCode);
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (capturingAction >= 0) {
            cancelCapture();
            return;
        }
        super.onBackPressed();
    }
}
