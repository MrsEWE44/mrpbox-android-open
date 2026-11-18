package com.mrpbox.emulator;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Persistent "recently played" list.  A small JSON file is used instead of
 * SharedPreferences so the history survives backup/restore together with the
 * rest of the app's files directory.
 */
public final class HistoryStore {
    private static final String FILE_NAME = "game_history.json";
    private static final int MAX_ENTRIES = 200;

    private HistoryStore() {
    }

    public static synchronized List<MrpInfo> load(Context context) {
        List<MrpInfo> list = read(context);
        for (MrpInfo info : list) {
            info.fromHistory = true;
            info.available = new File(info.path).isFile();
        }
        sortRecent(list);
        return list;
    }

    public static synchronized void recordLaunch(Context context, MrpInfo info) {
        if (context == null || info == null || info.path == null || info.path.length() == 0) {
            return;
        }
        List<MrpInfo> list = read(context);
        MrpInfo target = null;
        for (MrpInfo item : list) {
            if (info.path.equals(item.path)) {
                target = item;
                break;
            }
        }
        if (target == null) {
            target = new MrpInfo();
            target.path = info.path;
            target.playCount = 0;
            list.add(target);
        }
        copyMetadata(info, target);
        target.lastPlayed = System.currentTimeMillis();
        target.playCount = Math.max(1, target.playCount + 1);
        target.fromHistory = true;
        target.available = true;
        sortRecent(list);
        while (list.size() > MAX_ENTRIES) {
            list.remove(list.size() - 1);
        }
        write(context, list);
    }

    public static synchronized void addPlayTime(Context context, String path, long millis) {
        if (context == null || path == null || path.length() == 0 || millis <= 0) {
            return;
        }
        List<MrpInfo> list = read(context);
        for (MrpInfo item : list) {
            if (path.equals(item.path)) {
                item.totalPlayMs += millis;
                write(context, list);
                return;
            }
        }
    }

    public static synchronized void remove(Context context, String path) {
        if (context == null || path == null) {
            return;
        }
        List<MrpInfo> list = read(context);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (path.equals(list.get(i).path)) {
                list.remove(i);
            }
        }
        write(context, list);
    }

    public static synchronized void clear(Context context) {
        if (context == null) {
            return;
        }
        File file = historyFile(context);
        if (file.exists()) {
            file.delete();
        }
    }

    private static File historyFile(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    private static List<MrpInfo> read(Context context) {
        List<MrpInfo> list = new ArrayList<MrpInfo>();
        File file = historyFile(context);
        if (!file.isFile()) {
            return list;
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
            JSONArray array = new JSONArray(new String(out.toByteArray(), StandardCharsets.UTF_8));
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) {
                    continue;
                }
                String path = object.optString("path", "");
                if (path.length() == 0) {
                    continue;
                }
                MrpInfo info = new MrpInfo();
                info.path = path;
                info.fileName = object.optString("fileName", new File(path).getName());
                info.name = object.optString("name", "");
                info.headerName = object.optString("headerName", "");
                info.vendor = object.optString("vendor", "");
                info.author = object.optString("author", "");
                info.detail = object.optString("detail", "");
                info.appId = object.optInt("appId", 0);
                info.version = object.optInt("version", 0);
                info.screenWidth = object.optInt("screenWidth", 240);
                info.screenHeight = object.optInt("screenHeight", 320);
                info.size = object.optLong("size", 0L);
                info.modified = object.optLong("modified", 0L);
                info.lastPlayed = object.optLong("lastPlayed", 0L);
                info.playCount = object.optInt("playCount", 0);
                info.totalPlayMs = object.optLong("totalPlayMs", 0L);
                info.fromHistory = true;
                list.add(info);
            }
        } catch (Exception ignored) {
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
        return list;
    }

    private static void write(Context context, List<MrpInfo> list) {
        JSONArray array = new JSONArray();
        for (MrpInfo info : list) {
            JSONObject object = new JSONObject();
            try {
                object.put("path", info.path);
                object.put("fileName", info.fileName);
                object.put("name", info.name);
                object.put("headerName", info.headerName);
                object.put("vendor", info.vendor);
                object.put("author", info.author);
                object.put("detail", info.detail);
                object.put("appId", info.appId);
                object.put("version", info.version);
                object.put("screenWidth", info.screenWidth);
                object.put("screenHeight", info.screenHeight);
                object.put("size", info.size);
                object.put("modified", info.modified);
                object.put("lastPlayed", info.lastPlayed);
                object.put("playCount", info.playCount);
                object.put("totalPlayMs", info.totalPlayMs);
                array.put(object);
            } catch (Exception ignored) {
            }
        }

        File file = historyFile(context);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return;
        }
        File temp = new File(parent, FILE_NAME + ".tmp");
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(temp);
            out.write(array.toString().getBytes(StandardCharsets.UTF_8));
            out.close();
            out = null;
            if (!temp.renameTo(file)) {
                file.delete();
                if (!temp.renameTo(file)) {
                    temp.delete();
                }
            }
        } catch (Exception ignored) {
            temp.delete();
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void copyMetadata(MrpInfo from, MrpInfo to) {
        to.fileName = from.fileName;
        to.name = from.name;
        to.headerName = from.headerName;
        to.vendor = from.vendor;
        to.author = from.author;
        to.detail = from.detail;
        to.appId = from.appId;
        to.version = from.version;
        to.screenWidth = from.screenWidth;
        to.screenHeight = from.screenHeight;
        to.size = from.size;
        to.modified = from.modified;
    }

    private static void sortRecent(List<MrpInfo> list) {
        Collections.sort(list, new Comparator<MrpInfo>() {
            @Override
            public int compare(MrpInfo a, MrpInfo b) {
                if (a.lastPlayed == b.lastPlayed) {
                    return b.playCount - a.playCount;
                }
                return a.lastPlayed > b.lastPlayed ? -1 : 1;
            }
        });
    }
}
