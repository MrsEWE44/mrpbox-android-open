package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Virtual keypad with three modes:
 *   - hidden
 *   - full 7x3 phone keypad
 *   - simple PSP-style D-pad + soft keys
 *
 * Every key can be dragged to a custom position while editing, and dropping it
 * on the red delete zone hides it.  Layout, mode and opacity are persisted.
 */
public class KeypadView extends FrameLayout {
    public static final int MODE_HIDDEN = 0;
    public static final int MODE_FULL = 1;
    public static final int MODE_SIMPLE = 2;
    public static final int MODE_T9 = 3;
    /** User-editable layout: freely positioned keys with a custom size. */
    public static final int MODE_CUSTOM = 4;
    /** Full keyboard with the number block on the left and directions on the right. */
    public static final int MODE_FULL_SWAPPED = 5;

    public interface OnKeyEventListener {
        void onKeyDown(int key);

        void onKeyUp(int key);
    }

    /** Reports how much height the keypad occupies so the game can sit above it. */
    public interface OnLayoutChangedListener {
        void onKeypadLayoutChanged(int reservedHeight);
    }

    /** Called when a key is tapped in edit mode, to resize that single key. */
    public interface OnKeySelectedListener {
        void onKeySelected(int code, String label, int scalePercent);
    }

    private static final String PREFS_NAME = "mrpbox_keypad";
    private static final String PREF_MODE = "mode";
    private static final String PREF_OPACITY = "opacity";
    private static final String PREF_LAYOUT_PREFIX = "layout_";
    private static final String PREF_CUSTOM_SCALE = "custom_scale";

    private static final int COLOR_OK = 0xCC1B5E20;
    private static final int COLOR_OK_PRESSED = 0xE62E7D32;
    private static final int COLOR_SOFT = 0xCC1E3A5F;
    private static final int COLOR_SOFT_PRESSED = 0xE62C5282;
    private static final int COLOR_ARROW = 0xCC263238;
    private static final int COLOR_ARROW_PRESSED = 0xE63E4C52;
    private static final int COLOR_DIGIT = 0xCC37474F;
    private static final int COLOR_DIGIT_PRESSED = 0xE64F5F68;
    private static final int COLOR_EDIT = 0xE68A6D12;

    private static final class KeySpec {
        final int code;
        final String label;
        final int fullRow;
        final int fullCol;
        final int simpleRow;
        final int simpleCol;

        KeySpec(int code, String label,
                int fullRow, int fullCol, int simpleRow, int simpleCol) {
            this.code = code;
            this.label = label;
            this.fullRow = fullRow;
            this.fullCol = fullCol;
            this.simpleRow = simpleRow;
            this.simpleCol = simpleCol;
        }
    }

    private static final class Key {
        final KeySpec spec;
        final TextView view;
        float fx;
        float fy;
        int scalePercent = 100;
        boolean hasPosition;
        boolean visible = true;

        Key(KeySpec spec, TextView view) {
            this.spec = spec;
            this.view = view;
        }
    }

    // MR key codes: 0-9, * #, arrows, power, softleft/right, send, select.
    private static final KeySpec[] SPECS = {
            new KeySpec(17, AppText.Keypad.SOFT_LEFT, 0, 0, 0, 0),
            new KeySpec(12, "↑", 0, 1, 0, 1),
            new KeySpec(18, AppText.Keypad.SOFT_RIGHT, 0, 2, 0, 2),
            new KeySpec(1, "1", 0, 3, -1, -1),
            new KeySpec(2, "2", 0, 4, -1, -1),
            new KeySpec(3, "3", 0, 5, -1, -1),
            new KeySpec(10, "*", 0, 6, -1, -1),

            new KeySpec(14, "←", 1, 0, 1, 0),
            new KeySpec(20, "OK", 1, 1, 1, 1),
            new KeySpec(15, "→", 1, 2, 1, 2),
            new KeySpec(4, "4", 1, 3, -1, -1),
            new KeySpec(5, "5", 1, 4, -1, -1),
            new KeySpec(6, "6", 1, 5, -1, -1),
            new KeySpec(0, "0", 1, 6, -1, -1),

            new KeySpec(19, AppText.Keypad.CALL, 2, 0, 2, 0),
            new KeySpec(13, "↓", 2, 1, 2, 1),
            new KeySpec(16, AppText.Keypad.HANG_UP, 2, 2, 2, 2),
            new KeySpec(7, "7", 2, 3, -1, -1),
            new KeySpec(8, "8", 2, 4, -1, -1),
            new KeySpec(9, "9", 2, 5, -1, -1),
            new KeySpec(11, "#", 2, 6, -1, -1),
    };

    private final OnKeyEventListener listener;
    private final SharedPreferences prefs;
    /** Non-null when this keypad belongs to a per-MRP GameConfig. */
    private final GameConfig gameConfig;
    private final List<Key> keys = new ArrayList<Key>();
    private final List<String> editHistory = new ArrayList<String>();

    private int mode;
    private int opacity;
    private int customScale;
    private int customTemplate = MODE_FULL;
    private boolean editMode;
    private View deleteZone;
    private OnLayoutChangedListener layoutChangedListener;
    private OnKeySelectedListener keySelectedListener;

    private final Runnable saveConfigRunnable = new Runnable() {
        @Override
        public void run() {
            if (gameConfig != null) {
                gameConfig.save(getContext());
            }
        }
    };

    private Key dragKey;
    private float dragStartRawX;
    private float dragStartRawY;
    private int dragStartX;
    private int dragStartY;
    private int dragCurX;
    private int dragCurY;

    private final Runnable relayoutRunnable = new Runnable() {
        @Override
        public void run() {
            applyLayout();
        }
    };

    public KeypadView(Context context, OnKeyEventListener listener) {
        this(context, listener, null);
    }

    public KeypadView(Context context, OnKeyEventListener listener, GameConfig gameConfig) {
        super(context);
        this.listener = listener;
        this.gameConfig = gameConfig;
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (gameConfig != null) {
            this.mode = clamp(gameConfig.keypadMode, MODE_HIDDEN, MODE_FULL_SWAPPED);
            this.opacity = clamp(gameConfig.keypadOpacity, 20, 255);
        } else {
            this.mode = getSavedMode(context);
            this.opacity = getSavedOpacity(context);
        }
        this.customScale = KeypadProfiles.activeScale(context);
        this.customTemplate = KeypadProfiles.template(context);
        setClipChildren(false);
        setClipToPadding(false);
        setBackgroundColor(Color.TRANSPARENT);
        setAlpha(opacity / 255f);
        setVisibility(mode == MODE_HIDDEN ? GONE : VISIBLE);
        rebuild();
    }

    // ------------------------------------------------------------------
    // Persisted settings helpers (also used by SettingsActivity)
    // ------------------------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getSavedMode(Context context) {
        int value = prefs(context).getInt(PREF_MODE, MODE_FULL);
        return value < MODE_HIDDEN || value > MODE_FULL_SWAPPED ? MODE_FULL : value;
    }

    public static void setSavedMode(Context context, int value) {
        if (value < MODE_HIDDEN || value > MODE_FULL_SWAPPED) {
            return;
        }
        prefs(context).edit().putInt(PREF_MODE, value).apply();
    }

    public static int getSavedOpacity(Context context) {
        int value = prefs(context).getInt(PREF_OPACITY, 255);
        if (value < 20) {
            value = 20;
        } else if (value > 255) {
            value = 255;
        }
        return value;
    }

    public static void setSavedOpacity(Context context, int value) {
        if (value < 20) {
            value = 20;
        } else if (value > 255) {
            value = 255;
        }
        prefs(context).edit().putInt(PREF_OPACITY, value).apply();
    }

    public static int getSavedCustomScale(Context context) {
        return KeypadProfiles.activeScale(context);
    }

    public static void setSavedCustomScale(Context context, int value) {
        KeypadProfiles.saveScale(context, KeypadProfiles.activeId(context), value);
    }

    public int getCustomScale() {
        return customScale;
    }

    /** Changes the size of one key (percent of the normal key size). */
    public void setKeyScale(int code, int scalePercent) {
        scalePercent = clamp(scalePercent, 40, 220);
        for (Key key : keys) {
            if (key.spec.code == code) {
                key.scalePercent = scalePercent;
                applyLayout();
                return;
            }
        }
    }

    public int getKeyScale(int code) {
        for (Key key : keys) {
            if (key.spec.code == code) {
                return key.scalePercent;
            }
        }
        return 100;
    }

    /** Starts an edit session; all later layout changes can be undone. */
    public void beginEditSession() {
        editHistory.clear();
        editHistory.add(captureEditState());
    }

    /** Records the current state before a drag, hide or resize operation. */
    public void recordUndo() {
        if (!editMode) {
            return;
        }
        String state = captureEditState();
        if (!editHistory.isEmpty() && state.equals(editHistory.get(editHistory.size() - 1))) {
            return;
        }
        pushUndoState(state);
    }

    private void recordUndoAlways() {
        if (editMode) {
            pushUndoState(captureEditState());
        }
    }

    private void pushUndoState(String state) {
        editHistory.add(state);
        while (editHistory.size() > 30) {
            editHistory.remove(0);
        }
    }

    /** Restores the last recorded state. Returns false when nothing to undo. */
    public boolean undoEdit() {
        if (editHistory.size() <= 1) {
            return false;
        }
        editHistory.remove(editHistory.size() - 1);
        restoreEditState(editHistory.get(editHistory.size() - 1));
        return true;
    }

    /** Resets the current layout in memory; the operation itself can be undone. */
    public void resetEditLayout() {
        recordUndoAlways();
        customScale = 100;
        for (Key key : keys) {
            key.hasPosition = false;
            key.visible = true;
            key.scalePercent = 100;
            key.view.setVisibility(VISIBLE);
        }
        applyLayout();
    }

    /** Persists the current edit session. */
    public void applyEditSession() {
        saveLayout();
        editHistory.clear();
    }

    private String captureEditState() {
        StringBuilder sb = new StringBuilder();
        sb.append(customScale).append('|');
        for (Key key : keys) {
            sb.append(key.spec.code).append(',')
                    .append(key.fx).append(',')
                    .append(key.fy).append(',')
                    .append(key.hasPosition ? 1 : 0).append(',')
                    .append(key.visible ? 1 : 0).append(',')
                    .append(key.scalePercent).append(';');
        }
        return sb.toString();
    }

    private void restoreEditState(String state) {
        if (state == null) {
            return;
        }
        int bar = state.indexOf('|');
        if (bar > 0) {
            try {
                customScale = clamp(Integer.parseInt(state.substring(0, bar)), 50, 180);
            } catch (NumberFormatException ignored) {
            }
        }
        Map<Integer, String> values = new HashMap<Integer, String>();
        String body = bar >= 0 ? state.substring(bar + 1) : state;
        for (String item : body.split(";")) {
            String[] parts = item.split(",");
            if (parts.length >= 6) {
                values.put(Integer.parseInt(parts[0]), item);
            }
        }
        for (Key key : keys) {
            String value = values.get(key.spec.code);
            if (value == null) {
                key.hasPosition = false;
                key.visible = true;
                key.scalePercent = 100;
                continue;
            }
            String[] parts = value.split(",");
            try {
                key.fx = Float.parseFloat(parts[1]);
                key.fy = Float.parseFloat(parts[2]);
                key.hasPosition = "1".equals(parts[3]);
                key.visible = "1".equals(parts[4]);
                key.scalePercent = clamp(Integer.parseInt(parts[5]), 40, 220);
            } catch (NumberFormatException ignored) {
            }
        }
        applyLayout();
    }

    /** Reloads the active named custom profile (positions + size). */
    public void refreshCustomProfile() {
        customScale = KeypadProfiles.activeScale(getContext());
        customTemplate = KeypadProfiles.template(getContext());
        if (mode == MODE_CUSTOM) {
            rebuild();
        } else {
            applyLayout();
        }
    }

    public void setCustomScale(int value) {
        if (value < 50) {
            value = 50;
        } else if (value > 180) {
            value = 180;
        }
        customScale = value;
        KeypadProfiles.saveScale(getContext(),
                KeypadProfiles.activeId(getContext()), value);
        if (mode == MODE_CUSTOM) {
            applyLayout();
        }
    }

    public static void resetSavedLayout(Context context) {
        prefs(context).edit()
                .remove(PREF_LAYOUT_PREFIX + MODE_FULL)
                .remove(PREF_LAYOUT_PREFIX + MODE_SIMPLE)
                .remove(PREF_LAYOUT_PREFIX + MODE_T9)
                .remove(PREF_LAYOUT_PREFIX + MODE_CUSTOM)
                .remove(PREF_LAYOUT_PREFIX + MODE_FULL_SWAPPED)
                .remove(PREF_CUSTOM_SCALE)
                .apply();
    }

    /** Raw saved layout string, used when a per-MRP config is created. */
    public static String getSavedLayout(Context context, int layoutMode) {
        String value = prefs(context).getString(PREF_LAYOUT_PREFIX + layoutMode, "");
        return value == null ? "" : value;
    }

    public static String modeName(int value) {
        if (value == MODE_HIDDEN) {
            return AppText.HIDDEN;
        }
        if (value == MODE_SIMPLE) {
            return AppText.SIMPLE_KEYBOARD;
        }
        if (value == MODE_T9) {
            return AppText.T9_KEYBOARD;
        }
        if (value == MODE_FULL_SWAPPED) {
            return AppText.FULL_KEYBOARD_SWAPPED;
        }
        if (value == MODE_CUSTOM) {
            return AppText.CUSTOM_LAYOUT;
        }
        return AppText.FULL_KEYBOARD;
    }

    /** Mode name including the active named custom profile. */
    public static String modeLabel(Context context) {
        return modeLabel(context, getSavedMode(context));
    }

    public static String modeLabel(Context context, int value) {
        if (value == MODE_CUSTOM) {
            return AppText.Glue.CUSTOM_PREFIX + KeypadProfiles.activeName(context);
        }
        return modeName(value);
    }

    // ------------------------------------------------------------------
    // Runtime API
    // ------------------------------------------------------------------

    public int getMode() {
        return mode;
    }

    public void setMode(int newMode) {
        if (newMode < MODE_HIDDEN || newMode > MODE_FULL_SWAPPED) {
            return;
        }
        boolean changed = mode != newMode;
        mode = newMode;
        if (mode == MODE_CUSTOM) {
            customScale = KeypadProfiles.activeScale(getContext());
            customTemplate = KeypadProfiles.template(getContext());
        }
        if (gameConfig != null) {
            gameConfig.keypadMode = mode;
            gameConfig.save(getContext());
        }
        // Keep the global selection in sync so the settings page always shows
        // the layout that was last chosen, even for per-game MRP configs.
        setSavedMode(getContext(), mode);
        setVisibility(mode == MODE_HIDDEN ? GONE : VISIBLE);
        if (changed || keys.isEmpty()) {
            rebuild();
        }
    }

    public int getOpacity() {
        return opacity;
    }

    public void setOpacity(int value) {
        if (value < 20) {
            value = 20;
        } else if (value > 255) {
            value = 255;
        }
        opacity = value;
        if (gameConfig != null) {
            gameConfig.keypadOpacity = opacity;
            removeCallbacks(saveConfigRunnable);
            postDelayed(saveConfigRunnable, 400);
        }
        // Shared default, so the settings slider follows in-game changes.
        setSavedOpacity(getContext(), opacity);
        setAlpha(opacity / 255f);
    }

    /** Reloads mode/opacity changed by SettingsActivity or GameConfigActivity. */
    public void refreshSettings() {
        int newMode = gameConfig != null
                ? clamp(gameConfig.keypadMode, MODE_HIDDEN, MODE_FULL_SWAPPED)
                : getSavedMode(getContext());
        int newOpacity = gameConfig != null
                ? clamp(gameConfig.keypadOpacity, 20, 255)
                : getSavedOpacity(getContext());
        int newScale = KeypadProfiles.activeScale(getContext());
        boolean modeChanged = newMode != mode;
        mode = newMode;
        opacity = newOpacity;
        customScale = newScale;
        setAlpha(opacity / 255f);
        setVisibility(mode == MODE_HIDDEN ? GONE : VISIBLE);
        if (modeChanged || (mode != MODE_HIDDEN && keys.isEmpty())) {
            rebuild();
        }
    }

    public boolean isEditMode() {
        return editMode;
    }

    public void setEditMode(boolean editing) {
        if (editMode == editing) {
            return;
        }
        editMode = editing;
        dragKey = null;
        for (Key key : keys) {
            key.view.setBackground(makeKeyBackground(key.spec, false, false));
        }
    }

    public void setDeleteZone(View zone) {
        deleteZone = zone;
    }

    public void setOnLayoutChangedListener(OnLayoutChangedListener listener) {
        layoutChangedListener = listener;
        notifyLayoutChanged();
    }

    public void setOnKeySelectedListener(OnKeySelectedListener listener) {
        keySelectedListener = listener;
    }

    /** Height in pixels reserved at the bottom for the current keypad layout. */
    public int getReservedHeight() {
        if (mode == MODE_HIDDEN) {
            return 0;
        }
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            w = dm.widthPixels;
            h = dm.heightPixels;
        }
        return computeGeometry(w, h).reserved;
    }

    private void notifyLayoutChanged() {
        if (layoutChangedListener != null) {
            layoutChangedListener.onKeypadLayoutChanged(getReservedHeight());
        }
    }

    public void resetLayout() {
        if (gameConfig != null) {
            gameConfig.keypadLayoutFull = "";
            gameConfig.keypadLayoutSimple = "";
            gameConfig.keypadLayoutT9 = "";
            gameConfig.save(getContext());
        } else {
            resetSavedLayout(getContext());
        }
        KeypadProfiles.reset(getContext(), KeypadProfiles.activeId(getContext()));
        customScale = 100;
        if (mode != MODE_HIDDEN) {
            rebuild();
        } else {
            notifyLayoutChanged();
        }
    }

    /** Resets only the layout used by the current mode. */
    public void resetModeLayout() {
        if (mode == MODE_HIDDEN) {
            return;
        }
        if (mode == MODE_CUSTOM) {
            KeypadProfiles.reset(getContext(), KeypadProfiles.activeId(getContext()));
            customScale = 100;
        } else if (gameConfig != null) {
            switch (mode) {
                case MODE_SIMPLE:
                    gameConfig.keypadLayoutSimple = "";
                    break;
                case MODE_T9:
                    gameConfig.keypadLayoutT9 = "";
                    break;
                case MODE_FULL_SWAPPED:
                    gameConfig.keypadLayoutFullSwapped = "";
                    break;
                default:
                    gameConfig.keypadLayoutFull = "";
                    break;
            }
            gameConfig.save(getContext());
        } else {
            prefs.edit().remove(PREF_LAYOUT_PREFIX + mode).apply();
        }
        rebuild();
    }

    public void saveLayout() {
        if (mode == MODE_HIDDEN || keys.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Key key : keys) {
            if (!key.hasPosition && key.scalePercent == 100) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(key.spec.code).append(':')
                    .append(String.format(Locale.US, "%.5f", key.fx)).append(',')
                    .append(String.format(Locale.US, "%.5f", key.fy)).append(',')
                    .append(key.visible ? '1' : '0').append(',')
                    .append(key.scalePercent);
        }
        if (mode == MODE_CUSTOM) {
            KeypadProfiles.saveLayout(getContext(),
                    KeypadProfiles.activeId(getContext()), sb.toString());
        } else if (gameConfig != null) {
            gameConfig.setKeypadLayout(mode, sb.toString());
            gameConfig.save(getContext());
        } else {
            prefs.edit().putString(PREF_LAYOUT_PREFIX + mode, sb.toString()).apply();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (mode == MODE_HIDDEN) {
            notifyLayoutChanged();
            return;
        }
        applyLayout();
        post(relayoutRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(relayoutRunnable);
        removeCallbacks(saveConfigRunnable);
        if (gameConfig != null) {
            gameConfig.save(getContext());
        }
        super.onDetachedFromWindow();
    }

    private void rebuild() {
        removeAllViews();
        keys.clear();
        dragKey = null;
        if (mode == MODE_HIDDEN) {
            notifyLayoutChanged();
            return;
        }

        Map<Integer, String> saved = loadSavedLayout(mode);
        for (KeySpec spec : SPECS) {
            if (!inMode(spec)) {
                continue;
            }
            TextView view = createKeyView(spec);
            Key key = new Key(spec, view);
            String value = saved.get(spec.code);
            if (value != null) {
                String[] parts = value.split(",");
                if (parts.length >= 3) {
                    try {
                        key.fx = Float.parseFloat(parts[0]);
                        key.fy = Float.parseFloat(parts[1]);
                        key.visible = "1".equals(parts[2]);
                        if (parts.length >= 4) {
                            key.scalePercent = clamp(Integer.parseInt(parts[3]), 40, 220);
                        }
                        key.hasPosition = true;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            view.setVisibility(key.visible ? VISIBLE : GONE);
            view.setOnTouchListener(makeTouchListener(key));
            addView(view, new LayoutParams(dp(50), dp(46)));
            keys.add(key);
        }
        applyLayout();
        post(relayoutRunnable);
    }

    private boolean inMode(KeySpec spec) {
        int layoutMode = mode == MODE_CUSTOM ? customTemplate : mode;
        if (layoutMode == MODE_FULL || layoutMode == MODE_FULL_SWAPPED) {
            return spec.fullRow >= 0;
        }
        if (layoutMode == MODE_T9) {
            return true;
        }
        return spec.simpleRow >= 0;
    }

    /** Traditional phone T9 grid: 3 columns, 7 rows. */
    private static int[] t9Position(int code) {
        switch (code) {
            case 17: return new int[]{0, 0};  // 左软键
            case 12: return new int[]{0, 1};  // ↑
            case 18: return new int[]{0, 2};  // 右软键
            case 14: return new int[]{1, 0};  // ←
            case 20: return new int[]{1, 1};  // OK
            case 15: return new int[]{1, 2};  // →
            case 19: return new int[]{2, 0};  // 接听
            case 13: return new int[]{2, 1};  // ↓
            case 16: return new int[]{2, 2};  // 挂机
            case 1:  return new int[]{3, 0};
            case 2:  return new int[]{3, 1};
            case 3:  return new int[]{3, 2};
            case 4:  return new int[]{4, 0};
            case 5:  return new int[]{4, 1};
            case 6:  return new int[]{4, 2};
            case 7:  return new int[]{5, 0};
            case 8:  return new int[]{5, 1};
            case 9:  return new int[]{5, 2};
            case 10: return new int[]{6, 0};  // *
            case 0:  return new int[]{6, 1};  // 0
            case 11: return new int[]{6, 2};  // #
            default: return new int[]{0, 0};
        }
    }

    private Map<Integer, String> loadSavedLayout(int layoutMode) {
        Map<Integer, String> map = new HashMap<Integer, String>();
        String data;
        if (layoutMode == MODE_CUSTOM) {
            data = KeypadProfiles.activeLayout(getContext());
        } else {
            data = gameConfig != null
                    ? gameConfig.getKeypadLayout(layoutMode)
                    : prefs.getString(PREF_LAYOUT_PREFIX + layoutMode, "");
        }
        if (data == null || data.isEmpty()) {
            return map;
        }
        /*
         * The simple layout used to be the old PSP-style 3x3 grid without
         * call/hang-up keys.  Its saved positions would keep the soft keys at
         * the bottom and omit 19/16, so ignore such legacy data once and fall
         * back to the new T9-top layout.
         */
        if (layoutMode == MODE_SIMPLE
                && (!data.contains("19:") || !data.contains("16:"))) {
            return map;
        }
        for (String item : data.split(";")) {
            String[] kv = item.split(":");
            if (kv.length != 2) {
                continue;
            }
            try {
                map.put(Integer.parseInt(kv[0]), kv[1]);
            } catch (NumberFormatException ignored) {
            }
        }
        return map;
    }

    private TextView createKeyView(KeySpec spec) {
        TextView view = new TextView(getContext());
        view.setText(spec.label);
        view.setTextColor(0xFFF5F7FA);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, 0, 0, 0);
        view.setBackground(makeKeyBackground(spec, false, false));
        view.setClickable(true);
        view.setFocusable(false);
        view.setSoundEffectsEnabled(false);
        view.setShadowLayer(dp(1), 0, dp(1), 0x66000000);
        view.setElevation(dp(2));

        if (spec.code == 20) {
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            view.setTypeface(Typeface.DEFAULT_BOLD);
        } else if (spec.label.length() >= 3) {
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        } else if (spec.label.length() == 1 && spec.label.charAt(0) > 0x80) {
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        } else {
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        }
        return view;
    }

    private GradientDrawable makeKeyBackground(KeySpec spec, boolean pressed, boolean editing) {
        GradientDrawable drawable = new GradientDrawable();
        if (editing) {
            drawable.setColor(COLOR_EDIT);
        } else if (spec.code == 20) {
            drawable.setColor(pressed ? COLOR_OK_PRESSED : COLOR_OK);
        } else if (spec.code == 17 || spec.code == 18) {
            drawable.setColor(pressed ? COLOR_SOFT_PRESSED : COLOR_SOFT);
        } else if (spec.code >= 12 && spec.code <= 15) {
            drawable.setColor(pressed ? COLOR_ARROW_PRESSED : COLOR_ARROW);
        } else {
            drawable.setColor(pressed ? COLOR_DIGIT_PRESSED : COLOR_DIGIT);
        }
        drawable.setCornerRadius(spec.code == 20 ? dp(23) : dp(9));
        drawable.setStroke(dp(1), 0x55FFFFFF);
        return drawable;
    }

    private View.OnTouchListener makeTouchListener(final Key key) {
        return new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (editMode) {
                            recordUndoAlways();
                            dragKey = key;
                            dragStartRawX = event.getRawX();
                            dragStartRawY = event.getRawY();
                            dragStartX = v.getLeft();
                            dragStartY = v.getTop();
                            dragCurX = dragStartX;
                            dragCurY = dragStartY;
                            v.bringToFront();
                            v.setBackground(makeKeyBackground(key.spec, false, true));
                        } else {
                            listener.onKeyDown(key.spec.code);
                            v.setBackground(makeKeyBackground(key.spec, true, false));
                        }
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        if (editMode && dragKey == key) {
                            int nx = dragStartX + Math.round(event.getRawX() - dragStartRawX);
                            int ny = dragStartY + Math.round(event.getRawY() - dragStartRawY);
                            nx = clamp(nx, 0, Math.max(0, getWidth() - v.getWidth()));
                            ny = clamp(ny, 0, Math.max(0, getHeight() - v.getHeight()));
                            dragCurX = nx;
                            dragCurY = ny;
                            LayoutParams lp = (LayoutParams) v.getLayoutParams();
                            if (lp != null) {
                                lp.leftMargin = nx;
                                lp.topMargin = ny;
                                v.setLayoutParams(lp);
                            }
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (editMode && dragKey == key) {
                            dragKey = null;
                            v.setBackground(makeKeyBackground(key.spec, false, false));
                            boolean tap = event.getActionMasked() == MotionEvent.ACTION_UP
                                    && Math.abs(event.getRawX() - dragStartRawX) < dp(6)
                                    && Math.abs(event.getRawY() - dragStartRawY) < dp(6);
                            int cx = dragCurX + v.getWidth() / 2;
                            int cy = dragCurY + v.getHeight() / 2;
                            if (deleteZone != null && deleteZone.getVisibility() == VISIBLE
                                    && insideDeleteZone(cx, cy)) {
                                key.visible = false;
                                v.setVisibility(GONE);
                            } else {
                                key.fx = dragCurX / (float) Math.max(1, getWidth());
                                key.fy = dragCurY / (float) Math.max(1, getHeight());
                                key.hasPosition = true;
                                if (tap && keySelectedListener != null) {
                                    keySelectedListener.onKeySelected(
                                            key.spec.code, key.spec.label, key.scalePercent);
                                }
                            }
                        } else {
                            listener.onKeyUp(key.spec.code);
                            v.setBackground(makeKeyBackground(key.spec, false, false));
                        }
                        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                            v.performClick();
                        }
                        return true;
                }
                return false;
            }
        };
    }

    private boolean insideDeleteZone(int x, int y) {
        if (deleteZone == null) {
            return false;
        }
        int[] zone = new int[2];
        int[] self = new int[2];
        deleteZone.getLocationOnScreen(zone);
        getLocationOnScreen(self);
        int left = zone[0] - self[0];
        int top = zone[1] - self[1];
        return x >= left && x < left + deleteZone.getWidth()
                && y >= top && y < top + deleteZone.getHeight();
    }

    private static final class Geometry {
        int keyW;
        int keyH;
        int left;
        int top;
        int reserved;
    }

    /**
     * Key sizes are derived from the current screen instead of fixed dp values,
     * so the same layout stays proportional on every resolution.  Each mode has
     * a different height budget: the full keypad is short, T9 is taller because
     * it has seven rows, and the PSP-style pad sits in between.
     */
    private Geometry computeGeometry(int w, int h) {
        Geometry g = new Geometry();
        int min = Math.min(w, h);
        boolean landscape = w > h;
        int pad = Math.max(dp(2), Math.round(min * 0.006f));
        int gap = Math.max(dp(2), Math.round(min * 0.008f));
        int cols;
        int rows;
        float heightRatio;
        float keyCap;
        int layoutMode = mode == MODE_CUSTOM ? customTemplate : mode;
        if (layoutMode == MODE_FULL || layoutMode == MODE_FULL_SWAPPED) {
            cols = 7;
            rows = 3;
            heightRatio = landscape ? 0.42f : 0.34f;
            keyCap = 0.22f;
        } else if (layoutMode == MODE_T9) {
            cols = 3;
            rows = 7;
            heightRatio = landscape ? 0.50f : 0.46f;
            keyCap = 0.165f;
        } else {
            cols = 3;
            rows = 3;
            heightRatio = landscape ? 0.34f : 0.26f;
            keyCap = 0.20f;
        }

        int availW = w - pad * 2 - gap * (cols - 1);
        int availH = Math.round(h * heightRatio) - pad * 2 - gap * (rows - 1);
        int key = Math.min(Math.max(1, availW / cols), Math.max(1, availH / rows));
        key = Math.min(key, Math.max(dp(22), Math.round(min * keyCap)));
        if (mode == MODE_CUSTOM) {
            key = Math.max(dp(20), Math.round(key * customScale / 100f));
            key = Math.min(key, Math.max(1, availW / cols));
        }

        int maxTotalH = Math.round(h * 0.60f);
        if (key * rows + gap * (rows - 1) + pad * 2 > maxTotalH) {
            key = Math.max(dp(16),
                    (maxTotalH - pad * 2 - gap * (rows - 1)) / rows);
        }

        int totalW = key * cols + gap * (cols - 1);
        int totalH = key * rows + gap * (rows - 1);
        g.keyW = key;
        g.keyH = key;
        g.left = (w - totalW) / 2;
        g.top = h - pad - totalH;
        g.reserved = Math.min(h, totalH + pad * 2);
        return g;
    }

    private void applyLayout() {
        int w = getWidth();
        int h = getHeight();
        if (mode == MODE_HIDDEN) {
            notifyLayoutChanged();
            return;
        }
        if (w <= 0 || h <= 0 || keys.isEmpty()) {
            return;
        }

        Geometry geo = computeGeometry(w, h);
        int gap = Math.max(dp(2), Math.round(Math.min(w, h) * 0.008f));

        for (Key key : keys) {
            int row;
            int col;
            int layoutMode = mode == MODE_CUSTOM ? customTemplate : mode;
            if (layoutMode == MODE_T9) {
                int[] rc = t9Position(key.spec.code);
                row = rc[0];
                col = rc[1];
            } else if (layoutMode == MODE_FULL_SWAPPED) {
                row = key.spec.fullRow;
                col = key.spec.fullCol <= 2
                        ? key.spec.fullCol + 4 : key.spec.fullCol - 3;
            } else {
                row = layoutMode == MODE_FULL ? key.spec.fullRow : key.spec.simpleRow;
                col = layoutMode == MODE_FULL ? key.spec.fullCol : key.spec.simpleCol;
            }

            int keyW = Math.max(dp(18), Math.round(geo.keyW * key.scalePercent / 100f));
            int keyH = Math.max(dp(18), Math.round(geo.keyH * key.scalePercent / 100f));

            if (!key.hasPosition) {
                // Default layouts stay anchored to the bottom and are recomputed
                // on every relayout, so rotation or a resolution change never
                // leaves keys in stale pixel positions.
                key.fx = (geo.left + col * (geo.keyW + gap)) / (float) w;
                key.fy = (geo.top + row * (geo.keyH + gap)) / (float) h;
            }

            int x = Math.round(key.fx * w);
            int y = Math.round(key.fy * h);
            x = clamp(x, 0, Math.max(0, w - keyW));
            y = clamp(y, 0, Math.max(0, h - keyH));

            LayoutParams lp = (LayoutParams) key.view.getLayoutParams();
            if (lp == null) {
                lp = new LayoutParams(keyW, keyH);
            }
            lp.width = keyW;
            lp.height = keyH;
            lp.leftMargin = x;
            lp.topMargin = y;
            key.view.setLayoutParams(lp);
            updateKeyTextSize(key.view, key.spec, keyH);
            key.view.setVisibility(key.visible ? VISIBLE : GONE);
        }
        notifyLayoutChanged();
    }

    private void updateKeyTextSize(TextView view, KeySpec spec, int keyH) {
        float factor;
        if (spec.label.length() >= 3) {
            factor = 0.22f;
        } else if (spec.label.length() == 2) {
            factor = 0.30f;
        } else {
            factor = 0.38f;
        }
        float size = Math.max(dp(9), keyH * factor);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private static int clamp(int value, int min, int max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }
}
