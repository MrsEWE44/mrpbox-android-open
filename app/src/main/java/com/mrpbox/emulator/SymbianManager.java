package com.mrpbox.emulator;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Environment;

import com.github.eka2l1.emu.Emulator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Thin bridge between the mrpBox game library and the EKA2L1 Symbian runtime.
 *
 * <p>The heavy lifting (SIS unpacking, device (firmware) installation, guest
 * process launching) is done by the prebuilt EKA2L1 native library.  This
 * helper only keeps the runtime initialized, locates the 5320 firmware and
 * converts EKA2L1 app entries into values the library UI understands.</p>
 */
public final class SymbianManager {
    /** Intent extras understood by EmulatorActivity. */
    public static final String EXTRA_APP_UID = "appUid";
    public static final String EXTRA_APP_NAME = "appName";

    public static final String RUNTIME_ACTIVITY = "com.github.eka2l1.emu.EmulatorActivity";

    private static final String FIRMWARE_DIR_NAME = "firmware";

    /** ensureDevice() results. */
    public static final int DEVICE_READY = 0;
    public static final int DEVICE_FIRMWARE_INSTALLED = 1;
    public static final int DEVICE_NO_FIRMWARE = 2;
    public static final int DEVICE_ERROR = 3;

    private static boolean initialized;
    private static String lastError = "";

    private SymbianManager() {
    }

    public static final class AppEntry {
        public long uid;
        public String name;

        AppEntry(long uid, String name) {
            this.uid = uid;
            this.name = name;
        }
    }

    /** True once the native core has been started in this process. */
    public static synchronized boolean isInitialized() {
        return initialized;
    }

    public static final class Firmware {
        public File rom;
        public File rpkg;

        public boolean complete() {
            return rom != null && rom.isFile() && rom.length() > 0;
        }
    }

    public static final class InstallResult {
        public boolean ok;
        /** Firmware was just installed; the process must be restarted. */
        public boolean needRestart;
        public String error;
        public final List<AppEntry> added = new ArrayList<AppEntry>();
    }

    // ------------------------------------------------------------------
    // Runtime setup
    // ------------------------------------------------------------------

    /** True on devices whose ABI has a bundled EKA2L1 core. */
    public static boolean isSupported() {
        for (String abi : Build.SUPPORTED_ABIS) {
            if ("arm64-v8a".equals(abi) || "armeabi-v7a".equals(abi)
                    || "x86_64".equals(abi) || "x86".equals(abi)) {
                return true;
            }
        }
        return false;
    }

    /**
     * EKA2L1 renders through an OpenGL ES 3 context; the core aborts deep in
     * the driver when the device only offers ES 2 (typical for older x86
     * emulator images), so the version is checked up front.
     */
    public static boolean hasGles3(Context context) {
        try {
            ActivityManager manager =
                    (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (manager != null) {
                android.content.pm.ConfigurationInfo info = manager.getDeviceConfigurationInfo();
                if (info != null && info.reqGlEsVersion >= 0x30000) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        // Older emulator system images (for example the API 25 x86 image) keep
        // ro.opengles.version at 2.0 even when the emulator is started with
        // GLESDynamicVersion and the actual EGL implementation offers ES 3.x.
        // Ask EGL directly instead of trusting the property.
        return probeGles3Context();
    }

    /** Creates a throw-away ES3 pbuffer context to test the real driver. */
    private static boolean probeGles3Context() {
        android.opengl.EGLDisplay display = android.opengl.EGL14.EGL_NO_DISPLAY;
        android.opengl.EGLContext eglContext = android.opengl.EGL14.EGL_NO_CONTEXT;
        android.opengl.EGLSurface surface = android.opengl.EGL14.EGL_NO_SURFACE;
        try {
            display = android.opengl.EGL14.eglGetDisplay(android.opengl.EGL14.EGL_DEFAULT_DISPLAY);
            if (display == android.opengl.EGL14.EGL_NO_DISPLAY) {
                return false;
            }
            int[] version = new int[2];
            if (!android.opengl.EGL14.eglInitialize(display, version, 0, version, 1)) {
                return false;
            }
            int[] configAttribs = new int[]{
                    android.opengl.EGL14.EGL_SURFACE_TYPE, android.opengl.EGL14.EGL_PBUFFER_BIT,
                    android.opengl.EGL14.EGL_RENDERABLE_TYPE, 0x0040, // EGL_OPENGL_ES3_BIT_KHR
                    android.opengl.EGL14.EGL_RED_SIZE, 8,
                    android.opengl.EGL14.EGL_GREEN_SIZE, 8,
                    android.opengl.EGL14.EGL_BLUE_SIZE, 8,
                    android.opengl.EGL14.EGL_NONE
            };
            android.opengl.EGLConfig[] configs = new android.opengl.EGLConfig[1];
            int[] configCount = new int[1];
            if (!android.opengl.EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1,
                    configCount, 0) || configCount[0] == 0) {
                return false;
            }
            int[] contextAttribs = new int[]{
                    0x3098, // EGL_CONTEXT_CLIENT_VERSION
                    3,
                    android.opengl.EGL14.EGL_NONE
            };
            eglContext = android.opengl.EGL14.eglCreateContext(display, configs[0],
                    android.opengl.EGL14.EGL_NO_CONTEXT, contextAttribs, 0);
            if (eglContext == android.opengl.EGL14.EGL_NO_CONTEXT) {
                return false;
            }
            int[] surfaceAttribs = new int[]{
                    android.opengl.EGL14.EGL_WIDTH, 1,
                    android.opengl.EGL14.EGL_HEIGHT, 1,
                    android.opengl.EGL14.EGL_NONE
            };
            surface = android.opengl.EGL14.eglCreatePbufferSurface(display, configs[0], surfaceAttribs, 0);
            if (surface == android.opengl.EGL14.EGL_NO_SURFACE) {
                return false;
            }
            return android.opengl.EGL14.eglMakeCurrent(display, surface, surface, eglContext);
        } catch (Throwable t) {
            return false;
        } finally {
            try {
                if (display != android.opengl.EGL14.EGL_NO_DISPLAY) {
                    android.opengl.EGL14.eglMakeCurrent(display,
                            android.opengl.EGL14.EGL_NO_SURFACE, android.opengl.EGL14.EGL_NO_SURFACE,
                            android.opengl.EGL14.EGL_NO_CONTEXT);
                    if (eglContext != android.opengl.EGL14.EGL_NO_CONTEXT) {
                        android.opengl.EGL14.eglDestroyContext(display, eglContext);
                    }
                    if (surface != android.opengl.EGL14.EGL_NO_SURFACE) {
                        android.opengl.EGL14.eglDestroySurface(display, surface);
                    }
                    android.opengl.EGL14.eglTerminate(display);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static synchronized String lastError() {
        return lastError;
    }

    /**
     * Initializes EKA2L1 once per process.  All entry points below call this
     * first, so callers do not have to care about ordering.  It is safe to
     * call from a background thread (recommended: the native core boot can
     * take a few seconds on the first run).
     */
    public static synchronized boolean prepare(Context context) {
        if (initialized) {
            return true;
        }
        if (context == null) {
            lastError = "context == null";
            return false;
        }
        if (!isSupported()) {
            lastError = "当前设备的处理器架构没有内置塞班模拟器核心，无法运行 SIS 软件。";
            return false;
        }
        if (!hasGles3(context)) {
            lastError = "塞班模拟器需要 OpenGL ES 3.0，当前设备或模拟器只提供 OpenGL ES 2.0。";
            return false;
        }
        DataRoots.applySymbian(context);
        try {
            Emulator.initializePath(context.getApplicationContext());
            Emulator.initializeFolders();
            installChineseFont(context);
            handleAbiChange(context);
            // startCore() also succeeds (without throwing) when no device is
            // installed yet; installDevice() still works in that state and the
            // app is restarted once the 5320 firmware has been added.
            Emulator.startCore();
            Emulator.setVibration(SymbianSettings.isVibration(context));
            applyPreferredDevice(context);
            initialized = true;
            lastError = "";
            return true;
        } catch (Throwable t) {
            lastError = String.valueOf(t);
            initialized = false;
            return false;
        }
    }

    /**
     * Installs the bundled CJK fallback font.  Several S60v3 ROM fonts have no
     * Chinese coverage; EKA2L1 links fonts from {@code <storage>/fonts} as
     * fallbacks, which removes the "口口" boxes in titles and system dialogs.
     */
    private static void installChineseFont(Context context) {
        try {
            File dir = new File(Emulator.getEmulatorDir(), "data/fonts");
            File target = new File(dir, "DroidSansFallback.ttf");
            if (target.isFile() && target.length() > 1024 * 1024) {
                return;
            }
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            InputStream in = context.getAssets().open("symbian/DroidSansFallback.ttf");
            FileOutputStream out = new FileOutputStream(target);
            byte[] buffer = new byte[131072];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            out.close();
            in.close();
        } catch (Throwable ignored) {
        }
    }

    /**
     * EKA2L1 stores the MTM registry with an architecture-dependent length
     * field (32-bit vs 64-bit size_t).  Switching between a 32-bit and a
     * 64-bit build would make the old file unreadable and abort the core, so
     * it is removed once when the ABI changes; the core rebuilds it.
     */
    private static void handleAbiChange(Context context) {
        try {
            boolean is64Bit = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && android.os.Process.is64Bit();
            String marker = is64Bit ? "64" : "32";
            android.content.SharedPreferences preferences =
                    context.getSharedPreferences("mrpbox_symbian", Context.MODE_PRIVATE);
            String lastMarker = preferences.getString("abi_marker", null);
            boolean last64 = lastMarker != null
                    && (lastMarker.equals("64") || lastMarker.contains("64"));
            if (lastMarker != null && last64 == is64Bit) {
                return;
            }
            File drivesDir = new File(Emulator.getEmulatorDir(), "data/drives");
            File[] drives = drivesDir.listFiles();
            if (drives != null) {
                for (File drive : drives) {
                    deleteQuietly(new File(drive,
                            "c/Private/1000484b/Mtm Registry v2"));
                    deleteQuietly(new File(drive,
                            "c/private/1000484b/Mtm Registry v2"));
                }
            }
            preferences.edit().putString("abi_marker", marker).apply();
        } catch (Throwable ignored) {
        }
    }

    private static void deleteQuietly(File file) {
        try {
            if (file.isFile()) {
                file.delete();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void applyPreferredDevice(Context context) {
        try {
            if (!Emulator.isCoreReady()) {
                return;
            }
            String[] codes = Emulator.getDeviceFirmwareCodes();
            if (codes == null || codes.length == 0) {
                return;
            }
            int index = SymbianSettings.getDeviceIndex(context);
            if (index >= codes.length) {
                return;
            }
            Emulator.setCurrentDevice(index, true);
        } catch (Throwable ignored) {
        }
    }

    public static boolean isCoreReady() {
        try {
            return Emulator.isCoreReady();
        } catch (Throwable t) {
            return false;
        }
    }

    public static synchronized int deviceCount(Context context) {
        if (!prepare(context)) {
            return -1;
        }
        try {
            String[] devices = Emulator.getDevices();
            return devices == null ? 0 : devices.length;
        } catch (Throwable t) {
            lastError = String.valueOf(t);
            return -1;
        }
    }

    /** True when a device is installed and the native core finished loading it. */
    /** True when the UID is currently registered as a launchable app. */
    public static synchronized boolean isKnownApp(Context context, long uid) {
        if (!prepare(context)) {
            return false;
        }
        for (AppEntry app : listApps(context)) {
            if (app.uid == uid) {
                return true;
            }
        }
        return false;
    }

    /** Names of the installed devices (firmware), for the settings screen. */
    public static synchronized String[] deviceNames(Context context) {
        if (!prepare(context)) {
            return new String[0];
        }
        try {
            String[] devices = Emulator.getDevices();
            return devices == null ? new String[0] : devices;
        } catch (Throwable t) {
            lastError = String.valueOf(t);
            return new String[0];
        }
    }

    /** Applies the device selected in the settings screen. */
    public static synchronized void applyDeviceSelection(Context context) {
        if (prepare(context)) {
            applyPreferredDevice(context);
        }
    }

    public static synchronized boolean hasDevice(Context context) {        if (deviceCount(context) <= 0) {
            return false;
        }
        return isCoreReady();
    }

    /** Number of installed devices; usable before the core is fully initialised. */
    public static synchronized int installedDevices(Context context) {
        return deviceCount(context);
    }

    // ------------------------------------------------------------------
    // Firmware (device) installation
    // ------------------------------------------------------------------

    /**
     * Looks for the 5320 firmware.  Files can either be pushed into the app
     * private folder (Android/data/com.mrpbox.emulator/files/firmware) or
     * left in the usual Download/sisrom folders on the shared storage.
     */
    public static Firmware findFirmware(Context context) {
        List<File> dirs = new ArrayList<File>();
        File external = context.getExternalFilesDir(null);
        if (external != null) {
            dirs.add(new File(external, FIRMWARE_DIR_NAME));
            dirs.add(external);
        }
        File shared = Environment.getExternalStorageDirectory();
        if (shared != null) {
            dirs.add(new File(shared, "sisrom/5320"));
            dirs.add(new File(shared, "Download/sisrom/5320"));
            dirs.add(new File(shared, "Download/sisrom"));
            dirs.add(new File(shared, "sisrom"));
            dirs.add(new File(shared, "EKA2L1/firmware"));
            dirs.add(new File(shared, "Download/firmware"));
            dirs.add(new File(shared, "Download"));
        }
        try {
            dirs.add(new File(context.getFilesDir(), FIRMWARE_DIR_NAME));
        } catch (Throwable ignored) {
        }
        for (File dir : dirs) {
            Firmware firmware = scanFirmware(dir);
            if (firmware != null) {
                android.util.Log.i("mrpbox-symbian", "firmware found in " + dir
                        + " rom=" + firmware.rom + " rpkg=" + firmware.rpkg);
                return firmware;
            }
        }
        android.util.Log.i("mrpbox-symbian", "firmware not found, searched: "
                + dirs.toString());
        return null;
    }

    private static Firmware scanFirmware(File dir) {
        if (dir == null || !dir.isDirectory()) {
            return null;
        }
        File[] files = dir.listFiles();
        if (files == null) {
            return null;
        }
        android.util.Log.i("mrpbox-symbian", "scan firmware dir " + dir
                + " entries=" + files.length);
        File rom = null;
        File rpkg = null;
        for (File file : files) {
            if (!file.isFile() || file.length() == 0) {
                continue;
            }
            String lower = file.getName().toLowerCase(Locale.ROOT);
            if (rom == null && (lower.endsWith(".rom") || lower.endsWith(".vpl"))) {
                rom = file;
            } else if (rpkg == null && (lower.endsWith(".rpkg") || lower.endsWith(".rpk"))) {
                rpkg = file;
            }
        }
        if (rom == null) {
            return null;
        }
        Firmware firmware = new Firmware();
        firmware.rom = rom;
        firmware.rpkg = rpkg;
        return firmware;
    }

    /** Copies a firmware file into the app private firmware folder. */
    public static File firmwareTarget(Context context, String name) {
        File external = context.getExternalFilesDir(null);
        File dir = new File(external != null ? external : context.getFilesDir(), FIRMWARE_DIR_NAME);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, name);
    }

    /**
     * Installs the ROM (and RPKG when present) as an EKA2L1 device.
     *
     * @return EKA2L1 install result code (0 = success).
     */
    public static synchronized int installFirmware(Context context, Firmware firmware) {
        if (firmware == null || !firmware.complete()) {
            lastError = "未找到塞班固件（ROM）";
            return -1000;
        }
        if (!prepare(context)) {
            return -1001;
        }
        try {
            boolean withRpkg = firmware.rpkg != null && firmware.rpkg.isFile();
            int result = Emulator.installDevice(
                    withRpkg ? firmware.rpkg.getAbsolutePath() : "",
                    firmware.rom.getAbsolutePath(), withRpkg, true);
            if (result == Emulator.INSTALL_DEVICE_ERROR_NONE
                    || result == Emulator.INSTALL_DEVICE_ERROR_ALREADY_EXIST) {
                // rescanDevices() resets the whole kernel and crashes when the
                // core never finished stage-two initialisation (no device was
                // present at startup).  After a fresh install the device is
                // picked up by the restart requested by the caller instead.
                if (Emulator.isCoreReady()) {
                    try {
                        Emulator.rescanDevices();
                    } catch (Throwable ignored) {
                    }
                }
                return 0;
            }
            lastError = "固件安装失败（错误码 " + result + "）";
            return result;
        } catch (Throwable t) {
            lastError = String.valueOf(t);
            return -1002;
        }
    }

    private static void applyCurrentDevice() {
        try {
            if (Emulator.getCurrentDevice() < 0) {
                Emulator.setCurrentDevice(0, false);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Makes sure a device exists and is loaded.
     *
     * @return {@link #DEVICE_READY} when apps can be installed/launched,
     *         {@link #DEVICE_FIRMWARE_INSTALLED} when the firmware was just
     *         installed and the process must be restarted, or one of the error
     *         codes.
     */
    public static synchronized int ensureDevice(Context context) {
        if (!prepare(context)) {
            return DEVICE_ERROR;
        }
        if (hasDevice(context)) {
            return DEVICE_READY;
        }
        if (deviceCount(context) > 0) {
            // Device is on disk, but this process started before it existed.
            return DEVICE_FIRMWARE_INSTALLED;
        }
        Firmware firmware = findFirmware(context);
        if (firmware == null) {
            lastError = "未找到塞班固件";
            return DEVICE_NO_FIRMWARE;
        }
        int result = installFirmware(context, firmware);
        if (result != 0) {
            return DEVICE_ERROR;
        }
        return DEVICE_FIRMWARE_INSTALLED;
    }

    // ------------------------------------------------------------------
    // SIS / SISX installation
    // ------------------------------------------------------------------

    public static synchronized List<AppEntry> listApps(Context context) {        List<AppEntry> result = new ArrayList<AppEntry>();
        if (!prepare(context)) {
            return result;
        }
        try {
            String[] apps = Emulator.getApps();
            if (apps != null) {
                for (int i = 0; i + 1 < apps.length; i += 2) {
                    try {
                        result.add(new AppEntry(Long.parseLong(apps[i]), apps[i + 1]));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Throwable t) {
            lastError = String.valueOf(t);
        }
        return result;
    }

    /**
     * Imports every removable Symbian package that is missing from the
     * library cache.  Called after an installation + restart, because the
     * Symbian package/app registry is only re-read while the core boots.
     *
     * @return number of newly added apps, or -1 when unavailable.
     */
    public static synchronized int syncInstalledApps(Context context) {
        if (!prepare(context)) {
            return -1;
        }
        if (!hasDevice(context)) {
            return -1;
        }
        List<AppEntry> packages = listPackages(context);
        if (packages == null) {
            return -1;
        }
        java.util.HashMap<Long, String> titles = new java.util.HashMap<Long, String>();
        for (AppEntry app : listApps(context)) {
            if (app.name != null && app.name.trim().length() > 0) {
                titles.put(app.uid, app.name);
            }
        }
        boolean includeBuiltin = SymbianSettings.isShowBuiltinApps(context);
        java.util.HashSet<Long> allowed = new java.util.HashSet<Long>();
        for (AppEntry pkg : packages) {
            if (titles.containsKey(pkg.uid)) {
                allowed.add(pkg.uid);
            }
        }
        if (includeBuiltin) {
            // Everything the firmware reports as a launchable application,
            // including built-in utilities and preinstalled games.
            allowed.addAll(titles.keySet());
        }
        int added = 0;
        for (Long uid : allowed) {
            String icon = iconPath(context, uid);
            if (SymbianStore.contains(context, uid)) {
                if (icon != null) {
                    SymbianStore.updateIcon(context, uid, icon);
                }
                continue;
            }
            SymbianStore.put(context, uid, titles.get(uid), "", 0L, icon);
            added++;
        }
        // Drop entries that no longer correspond to a launchable app.
        SymbianStore.retain(context, allowed);
        return added;
    }

    /**
     * Drops library entries for packages removed while the emulator was
     * running (for example uninstallations performed from Symbian software
     * such as 安全管家).  Only does work once the core is already up, so it is
     * cheap to call when returning to the library.
     */
    public static synchronized void pruneUninstalledApps(Context context) {
        if (!initialized) {
            return;
        }
        List<AppEntry> packages = listPackages(context);
        if (packages == null) {
            return;
        }
        java.util.HashSet<Long> allowed = new java.util.HashSet<Long>();
        for (AppEntry pkg : packages) {
            allowed.add(pkg.uid);
        }
        if (SymbianSettings.isShowBuiltinApps(context)) {
            for (AppEntry app : listApps(context)) {
                allowed.add(app.uid);
            }
        }
        SymbianStore.retain(context, allowed);
    }

    /**
     * Removable packages installed inside EKA2L1.  Firmware built-in
     * applications are not reported here, which keeps the mrpBox library
     * limited to software/games the user actually installed.
     *
     * @return null when the native call fails.
     */
    public static synchronized List<AppEntry> listPackages(Context context) {
        if (!prepare(context)) {
            return null;
        }
        try {
            String[] packages = Emulator.getPackages();
            List<AppEntry> result = new ArrayList<AppEntry>();
            if (packages != null) {
                for (int i = 0; i + 2 < packages.length; i += 3) {
                    try {
                        result.add(new AppEntry(Long.parseLong(packages[i]), packages[i + 2]));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            return result;
        } catch (Throwable t) {
            lastError = String.valueOf(t);
            return null;
        }
    }

    /**
     * Installs one .sis/.sisx package.
     */
    public static synchronized InstallResult installPackage(Context context, File sis) {
        InstallResult out = new InstallResult();
        if (sis == null || !sis.isFile()) {
            out.error = "安装包不存在";
            return out;
        }
        if (!prepare(context)) {
            out.error = lastError;
            return out;
        }
        int deviceStatus = ensureDevice(context);
        if (deviceStatus == DEVICE_FIRMWARE_INSTALLED) {
            out.needRestart = true;
            out.error = "固件已安装，需要重启应用后继续";
            return out;
        }
        if (deviceStatus != DEVICE_READY) {
            out.error = lastError.length() == 0 ? "未安装塞班固件" : lastError;
            return out;
        }
        List<AppEntry> before = listPackages(context);
        try {
            int result = Emulator.installApp(sis.getAbsolutePath());
            if (result != 0) {
                out.error = "安装失败（错误码 " + result + "）";
                lastError = out.error;
                return out;
            }
        } catch (Throwable t) {
            out.error = String.valueOf(t);
            lastError = out.error;
            return out;
        }
        List<AppEntry> after = listPackages(context);
        if (before != null && after != null) {
            for (AppEntry entry : after) {
                boolean existed = false;
                for (AppEntry old : before) {
                    if (old.uid == entry.uid) {
                        existed = true;
                        break;
                    }
                }
                if (!existed) {
                    out.added.add(entry);
                }
            }
        }
        out.ok = true;
        return out;
    }

    public static synchronized boolean uninstall(Context context, long uid) {
        if (!prepare(context)) {
            return false;
        }
        int extIndex = 0;
        try {
            String[] packages = Emulator.getPackages();
            if (packages != null) {
                for (int i = 0; i + 2 < packages.length; i += 3) {
                    if (Long.parseLong(packages[i]) == uid) {
                        extIndex = Integer.parseInt(packages[i + 1]);
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            Emulator.uninstallPackage((int) uid, extIndex);
            return true;
        } catch (Throwable t) {
            lastError = String.valueOf(t);
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Launch & icons
    // ------------------------------------------------------------------

    /**
     * Adds/updates one app in the library cache, refreshing its caption and
     * icon from EKA2L1 when the core is available.
     */
    public static synchronized void storeApp(Context context, long uid, String fallbackName,
                                              String source, long size) {
        String title = fallbackName;
        if (prepare(context) && hasDevice(context)) {
            for (AppEntry entry : listApps(context)) {
                if (entry.uid == uid && entry.name != null
                        && entry.name.trim().length() > 0) {
                    title = entry.name;
                    break;
                }
            }
        }
        String icon = iconPath(context, uid);
        SymbianStore.put(context, uid, title, source, size, icon);
    }

    public static Intent launchIntent(Context context, long uid, String name) {
        Intent intent = new Intent();
        intent.setClassName(context.getPackageName(), SymbianGameActivity.class.getName());
        intent.putExtra(EXTRA_APP_UID, uid);
        intent.putExtra(EXTRA_APP_NAME, name == null ? "" : name);
        return intent;
    }

    /** Extracts the app icon to a PNG so the library can load it like any other icon. */
    public static String iconPath(Context context, long uid) {
        if (context == null) {
            return null;
        }
        if (!prepare(context)) {
            return null;
        }
        File dir = new File(context.getCacheDir(), "symbian-icons");
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File target = new File(dir, String.format(Locale.US, "%08x.png", uid));
        if (target.isFile() && target.length() > 0) {
            return target.getAbsolutePath();
        }
        Bitmap bitmap = null;
        try {
            bitmap = Emulator.getAppIcon(uid);
        } catch (Throwable ignored) {
        }
        if (bitmap == null) {
            return null;
        }
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(target);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (Throwable ignored) {
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
            bitmap.recycle();
        }
        return target.isFile() && target.length() > 0 ? target.getAbsolutePath() : null;
    }

    public static synchronized void close(Context context) {
        try {
            Emulator.exitInstance();
        } catch (Throwable ignored) {
        }
    }
}
