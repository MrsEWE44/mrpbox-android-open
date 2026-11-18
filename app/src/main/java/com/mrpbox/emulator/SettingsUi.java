package com.mrpbox.emulator;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Shared light-weight UI factory for the settings-style screens.
 *
 * <p>SettingsActivity, GameConfigActivity and the reusable dialogs all use the
 * same colors, spacing and row layout.  Keeping the implementation here avoids
 * three slightly different copies of the same code.</p>
 */
public final class SettingsUi {
    public final int BG;
    public final int CARD;
    public final int TEXT;
    public final int SUB;
    public final int MUTED;
    public final int ACCENT;
    public final int DIVIDER;
    public final int CARD_STROKE;

    private final Activity activity;

    public SettingsUi(Activity activity) {
        this.activity = activity;
        AppTheme.Palette p = AppTheme.palette(activity);
        BG = p.bg;
        CARD = p.card;
        TEXT = p.text;
        SUB = p.sub;
        MUTED = p.muted;
        ACCENT = p.accent;
        DIVIDER = p.divider;
        CARD_STROKE = p.cardStroke;
    }

    public int dp(int value) {
        return AppDimens.dp(activity, value);
    }

    public static int dp(Context context, int value) {
        return AppDimens.dp(context, value);
    }

    /** White status/navigation bars with dark icons on every supported API. */
    public void applyLightSystemBars() {
        AppTheme.applySystemBars(activity);
    }

    /** A complete header + scrolling content page. */
    public Page buildPage(String title, String subtitle, int bottomPaddingDp) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        root.addView(buildHeader(title, subtitle), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60)));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(BG);

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(4), dp(16), dp(bottomPaddingDp));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        applySystemBarInsets(root);
        return new Page(root, content);
    }

    public static final class Page {
        public final LinearLayout root;
        public final LinearLayout content;

        Page(LinearLayout root, LinearLayout content) {
            this.root = root;
            this.content = content;
        }
    }

    private View buildHeader(String titleText, String subtitleText) {
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(CARD);
        header.setPadding(dp(6), 0, dp(16), 0);

        TextView back = new TextView(activity);
        back.setText("‹");
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34);
        back.setTextColor(TEXT);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription(AppText.BACK);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activity.finish();
            }
        });
        header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout titles = new LinearLayout(activity);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(activity);
        title.setText(titleText);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTextColor(TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titles.addView(title);
        if (subtitleText != null && subtitleText.length() > 0) {
            TextView subtitle = new TextView(activity);
            subtitle.setText(subtitleText);
            subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            subtitle.setTextColor(SUB);
            subtitle.setSingleLine(true);
            subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
            titles.addView(subtitle);
        }
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMargins(dp(2), 0, 0, 0);
        header.addView(titles, titleLp);

        View line = UiKit.divider(activity, DIVIDER, 0, 0);
        LinearLayout wrapper = new LinearLayout(activity);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(CARD);
        wrapper.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        wrapper.addView(line);
        return wrapper;
    }

    private void applySystemBarInsets(final View root) {
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public android.view.WindowInsets onApplyWindowInsets(
                        View v, android.view.WindowInsets insets) {
                    android.graphics.Insets bars = insets.getInsets(
                            android.view.WindowInsets.Type.systemBars()
                                    | android.view.WindowInsets.Type.displayCutout());
                    v.setPadding(0, bars.top, 0, bars.bottom);
                    return insets;
                }
            });
        }
    }

    public void addSection(LinearLayout content, String title) {
        TextView view = new TextView(activity);
        view.setText(title);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        view.setTextColor(SUB);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(dp(4), dp(18), dp(4), dp(8));
        content.addView(view);
    }

    public LinearLayout addCard(LinearLayout content) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(UiKit.roundedStroke(activity, CARD,
                AppDimens.RADIUS_L, CARD_STROKE));
        card.setClipToOutline(true);
        content.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    public TextView addRow(LinearLayout card, String title, String subtitle,
                           String value, View.OnClickListener listener) {
        addDivider(card);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(12), dp(12));
        row.setClickable(true);
        row.setOnClickListener(listener);

        LinearLayout texts = new LinearLayout(activity);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = new TextView(activity);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        titleView.setTextColor(TEXT);
        texts.addView(titleView);
        addSubtitle(texts, subtitle, true);
        row.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView valueView = new TextView(activity);
        valueView.setText(value == null ? "" : value);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        valueView.setTextColor(SUB);
        valueView.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        valueView.setPadding(dp(8), 0, dp(2), 0);
        row.addView(valueView);

        TextView chevron = new TextView(activity);
        chevron.setText("›");
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        chevron.setTextColor(MUTED);
        chevron.setGravity(Gravity.CENTER);
        row.addView(chevron, new LinearLayout.LayoutParams(dp(22), dp(36)));

        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return valueView;
    }

    public void addInfoRow(LinearLayout card, String title, String value) {
        addDivider(card);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(16), dp(10));

        TextView titleView = new TextView(activity);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        titleView.setTextColor(SUB);
        row.addView(titleView, new LinearLayout.LayoutParams(
                dp(78), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView valueView = new TextView(activity);
        valueView.setText(value == null ? "" : value);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        valueView.setTextColor(TEXT);
        valueView.setTextIsSelectable(true);
        row.addView(valueView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public Switch addSwitchRow(LinearLayout card, String title, String subtitle,
                               boolean checked, CompoundButton.OnCheckedChangeListener listener) {
        addDivider(card);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(12), dp(10));

        LinearLayout texts = new LinearLayout(activity);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = new TextView(activity);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        titleView.setTextColor(TEXT);
        texts.addView(titleView);
        addSubtitle(texts, subtitle, false);
        row.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch toggle = new Switch(activity);
        toggle.setChecked(checked);
        toggle.setShowText(false);
        toggle.setOnCheckedChangeListener(listener);
        row.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggle.toggle();
            }
        });

        card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return toggle;
    }

    public void addNote(LinearLayout content, String text) {
        TextView note = new TextView(activity);
        note.setText(text);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        note.setTextColor(MUTED);
        note.setLineSpacing(dp(2), 1f);
        note.setPadding(dp(8), dp(8), dp(8), 0);
        content.addView(note);
    }

    private void addSubtitle(LinearLayout parent, String subtitle, boolean lineSpacing) {
        if (subtitle == null || subtitle.length() == 0) {
            return;
        }
        TextView subtitleView = new TextView(activity);
        subtitleView.setText(subtitle);
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        subtitleView.setTextColor(SUB);
        subtitleView.setPadding(0, dp(2), 0, 0);
        if (lineSpacing) {
            subtitleView.setLineSpacing(dp(1), 1f);
        }
        parent.addView(subtitleView);
    }

    private void addDivider(LinearLayout card) {
        if (card.getChildCount() == 0) {
            return;
        }
        card.addView(UiKit.divider(activity, DIVIDER, 16, 16));
    }
}
