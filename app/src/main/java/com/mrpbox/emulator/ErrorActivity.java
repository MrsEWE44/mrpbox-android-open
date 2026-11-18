package com.mrpbox.emulator;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;

/** 独立进程的崩溃/异常详情页，保证主进程退出后仍能显示和复制。 */
public class ErrorActivity extends Activity {
    public static final String EXTRA_CRASH_FILE = "crash_file";
    public static final String EXTRA_CRASH_TEXT = "crash_text";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SettingsUi ui = new SettingsUi(this);
        ui.applyLightSystemBars();
        SettingsUi.Page page = ui.buildPage(AppText.ERROR_TITLE,
                AppText.ERROR_SUBTITLE, 24);

        String text = readText();
        if (text == null || text.trim().length() == 0) {
            text = AppText.Errors.NO_INFO;
        }

        LinearLayout card = ui.addCard(page.content);
        AppTheme.Palette palette = AppTheme.palette(this);
        TextView info = new TextView(this);
        info.setText(text);
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        info.setTextColor(palette.errorText);
        info.setTypeface(Typeface.MONOSPACE);
        info.setTextIsSelectable(true);
        info.setLineSpacing(ui.dp(2), 1f);
        info.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        info.setBackground(UiKit.roundedStroke(this, palette.dangerBg,
                AppDimens.RADIUS_M, palette.dark ? 0xFF4A2A2A : 0xFFF1D4D4));        card.addView(info, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView note = new TextView(this);
        note.setText(AppText.Errors.NOTE);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        note.setTextColor(ui.MUTED);
        note.setPadding(ui.dp(4), ui.dp(10), ui.dp(4), 0);
        page.content.addView(note);

        final String copyText = text;
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, ui.dp(16), 0, 0);
        actions.addView(button(AppText.COPY_ERROR, true, new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                AppDialog.copyText(ErrorActivity.this, AppText.Errors.CLIP_LABEL, copyText);
            }
        }), actionParams(ui, 1.4f));
        actions.addView(button(AppText.CLOSE, false, new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                finish();
            }
        }), actionParams(ui, 0.8f));
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setBackgroundColor(AppTheme.palette(this).card);
        footer.addView(UiKit.divider(this, ui.DIVIDER, 0, 0));
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionParams.setMargins(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(10));
        footer.addView(actions, actionParams);
        page.root.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(page.root);
    }

    private String readText() {
        Intent intent = getIntent();
        if (intent == null) {
            return null;
        }
        String direct = intent.getStringExtra(EXTRA_CRASH_TEXT);
        if (direct != null && direct.length() > 0) {
            return direct;
        }
        String path = intent.getStringExtra(EXTRA_CRASH_FILE);
        if (path == null || path.length() == 0) {
            return null;
        }
        File file = new File(path);
        if (!file.isFile()) {
            return null;
        }
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return AppText.Errors.READ_FAILED + e;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private TextView button(String text, boolean primary,
                            android.view.View.OnClickListener listener) {
        return UiKit.button(this, text, primary, AppDimens.BUTTON_HEIGHT, listener);
    }

    private LinearLayout.LayoutParams actionParams(SettingsUi ui, float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(46), weight);
        lp.setMargins(ui.dp(4), 0, ui.dp(4), 0);
        return lp;
    }
}
