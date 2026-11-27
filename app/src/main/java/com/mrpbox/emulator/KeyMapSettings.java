package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.SparseIntArray;
import android.view.KeyEvent;

import javax.microedition.lcdui.Canvas;

import ru.playsoftware.j2meloader.config.ProfileModel;

/**
 * Global physical-key mapping shared by MRP and J2ME games.
 *
 * <p>Keys are stored as Android key code -> game keypad action. The action
 * codes are the same ones used by {@link KeypadView}.</p>
 */
public final class KeyMapSettings {
    private static final String PREFS = "mrpbox_keymap";
    private static final String KEY_MAP = "mapping";

    public static final int ACTION_UP = 12;
    public static final int ACTION_DOWN = 13;
    public static final int ACTION_LEFT = 14;
    public static final int ACTION_RIGHT = 15;
    public static final int ACTION_OK = 20;
    public static final int ACTION_SOFT_LEFT = 17;
    public static final int ACTION_SOFT_RIGHT = 18;
    public static final int ACTION_CALL = 19;
    public static final int ACTION_HANG_UP = 16;

    /** Actions in the order shown in the mapping screen. */
    public static final int[] ACTIONS = {
            ACTION_SOFT_LEFT, ACTION_SOFT_RIGHT, ACTION_CALL, ACTION_HANG_UP,
            ACTION_LEFT, ACTION_RIGHT, ACTION_UP, ACTION_DOWN, ACTION_OK,
            1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 10, 11
    };

    private KeyMapSettings() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static SparseIntArray defaults() {
        SparseIntArray map = new SparseIntArray();
        map.put(KeyEvent.KEYCODE_SOFT_LEFT, ACTION_SOFT_LEFT);
        map.put(KeyEvent.KEYCODE_SOFT_RIGHT, ACTION_SOFT_RIGHT);
        map.put(KeyEvent.KEYCODE_CALL, ACTION_CALL);
        map.put(KeyEvent.KEYCODE_ENDCALL, ACTION_HANG_UP);
        map.put(KeyEvent.KEYCODE_DPAD_LEFT, ACTION_LEFT);
        map.put(KeyEvent.KEYCODE_DPAD_RIGHT, ACTION_RIGHT);
        map.put(KeyEvent.KEYCODE_DPAD_UP, ACTION_UP);
        map.put(KeyEvent.KEYCODE_DPAD_DOWN, ACTION_DOWN);
        map.put(KeyEvent.KEYCODE_DPAD_CENTER, ACTION_OK);
        map.put(KeyEvent.KEYCODE_ENTER, ACTION_OK);
        map.put(KeyEvent.KEYCODE_BUTTON_A, ACTION_OK);
        map.put(KeyEvent.KEYCODE_0, 0);
        map.put(KeyEvent.KEYCODE_1, 1);
        map.put(KeyEvent.KEYCODE_2, 2);
        map.put(KeyEvent.KEYCODE_3, 3);
        map.put(KeyEvent.KEYCODE_4, 4);
        map.put(KeyEvent.KEYCODE_5, 5);
        map.put(KeyEvent.KEYCODE_6, 6);
        map.put(KeyEvent.KEYCODE_7, 7);
        map.put(KeyEvent.KEYCODE_8, 8);
        map.put(KeyEvent.KEYCODE_9, 9);
        map.put(KeyEvent.KEYCODE_STAR, 10);
        map.put(KeyEvent.KEYCODE_POUND, 11);
        return map;
    }

    public static SparseIntArray load(Context context) {
        String value = prefs(context).getString(KEY_MAP, null);
        if (value == null) {
            return defaults();
        }
        SparseIntArray map = new SparseIntArray();
        try {
            for (String part : value.split(";")) {
                int colon = part.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                map.put(Integer.parseInt(part.substring(0, colon)),
                        Integer.parseInt(part.substring(colon + 1)));
            }
        } catch (Exception ignored) {
            return defaults();
        }
        return map;
    }

    public static void save(Context context, SparseIntArray map) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < map.size(); i++) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(map.keyAt(i)).append(':').append(map.valueAt(i));
        }
        prefs(context).edit().putString(KEY_MAP, sb.toString()).apply();
    }

    public static void reset(Context context) {
        prefs(context).edit().remove(KEY_MAP).apply();
    }

    /** One physical key per action; the previous binding is removed. */
    public static void assign(SparseIntArray map, int action, int keyCode) {
        for (int i = map.size() - 1; i >= 0; i--) {
            if (map.valueAt(i) == action) {
                map.removeAt(i);
            }
        }
        map.put(keyCode, action);
    }

    public static int actionForKey(SparseIntArray map, int keyCode) {
        return map.get(keyCode, -1);
    }

    public static int keyForAction(SparseIntArray map, int action) {
        for (int i = 0; i < map.size(); i++) {
            if (map.valueAt(i) == action) {
                return map.keyAt(i);
            }
        }
        return Integer.MIN_VALUE;
    }

    public static String actionLabel(int action) {
        switch (action) {
            case ACTION_UP:
                return AppText.Controls.UP;
            case ACTION_DOWN:
                return AppText.Controls.DOWN;
            case ACTION_LEFT:
                return AppText.Controls.LEFT;
            case ACTION_RIGHT:
                return AppText.Controls.RIGHT;
            case ACTION_OK:
                return AppText.Controls.OK;
            case ACTION_SOFT_LEFT:
                return AppText.Keypad.SOFT_LEFT;
            case ACTION_SOFT_RIGHT:
                return AppText.Keypad.SOFT_RIGHT;
            case ACTION_CALL:
                return AppText.Keypad.CALL;
            case ACTION_HANG_UP:
                return AppText.Keypad.HANG_UP;
            case 10:
                return AppText.Controls.STAR;
            case 11:
                return AppText.Controls.POUND;
            default:
                return AppText.Controls.NUMBER_PREFIX + action;
        }
    }

    public static String keyName(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                return AppText.Controls.KEY_DPAD_UP;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                return AppText.Controls.KEY_DPAD_DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return AppText.Controls.KEY_DPAD_LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return AppText.Controls.KEY_DPAD_RIGHT;
            case KeyEvent.KEYCODE_DPAD_CENTER:
                return AppText.Controls.KEY_DPAD_CENTER;
            case KeyEvent.KEYCODE_SOFT_LEFT:
                return AppText.Controls.KEY_SOFT_LEFT;
            case KeyEvent.KEYCODE_SOFT_RIGHT:
                return AppText.Controls.KEY_SOFT_RIGHT;
            case KeyEvent.KEYCODE_CALL:
                return AppText.Controls.KEY_CALL;
            case KeyEvent.KEYCODE_ENDCALL:
                return AppText.Controls.KEY_ENDCALL;
            case KeyEvent.KEYCODE_STAR:
                return AppText.Controls.STAR;
            case KeyEvent.KEYCODE_POUND:
                return AppText.Controls.POUND;
            case KeyEvent.KEYCODE_ENTER:
                return AppText.Controls.KEY_ENTER;
            case KeyEvent.KEYCODE_SPACE:
                return AppText.Controls.KEY_SPACE;
            case KeyEvent.KEYCODE_TAB:
                return AppText.Controls.KEY_TAB;
            case KeyEvent.KEYCODE_DEL:
                return AppText.Controls.KEY_DEL;
            case KeyEvent.KEYCODE_MENU:
                return AppText.Controls.KEY_MENU;
            case KeyEvent.KEYCODE_HOME:
                return AppText.Controls.KEY_HOME;
            case KeyEvent.KEYCODE_BACK:
                return AppText.Controls.KEY_BACK;
            case KeyEvent.KEYCODE_CAMERA:
                return AppText.Controls.KEY_CAMERA;
            case KeyEvent.KEYCODE_VOLUME_UP:
                return AppText.Controls.KEY_VOLUME_UP;
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                return AppText.Controls.KEY_VOLUME_DOWN;
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_SHIFT_RIGHT:
                return AppText.Controls.KEY_SHIFT;
            case KeyEvent.KEYCODE_ALT_LEFT:
            case KeyEvent.KEYCODE_ALT_RIGHT:
                return AppText.Controls.KEY_ALT;
            case KeyEvent.KEYCODE_BUTTON_A:
                return AppText.Controls.KEY_BUTTON_A;
            case KeyEvent.KEYCODE_BUTTON_B:
                return AppText.Controls.KEY_BUTTON_B;
            case KeyEvent.KEYCODE_BUTTON_X:
                return AppText.Controls.KEY_BUTTON_X;
            case KeyEvent.KEYCODE_BUTTON_Y:
                return AppText.Controls.KEY_BUTTON_Y;
            default:
                break;
        }
        String name = KeyEvent.keyCodeToString(keyCode);
        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
            return String.valueOf(keyCode - KeyEvent.KEYCODE_0);
        }
        if (name != null && name.startsWith("KEYCODE_")) {
            name = name.substring("KEYCODE_".length()).replace('_', ' ');
        }
        return name == null || name.length() == 0
                ? AppText.Controls.KEY_UNKNOWN + keyCode : name;
    }

    public static boolean isCapturable(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_SHIFT_RIGHT:
            case KeyEvent.KEYCODE_ALT_LEFT:
            case KeyEvent.KEYCODE_ALT_RIGHT:
            case KeyEvent.KEYCODE_CTRL_LEFT:
            case KeyEvent.KEYCODE_CTRL_RIGHT:
                return false;
            default:
                return true;
        }
    }

    /**
     * Merges the global mapping into a J2ME profile and updates the runtime
     * key mapper.  Called after the activity has loaded its profile.
     */
    public static void applyToJ2me(Context context, ProfileModel profile) {
        SparseIntArray global = load(context);
        SparseIntArray merged = profile.keyMappings == null
                ? new SparseIntArray() : profile.keyMappings.clone();
        for (int i = 0; i < global.size(); i++) {
            int midp = midpKey(global.valueAt(i));
            if (midp != Integer.MIN_VALUE) {
                merged.put(global.keyAt(i), midp);
            }
        }
        profile.keyMappings = merged;
    }

    private static int midpKey(int action) {
        if (action >= 0 && action <= 9) {
            return Canvas.KEY_NUM0 + action;
        }
        switch (action) {
            case 10:
                return Canvas.KEY_STAR;
            case 11:
                return Canvas.KEY_POUND;
            case ACTION_UP:
                return Canvas.KEY_UP;
            case ACTION_DOWN:
                return Canvas.KEY_DOWN;
            case ACTION_LEFT:
                return Canvas.KEY_LEFT;
            case ACTION_RIGHT:
                return Canvas.KEY_RIGHT;
            case ACTION_OK:
                // The confirm/select key is the J2ME FIRE action (J2ME Loader's
                // "F" key), not the numeric key 5.
                return Canvas.KEY_FIRE;
            case ACTION_SOFT_LEFT:
                return Canvas.KEY_SOFT_LEFT;
            case ACTION_SOFT_RIGHT:
                return Canvas.KEY_SOFT_RIGHT;
            case ACTION_CALL:
                return Canvas.KEY_SEND;
            case ACTION_HANG_UP:
                return Canvas.KEY_END;
            default:
                return Integer.MIN_VALUE;
        }
    }
}
