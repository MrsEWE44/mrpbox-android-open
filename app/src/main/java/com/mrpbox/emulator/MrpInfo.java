package com.mrpbox.emulator;

/**
 * Parsed metadata for one MRP file plus the local history counters used by the
 * game library and the history screen.
 */
public final class MrpInfo {
    public String path = "";
    public String fileName = "";
    /** Original file name chosen by the user when a JAR was imported. */
    public String sourceName = "";
    /** Human readable game label stored at offset 28 in the MRP header. */
    public String name = "";
    /** Internal file name stored at offset 16 in the MRP header. */
    public String headerName = "";
    public String vendor = "";
    public String author = "";
    public String detail = "";
    public int appId = 0;
    public int version = 0;
    public int screenWidth = 240;
    public int screenHeight = 320;

    public long size = 0L;
    public long modified = 0L;

    public long lastPlayed = 0L;
    public int playCount = 0;
    public long totalPlayMs = 0L;

    public boolean valid = false;
    public boolean available = true;
    public boolean fromHistory = false;
    /** True for a J2ME/JAR app stored under files/jar. */
    public boolean j2me = false;
    /** True for a Symbian S60 app installed through the bundled EKA2L1 core. */
    public boolean symbian = false;
    /** EKA2L1 application UID (only meaningful when {@link #symbian} is set). */
    public long symbianUid = 0L;
    /** Absolute path to a real icon image, or empty when only a letter icon exists. */
    public String iconPath;

    // Lightweight summary of the per-MRP parameter file, filled while the
    // library is scanned.  It is not persisted in the history JSON.
    public boolean hasGameConfig = false;
    public int configWidth = 240;
    public int configHeight = 320;
    public int configOrientation = AppSettings.ORIENTATION_PORTRAIT;
    public int configSpeed = 100;
    public int configKeypadMode = KeypadView.MODE_FULL;

    public String displayName() {
        if (name != null) {
            String trimmed = name.trim();
            if (trimmed.length() > 0) {
                return trimmed;
            }
        }
        if (headerName != null) {
            String trimmed = headerName.trim();
            if (trimmed.length() > 0) {
                return stripExtension(trimmed);
            }
        }
        String base = stripExtension(fileName == null ? "" : fileName);
        return base.length() == 0 ? AppText.Main.UNNAMED_MRP : base;
    }

    public String versionLabel() {
        return version > 0 ? "v" + version : "";
    }

    public String appIdLabel() {
        return appId > 0 ? String.format(java.util.Locale.US, "%d (0x%X)", appId, appId) : AppText.UNKNOWN;
    }

    public String screenLabel() {
        int w = screenWidth > 0 ? screenWidth : 240;
        int h = screenHeight > 0 ? screenHeight : 320;
        return w + " × " + h;
    }

    public static String stripExtension(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        int dot = trimmed.lastIndexOf('.');
        if (dot > 0) {
            return trimmed.substring(0, dot);
        }
        return trimmed;
    }

    public static MrpInfo copyOf(MrpInfo other) {
        MrpInfo info = new MrpInfo();
        if (other != null) {
            info.path = other.path;
            info.fileName = other.fileName;
            info.name = other.name;
            info.headerName = other.headerName;
            info.vendor = other.vendor;
            info.author = other.author;
            info.detail = other.detail;
            info.appId = other.appId;
            info.version = other.version;
            info.screenWidth = other.screenWidth;
            info.screenHeight = other.screenHeight;
            info.size = other.size;
            info.modified = other.modified;
            info.lastPlayed = other.lastPlayed;
            info.playCount = other.playCount;
            info.totalPlayMs = other.totalPlayMs;
            info.valid = other.valid;
            info.available = other.available;
            info.fromHistory = other.fromHistory;
            info.j2me = other.j2me;
            info.symbian = other.symbian;
            info.symbianUid = other.symbianUid;
            info.iconPath = other.iconPath;
        }
        return info;
    }
}
