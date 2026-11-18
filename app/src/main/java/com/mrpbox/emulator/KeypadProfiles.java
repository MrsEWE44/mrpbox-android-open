package com.mrpbox.emulator;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Named, reusable custom keypad layouts.  The presets (full, PSP, T9) stay
 * built-in; every entry here is a user-created layout that can be selected in
 * the main settings screen and while a game is running.
 */
public final class KeypadProfiles {
    private static final String PREFS = "mrpbox_keypad";
    private static final String KEY_IDS = "custom_profile_ids";
    private static final String KEY_ACTIVE = "custom_profile_active";
    private static final String KEY_PREFIX = "custom_profile_";

    public static final class Profile {
        public final String id;
        public String name;
        public String layout;
        public int scale;
        /** Base preset used when the custom layout has no saved positions. */
        public int template;

        Profile(String id, String name, String layout, int scale, int template) {
            this.id = id;
            this.name = name;
            this.layout = layout == null ? "" : layout;
            this.scale = scale < 50 ? 50 : (scale > 180 ? 180 : scale);
            this.template = template;
        }
    }

    private KeypadProfiles() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static List<Profile> list(Context context) {
        List<Profile> result = new ArrayList<Profile>();
        try {
            JSONArray ids = new JSONArray(prefs(context).getString(KEY_IDS, "[]"));
            for (int i = 0; i < ids.length(); i++) {
                String id = ids.optString(i);
                Profile profile = load(context, id);
                if (profile != null) {
                    result.add(profile);
                }
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    public static Profile load(Context context, String id) {
        if (id == null || id.length() == 0) {
            return null;
        }
        try {
            String raw = prefs(context).getString(KEY_PREFIX + id, "");
            if (raw == null || raw.length() == 0) {
                return null;
            }
            JSONObject object = new JSONObject(raw);
            return new Profile(id,
                    object.optString("name", AppText.CUSTOM_LAYOUT),
                    object.optString("layout", ""),
                    object.optInt("scale", 100),
                    clampTemplate(object.optInt("template", KeypadView.MODE_FULL)));
        } catch (Exception ignored) {
            return null;
        }
    }

    public static Profile active(Context context) {
        String activeId = prefs(context).getString(KEY_ACTIVE, "");
        Profile active = load(context, activeId);
        if (active != null) {
            return active;
        }
        List<Profile> profiles = list(context);
        if (!profiles.isEmpty()) {
            select(context, profiles.get(0).id);
            return profiles.get(0);
        }
        return create(context, nextDefaultName(context));
    }

    public static String activeId(Context context) {
        return active(context).id;
    }

    public static String activeName(Context context) {
        return active(context).name;
    }

    public static String activeLayout(Context context) {
        return active(context).layout;
    }

    public static int activeScale(Context context) {
        return active(context).scale;
    }

    public static Profile create(Context context, String name) {
        return create(context, name, KeypadView.MODE_FULL);
    }

    public static Profile create(Context context, String name, int template) {
        String id = String.valueOf(System.currentTimeMillis());
        int suffix = 1;
        while (prefs(context).contains(KEY_PREFIX + id)) {
            id = System.currentTimeMillis() + "_" + suffix++;
        }
        Profile profile = new Profile(id, cleanName(name), "", 100, clampTemplate(template));
        save(context, profile);
        JSONArray ids = ids(context);
        ids.put(id);
        prefs(context).edit().putString(KEY_IDS, ids.toString())
                .putString(KEY_ACTIVE, id).apply();
        return profile;
    }

    public static void select(Context context, String id) {
        if (load(context, id) != null) {
            prefs(context).edit().putString(KEY_ACTIVE, id).apply();
        }
    }

    public static void rename(Context context, String id, String name) {
        Profile profile = load(context, id);
        if (profile == null) {
            return;
        }
        profile.name = cleanName(name);
        save(context, profile);
    }

    public static void delete(Context context, String id) {
        JSONArray old = ids(context);
        JSONArray next = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            String value = old.optString(i);
            if (!id.equals(value)) {
                next.put(value);
            }
        }
        SharedPreferences.Editor editor = prefs(context).edit();
        editor.putString(KEY_IDS, next.toString());
        editor.remove(KEY_PREFIX + id);
        if (id.equals(prefs(context).getString(KEY_ACTIVE, ""))) {
            editor.remove(KEY_ACTIVE);
        }
        editor.apply();
    }

    public static void saveLayout(Context context, String id, String layout) {
        Profile profile = load(context, id);
        if (profile == null) {
            return;
        }
        profile.layout = layout == null ? "" : layout;
        save(context, profile);
    }

    public static void saveScale(Context context, String id, int scale) {
        Profile profile = load(context, id);
        if (profile == null) {
            return;
        }
        profile.scale = scale;
        save(context, profile);
    }

    public static void reset(Context context, String id) {
        Profile profile = load(context, id);
        if (profile == null) {
            return;
        }
        profile.layout = "";
        profile.scale = 100;
        save(context, profile);
    }

    public static void setTemplate(Context context, String id, int template) {
        Profile profile = load(context, id);
        if (profile == null) {
            return;
        }
        profile.template = clampTemplate(template);
        // A template is a starting point; existing dragged positions reset.
        profile.layout = "";
        save(context, profile);
    }

    public static int template(Context context) {
        return active(context).template;
    }

    private static int clampTemplate(int template) {
        return template == KeypadView.MODE_SIMPLE
                || template == KeypadView.MODE_T9
                || template == KeypadView.MODE_FULL_SWAPPED
                ? template : KeypadView.MODE_FULL;
    }

    public static String nextDefaultName(Context context) {
        List<Profile> profiles = list(context);
        for (int n = 1; n < 1000; n++) {
            String candidate = AppText.Keypad.CUSTOM_LAYOUT_PREFIX + n;
            boolean used = false;
            for (Profile profile : profiles) {
                if (candidate.equals(profile.name)) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return candidate;
            }
        }
        return AppText.CUSTOM_LAYOUT;
    }

    private static void save(Context context, Profile profile) {
        try {
            JSONObject object = new JSONObject();
            object.put("name", profile.name);
            object.put("layout", profile.layout);
            object.put("scale", profile.scale);
            object.put("template", profile.template);
            prefs(context).edit()
                    .putString(KEY_PREFIX + profile.id, object.toString())
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private static JSONArray ids(Context context) {
        try {
            return new JSONArray(prefs(context).getString(KEY_IDS, "[]"));
        } catch (Exception ignored) {
            return new JSONArray();
        }
    }

    private static String cleanName(String name) {
        if (name == null || name.trim().length() == 0) {
            return AppText.CUSTOM_LAYOUT;
        }
        String value = name.trim();
        return value.length() > 24 ? value.substring(0, 24) : value;
    }
}
