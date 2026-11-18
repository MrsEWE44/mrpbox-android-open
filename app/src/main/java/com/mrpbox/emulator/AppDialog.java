package com.mrpbox.emulator;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一的浅色圆角弹窗。
 *
 * <p>设置页、游戏内菜单、排序、按键布局和错误提示共用这一套样式，
 * 避免不同界面出现系统默认的 AlertDialog 风格。</p>
 */
public final class AppDialog {
    public interface OnChoice {
        void onChoice(int which);
    }

    public interface OnValue {
        void onValue(int value);
    }

    public interface OnInput {
        void onInput(String text);
    }


    private static final class Item {
        final String title;
        final String subtitle;
        final int value;
        final boolean selected;
        final Runnable action;

        Item(String title, String subtitle, int value, boolean selected, Runnable action) {
            this.title = title;
            this.subtitle = subtitle;
            this.value = value;
            this.selected = selected;
            this.action = action;
        }
    }

    public static final class Builder {
        private final Activity activity;
        private String title;
        private String subtitle;
        private String message;
        private final List<Item> items = new ArrayList<Item>();
        private boolean singleChoice;
        private OnChoice choiceListener;
        private View customContent;
        private EditText inputView;
        private OnInput inputListener;
        private String positiveText;
        private String negativeText;
        private String neutralText;
        private Runnable positiveAction;
        private Runnable negativeAction;
        private Runnable neutralAction;
        private boolean cancelable = true;
        private int maxContentHeightDp = 560;
        private Dialog dialog;
        private final AppTheme.Palette palette;

        public Builder(Activity activity) {
            this.activity = activity;
            this.palette = AppTheme.palette(activity);
        }

        public Builder title(String value) {
            title = value;
            return this;
        }

        public Builder subtitle(String value) {
            subtitle = value;
            return this;
        }

        public Builder message(String value) {
            message = value;
            return this;
        }

        public Builder singleChoice(boolean value, OnChoice listener) {
            singleChoice = value;
            choiceListener = listener;
            return this;
        }

        public Builder item(String itemTitle, String itemSubtitle, Runnable action) {
            items.add(new Item(itemTitle, itemSubtitle, items.size(), false, action));
            return this;
        }

        public Builder choice(String itemTitle, String itemSubtitle, int value,
                              boolean selected) {
            items.add(new Item(itemTitle, itemSubtitle, value, selected, null));
            return this;
        }

        public Builder content(View view) {
            customContent = view;
            return this;
        }

        public Builder input(String initial, String hint, OnInput listener) {
            EditText edit = new EditText(activity);
            edit.setText(initial == null ? "" : initial);
            edit.setHint(hint == null ? "" : hint);
            edit.setSingleLine(true);
            edit.setInputType(InputType.TYPE_CLASS_TEXT);
            edit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            edit.setTextColor(palette.text);
            edit.setHintTextColor(palette.muted);
            edit.setPadding(dp(14), dp(12), dp(14), dp(12));
            edit.setBackground(UiKit.roundedStroke(activity, palette.fieldBg,
                    AppDimens.RADIUS_M, palette.fieldStroke));
            if (initial != null && initial.length() > 0) {
                edit.setSelection(edit.length());
            }
            inputView = edit;
            inputListener = listener;
            customContent = edit;
            return this;
        }

        public Builder positive(String text, Runnable action) {
            positiveText = text;
            positiveAction = action;
            return this;
        }

        public Builder negative(String text, Runnable action) {
            negativeText = text;
            negativeAction = action;
            return this;
        }

        public Builder neutral(String text, Runnable action) {
            neutralText = text;
            neutralAction = action;
            return this;
        }

        public Builder cancelable(boolean value) {
            cancelable = value;
            return this;
        }

        public Dialog show() {
            LinearLayout card = new LinearLayout(activity);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(UiKit.roundedStroke(activity, palette.card,
                    AppDimens.RADIUS_XL, palette.cardStroke));
            card.setClipToOutline(true);

            if (!TextUtils.isEmpty(title)) {
                TextView titleView = new TextView(activity);
                titleView.setText(title);
                titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
                titleView.setTextColor(palette.text);
                titleView.setTypeface(Typeface.DEFAULT_BOLD);
                titleView.setPadding(dp(20), dp(18), dp(20),
                        TextUtils.isEmpty(subtitle) ? dp(6) : dp(2));
                card.addView(titleView);
            }
            if (!TextUtils.isEmpty(subtitle)) {
                TextView subtitleView = new TextView(activity);
                subtitleView.setText(subtitle);
                subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                subtitleView.setTextColor(palette.sub);
                subtitleView.setPadding(dp(20), 0, dp(20), dp(8));
                subtitleView.setLineSpacing(dp(2), 1f);
                card.addView(subtitleView);
            }
            if (!TextUtils.isEmpty(message)) {
                TextView messageView = new TextView(activity);
                messageView.setText(message);
                messageView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                messageView.setTextColor(palette.sub);
                messageView.setPadding(dp(20), dp(2), dp(20), dp(10));
                messageView.setLineSpacing(dp(3), 1f);
                card.addView(messageView);
            }

            if (!items.isEmpty()) {
                ScrollView scroll = new MaxScrollView(activity, maxHeight());
                LinearLayout list = new LinearLayout(activity);
                list.setOrientation(LinearLayout.VERTICAL);
                for (int i = 0; i < items.size(); i++) {
                    addItemRow(list, items.get(i), i == items.size() - 1);
                }
                scroll.addView(list, new ScrollView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                card.addView(scroll, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            } else if (customContent != null) {
                LinearLayout contentBox = new LinearLayout(activity);
                contentBox.setOrientation(LinearLayout.VERTICAL);
                contentBox.setPadding(dp(20), dp(2), dp(20), dp(8));
                contentBox.addView(customContent, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                if (customContent instanceof ScrollView) {
                    card.addView(contentBox, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                } else {
                    ScrollView scroll = new MaxScrollView(activity, maxHeight());
                    scroll.addView(contentBox, new ScrollView.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT));
                    card.addView(scroll, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                }
            }

            if (!TextUtils.isEmpty(positiveText) || !TextUtils.isEmpty(negativeText)
                    || !TextUtils.isEmpty(neutralText)) {
                LinearLayout footer = new LinearLayout(activity);
                footer.setOrientation(LinearLayout.HORIZONTAL);
                footer.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
                footer.setPadding(dp(12), dp(4), dp(12), dp(12));

                if (!TextUtils.isEmpty(neutralText)) {
                    footer.addView(button(neutralText, false, false, neutralAction),
                            buttonParams());
                }
                if (!TextUtils.isEmpty(negativeText)) {
                    footer.addView(button(negativeText, false, false, negativeAction),
                            buttonParams());
                }
                if (!TextUtils.isEmpty(positiveText)) {
                    footer.addView(button(positiveText, true, true, positiveAction),
                            buttonParams());
                }
                card.addView(footer, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            final Dialog dialog = new Dialog(activity);
            this.dialog = dialog;
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setContentView(card);
            dialog.setCancelable(cancelable);
            dialog.setCanceledOnTouchOutside(cancelable);
            if (inputView != null) {
                // The buttons are created before the dialog exists; bind the
                // input callback once so the positive button can read the text.
                for (int i = 0; i < card.getChildCount(); i++) {
                    View child = card.getChildAt(i);
                    if (child instanceof LinearLayout) {
                        bindInputButtons((LinearLayout) child, dialog);
                    }
                }
            }

            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                WindowManager.LayoutParams lp = window.getAttributes();
                int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
                lp.width = Math.min(screenWidth - dp(32), dp(420));
                lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
                lp.dimAmount = 0.46f;
                window.setAttributes(lp);
            }
            dialog.show();
            Window shown = dialog.getWindow();
            if (shown != null) {
                WindowManager.LayoutParams lp = shown.getAttributes();
                int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
                lp.width = Math.min(screenWidth - dp(32), dp(420));
                shown.setAttributes(lp);
            }
            return dialog;
        }

        private void bindInputButtons(LinearLayout footer, final Dialog dialog) {
            for (int i = 0; i < footer.getChildCount(); i++) {
                View child = footer.getChildAt(i);
                if (!(child instanceof TextView)) {
                    continue;
                }
                TextView button = (TextView) child;
                CharSequence label = button.getText();
                if (TextUtils.isEmpty(label)) {
                    continue;
                }
                if (AppText.OK.contentEquals(label) && inputListener != null) {
                    button.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String value = inputView.getText().toString();
                            dialog.dismiss();
                            inputListener.onInput(value);
                        }
                    });
                }
            }
        }

        private void addItemRow(LinearLayout list, final Item item, boolean last) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(20), dp(13), dp(16), dp(13));
            row.setBackgroundColor(item.selected ? palette.accentSoft : Color.TRANSPARENT);
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismissAndRun(item);
                }
            });

            LinearLayout texts = new LinearLayout(activity);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView titleView = new TextView(activity);
            titleView.setText(item.title);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            titleView.setTextColor(item.selected ? palette.accent : palette.text);
            if (item.selected) {
                titleView.setTypeface(Typeface.DEFAULT_BOLD);
            }
            texts.addView(titleView);
            if (!TextUtils.isEmpty(item.subtitle)) {
                TextView subtitleView = new TextView(activity);
                subtitleView.setText(item.subtitle);
                subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                subtitleView.setTextColor(palette.sub);
                subtitleView.setPadding(0, dp(2), 0, 0);
                texts.addView(subtitleView);
            }
            row.addView(texts, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            if (item.action != null) {
                TextView chevron = new TextView(activity);
                chevron.setText("›");
                chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
                chevron.setTextColor(palette.muted);
                chevron.setGravity(Gravity.CENTER);
                chevron.setPadding(dp(10), 0, 0, 0);
                row.addView(chevron, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            } else if (singleChoice) {
                TextView mark = new TextView(activity);
                mark.setText(item.selected ? "●" : "○");
                mark.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
                mark.setTextColor(item.selected ? palette.accent : palette.muted);
                mark.setGravity(Gravity.CENTER);
                mark.setPadding(dp(10), 0, 0, 0);
                row.addView(mark, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            list.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (!last) {
                View divider = new View(activity);
                divider.setBackgroundColor(palette.divider);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
                lp.setMargins(dp(20), 0, dp(16), 0);
                list.addView(divider, lp);
            }
        }

        private void dismissAndRun(Item item) {
            if (item.action == null && singleChoice && choiceListener != null) {
                choiceListener.onChoice(item.value);
            }
            if (item.action != null) {
                item.action.run();
            }
            if (dialog != null) {
                dialog.dismiss();
            }
        }

        private TextView button(String text, boolean primary, boolean bold,
                                final Runnable action) {
            TextView button = new TextView(activity);
            button.setText(text);
            button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            if (bold) {
                button.setTypeface(Typeface.DEFAULT_BOLD);
            }
            button.setGravity(Gravity.CENTER);
            button.setPadding(dp(18), dp(10), dp(18), dp(10));
            if (primary) {
                button.setTextColor(Color.WHITE);
                button.setBackground(UiKit.rounded(activity, palette.accent,
                        AppDimens.RADIUS_S));
            } else {
                button.setTextColor(palette.accent);
                button.setBackground(UiKit.rounded(activity, Color.TRANSPARENT,
                        AppDimens.RADIUS_S));
            }
            button.setClickable(true);
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (dialog != null) {
                        dialog.dismiss();
                    }
                    if (action != null) {
                        action.run();
                    }
                }
            });
            return button;
        }

        private LinearLayout.LayoutParams buttonParams() {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), 0, 0, 0);
            return lp;
        }

        private int maxHeight() {
            int screen = activity.getResources().getDisplayMetrics().heightPixels;
            return Math.min((int) (screen * 0.68f), dp(maxContentHeightDp));
        }

        private int dp(int value) {
            return AppDimens.dp(activity, value);
        }
    }

    public static Dialog showChoice(Activity activity, String title, String subtitle,
                                    String[] names, int checked, OnChoice listener) {
        Builder builder = new Builder(activity).title(title).subtitle(subtitle)
                .singleChoice(true, listener)
                .negative(AppText.CANCEL, null);
        for (int i = 0; i < names.length; i++) {
            builder.choice(names[i], null, i, i == checked);
        }
        return showAndTrack(builder);
    }

    public static void showChoice(Activity activity, String title, String[] names,
                                  int checked, OnChoice listener) {
        showChoice(activity, title, null, names, checked, listener);
    }

    public static void showActions(Activity activity, String title, String subtitle,
                                   String[] names, OnChoice listener) {
        Builder builder = new Builder(activity).title(title).subtitle(subtitle);
        for (int i = 0; i < names.length; i++) {
            final int which = i;
            builder.item(names[i], null, new Runnable() {
                @Override
                public void run() {
                    if (listener != null) {
                        listener.onChoice(which);
                    }
                }
            });
        }
        builder.negative(AppText.CANCEL, null);
        showAndTrack(builder);
    }

    public static Dialog showMessage(Activity activity, String title, String message) {
        return showAndTrack(new Builder(activity)
                .title(title)
                .message(message)
                .positive(AppText.GOT_IT, null));
    }

    public static Dialog showConfirm(Activity activity, String title, String message,
                                     String positive, final Runnable onPositive) {
        return showAndTrack(new Builder(activity)
                .title(title)
                .message(message)
                .negative(AppText.CANCEL, null)
                .positive(positive, onPositive));
    }

    public static Dialog showInput(Activity activity, String title, String subtitle,
                                   String initial, String hint, final OnInput listener) {
        return showAndTrack(new Builder(activity)
                .title(title)
                .subtitle(subtitle)
                .input(initial, hint, listener)
                .negative(AppText.CANCEL, null)
                .positive(AppText.OK, null));
    }

    public static Dialog showSlider(Activity activity, String title, String subtitle,
                                    int min, int max, int step, int current,
                                    String suffix, boolean opacityScale, String note,
                                    String neutralText, final OnValue live,
                                    final OnValue confirm, final OnValue neutral) {
        if (max < min) {
            max = min;
        }
        if (step <= 0) {
            step = 1;
        }
        AppTheme.Palette palette = AppTheme.palette(activity);
        final int fMin = min;
        final int fMax = max;
        final int fStep = step;
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(activity, 4), 0, 0);

        final TextView valueText = new TextView(activity);
        valueText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        valueText.setTextColor(palette.accent);
        valueText.setGravity(Gravity.CENTER);
        valueText.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(valueText);

        final SeekBar bar = new SeekBar(activity);
        int steps = Math.max(1, (fMax - fMin) / fStep);
        bar.setMax(steps);
        int progress = Math.round((current - fMin) / (float) fStep);
        if (progress < 0) {
            progress = 0;
        } else if (progress > steps) {
            progress = steps;
        }
        bar.setProgress(progress);
        box.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final int[] selected = {fMin + progress * fStep};
        valueText.setText(displayValue(selected[0], suffix, opacityScale));
        if (!TextUtils.isEmpty(note)) {
            TextView noteView = new TextView(activity);
            noteView.setText(note);
            noteView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            noteView.setTextColor(palette.sub);
            noteView.setPadding(0, dp(activity, 4), 0, 0);
            box.addView(noteView);
        }
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                selected[0] = fMin + progress * fStep;
                if (selected[0] > fMax) {
                    selected[0] = fMax;
                }
                valueText.setText(displayValue(selected[0], suffix, opacityScale));
                if (fromUser && live != null) {
                    live.onValue(selected[0]);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        Builder builder = new Builder(activity)
                .title(title)
                .subtitle(subtitle)
                .content(box)
                .negative(AppText.CANCEL, null)
                .positive(AppText.OK, new Runnable() {
                    @Override
                    public void run() {
                        if (confirm != null) {
                            confirm.onValue(selected[0]);
                        }
                    }
                });
        if (!TextUtils.isEmpty(neutralText) && neutral != null) {
            builder.neutral(neutralText, new Runnable() {
                @Override
                public void run() {
                    neutral.onValue(selected[0]);
                }
            });
        }
        return showAndTrack(builder);
    }

    public static void copyText(Activity activity, String label, String text) {
        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(
                Context.CLIPBOARD_SERVICE);
        if (clipboard != null && text != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(activity, AppText.ERROR_COPIED, Toast.LENGTH_SHORT).show();
        }
    }

    private static String displayValue(int value, String suffix, boolean opacityScale) {
        if (opacityScale) {
            return Math.round(value * 100f / 255f) + suffix;
        }
        return value + suffix;
    }

    private static Dialog showAndTrack(Builder builder) {
        return builder.show();
    }

    private static final class MaxScrollView extends ScrollView {
        private final int maxHeight;

        MaxScrollView(Context context, int maxHeight) {
            super(context);
            this.maxHeight = maxHeight;
            setFillViewport(false);
            setClipToPadding(false);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int cap = maxHeight;
            int size = MeasureSpec.getSize(heightMeasureSpec);
            if (size > 0 && size < cap) {
                cap = size;
            }
            super.onMeasure(widthMeasureSpec,
                    MeasureSpec.makeMeasureSpec(cap, MeasureSpec.AT_MOST));
        }
    }

    private AppDialog() {
    }

    private static int dp(Context context, int value) {
        return AppDimens.dp(context, value);
    }
}
