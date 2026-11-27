package com.mrpbox.emulator;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistent list of Symbian apps that were installed through mrpBox.
 *
 * <p>Reading the EKA2L1 app list requires booting the native Symbian core,
 * which is far too expensive to do every time the library is rescanned.  The
 * names/UIDs are therefore cached in a small JSON file; the EKA2L1 core stays
 * idle until the user actually imports, launches or removes a Symbian app.</p>
 */
public final class SymbianStore {
    private static final String FILE_NAME = "symbian_apps.json";
    private static final String PREFIX = "symbian://";

    private SymbianStore() {
    }

    public static String pathFor(long uid) {
        return PREFIX + uid;
    }

    public static boolean isSymbianPath(String path) {
        return path != null && path.startsWith(PREFIX);
    }

    public static long uidFromPath(String path) {
        if (!isSymbianPath(path)) {
            return -1L;
        }
        try {
            return Long.parseLong(path.substring(PREFIX.length()));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    public static synchronized List<MrpInfo> load(Context context) {
        List<MrpInfo> result = new ArrayList<MrpInfo>();
        JSONArray array = read(context);
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object == null) {
                continue;
            }
            MrpInfo info = new MrpInfo();
            info.symbian = true;
            info.valid = true;
            info.available = true;
            info.symbianUid = object.optLong("uid", 0L);
            info.name = object.optString("name", "");
            String source = object.optString("source", "");
            info.sourceName = source;
            info.fileName = source.length() > 0 ? source : info.name;
            info.path = pathFor(info.symbianUid);
            info.size = object.optLong("size", 0L);
            info.modified = object.optLong("time", 0L);
            info.vendor = "Symbian S60v3";
            info.iconPath = object.optString("icon", "");
            if (info.name.length() == 0) {
                info.name = info.fileName;
            }
            if (info.iconPath.length() == 0) {
                info.iconPath = null;
            }
            result.add(info);
        }
        return result;
    }

    public static synchronized void put(Context context, long uid, String name,
                                        String source, long size, String iconPath) {
        if (uid == 0L) {
            return;
        }
        JSONArray array = read(context);
        JSONArray next = new JSONArray();
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object != null && object.optLong("uid", 0L) == uid) {
                continue;
            }
            next.put(object);
        }
        JSONObject entry = new JSONObject();
        try {
            entry.put("uid", uid);
            entry.put("name", name == null ? "" : name);
            entry.put("source", source == null ? "" : source);
            entry.put("size", size);
            entry.put("time", System.currentTimeMillis());
            entry.put("icon", iconPath == null ? "" : iconPath);
        } catch (Exception ignored) {
        }
        next.put(entry);
        write(context, next);
    }

    /** Updates the cached icon path of one entry. */
    public static synchronized void updateIcon(Context context, long uid, String iconPath) {
        JSONArray array = read(context);
        boolean changed = false;
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object != null && object.optLong("uid", 0L) == uid) {
                try {
                    object.put("icon", iconPath == null ? "" : iconPath);
                    changed = true;
                } catch (Exception ignored) {
                }
            }
        }
        if (changed) {
            write(context, array);
        }
    }

    /** Keeps only the given UIDs (used to remove stale/non-launchable entries). */
    public static synchronized void retain(Context context, java.util.Set<Long> uids) {
        JSONArray array = read(context);
        JSONArray next = new JSONArray();
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object != null && uids.contains(object.optLong("uid", 0L))) {
                next.put(object);
            }
        }
        write(context, next);
    }

    public static synchronized boolean contains(Context context, long uid) {        JSONArray array = read(context);
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object != null && object.optLong("uid", 0L) == uid) {
                return true;
            }
        }
        return false;
    }

    public static synchronized void remove(Context context, long uid) {        JSONArray array = read(context);
        JSONArray next = new JSONArray();
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object != null && object.optLong("uid", 0L) == uid) {
                continue;
            }
            next.put(object);
        }
        write(context, next);
    }

    private static File file(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    private static JSONArray read(Context context) {
        File file = file(context);
        if (!file.isFile() || file.length() == 0) {
            return new JSONArray();
        }
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return new JSONArray(out.toString("UTF-8"));
        } catch (Exception e) {
            return new JSONArray();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void write(Context context, JSONArray array) {
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(file(context));
            out.write(array.toString().getBytes("UTF-8"));
        } catch (Exception ignored) {
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
        }
    }
}
