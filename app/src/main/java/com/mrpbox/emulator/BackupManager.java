package com.mrpbox.emulator;

import android.content.Context;
import android.net.Uri;

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * ZIP backup of the emulator's writable state:
 *   files/          (internal runtime, game saves, mythroad data)
 *   external/       (app-specific external MRP list and screenshots)
 *   shared_prefs/   (keypad layout, opacity and other settings)
 *
 * <p>Uses Apache Commons Compress instead of {@code java.util.zip.ZipInputStream}
 * because the JDK's {@code ZipInputStream(InputStream, Charset)} constructor is
 * only available on Android 7.0 (API 24).  MRPBox supports Android 5.1 (API 22),
 * so the backup format is read/written with Commons Compress, which also gives
 * us correct UTF-8 entry names and ZIP64 support.</p>
 */
final class BackupManager {
    private static final String MAGIC = "MRPBox-BACKUP-1";
    /** Backups created before the app was renamed from VMRP to MRPBox. */
    private static final String LEGACY_MAGIC = "VMRP-BACKUP-1";
    private static final String INFO_ENTRY = "backup.info";
    private static final Charset UTF8 = Charset.forName("UTF-8");

    private BackupManager() {
    }

    static final class Result {
        final int files;
        final long bytes;
        final int skipped;
        final String note;

        Result(int files, long bytes, int skipped) {
            this(files, bytes, skipped, null);
        }

        Result(int files, long bytes, int skipped, String note) {
            this.files = files;
            this.bytes = bytes;
            this.skipped = skipped;
            this.note = note;
        }
    }

    static Result createBackup(Context context, Uri destination) throws IOException {
        return createBackup(context, destination, null);
    }

    static Result createBackup(Context context, Uri destination, String skipName)
            throws IOException {
        OutputStream raw = context.getContentResolver().openOutputStream(destination, "w");
        if (raw == null) {
            throw new IOException(AppText.Import.BACKUP_FAILED);
        }
        ZipArchiveOutputStream zip =
                new ZipArchiveOutputStream(new BufferedOutputStream(raw, 65536));
        zip.setEncoding(UTF8.name());
        zip.setLevel(6);
        int files = 0;
        long bytes = 0;
        int skipped = 0;
        try {
            String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                    .format(new Date());
            byte[] info = (MAGIC + "\ncreated=" + stamp + "\n").getBytes(UTF8);
            ZipArchiveEntry infoEntry = new ZipArchiveEntry(INFO_ENTRY);
            infoEntry.setTime(System.currentTimeMillis());
            zip.putArchiveEntry(infoEntry);
            zip.write(info);
            zip.closeArchiveEntry();

            File internal = context.getFilesDir();
            if (internal != null) {
                Counters c = addTree(zip, internal, "files", true, null);
                files += c.files;
                bytes += c.bytes;
                skipped += c.skipped;
            }

            File external = context.getExternalFilesDir(null);
            if (external != null) {
                Counters c = addTree(zip, external, "external", true, null);
                files += c.files;
                bytes += c.bytes;
                skipped += c.skipped;
            }

            File prefs = new File(context.getApplicationInfo().dataDir, "shared_prefs");
            if (prefs.isDirectory()) {
                Counters c = addTree(zip, prefs, "shared_prefs", false, null);
                files += c.files;
                bytes += c.bytes;
                skipped += c.skipped;
            }

            // A custom data root lives outside the app sandbox; include it so
            // a fresh install can restore the runtime and game data.
            String configuredRoot = DataPaths.getConfiguredRootPath(context);
            if (configuredRoot.length() > 0) {
                File dataRoot = new File(configuredRoot);
                if (DataPaths.isCustomRoot(context, dataRoot) && dataRoot.isDirectory()) {
                    Counters c = addTree(zip, dataRoot, "custom_root", true, skipName);
                    files += c.files;
                    bytes += c.bytes;
                    skipped += c.skipped;
                }
            }

            zip.finish();
            return new Result(files, bytes, skipped);
        } finally {
            try {
                zip.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static final class Counters {
        int files;
        long bytes;
        int skipped;
    }

    private static Counters addTree(ZipArchiveOutputStream zip, File file, String entryPrefix,
                                    boolean includeDirectories, String skipName)
            throws IOException {
        Counters result = new Counters();
        addTreeInternal(zip, file, entryPrefix, includeDirectories, result, skipName);
        return result;
    }

    private static void addTreeInternal(ZipArchiveOutputStream zip, File file, String entryPrefix,
                                        boolean includeDirectories, Counters result,
                                        String skipName) throws IOException {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            if (includeDirectories) {
                ZipArchiveEntry dir = new ZipArchiveEntry(entryPrefix + "/");
                dir.setTime(file.lastModified());
                zip.putArchiveEntry(dir);
                zip.closeArchiveEntry();
            }
            SafeFiles.Listing listing = SafeFiles.list(file);
            result.skipped += listing.skipped;
            for (File child : listing.files) {
                addTreeInternal(zip, child, entryPrefix + "/" + child.getName(),
                        includeDirectories, result, skipName);
            }
            return;
        }
        if (!file.isFile()) {
            return;
        }
        if (skipName != null && skipName.length() > 0 && file.getName().equals(skipName)) {
            result.skipped++;
            return;
        }

        ZipArchiveEntry entry = new ZipArchiveEntry(entryPrefix);
        entry.setTime(file.lastModified());
        zip.putArchiveEntry(entry);
        InputStream in = null;
        try {
            in = new BufferedInputStream(new FileInputStream(file), 65536);
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) {
                zip.write(buffer, 0, n);
                result.bytes += n;
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
            zip.closeArchiveEntry();
        }
        result.files++;
    }

    static Result restoreBackup(Context context, Uri source) throws IOException {
        validate(context, source);

        File internal = context.getFilesDir();
        File external = context.getExternalFilesDir(null);
        File dataDir = new File(context.getApplicationInfo().dataDir);
        File prefs = new File(dataDir, "shared_prefs");
        File customTmp = new File(context.getCacheDir(), "restore_custom_root");
        deleteContents(customTmp);

        deleteContents(internal);
        if (external != null) {
            deleteContents(external);
        }
        deleteContents(prefs);

        int files = 0;
        long bytes = 0;
        InputStream raw = context.getContentResolver().openInputStream(source);
        if (raw == null) {
            throw new IOException(AppText.Import.NO_BACKUP_FILE);
        }
        ZipArchiveInputStream zip = openZip(raw);
        try {
            ZipArchiveEntry entry;
            byte[] buffer = new byte[65536];
            while ((entry = zip.getNextZipEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = migrateLegacyName(entry.getName().replace('\\', '/'));
                if (INFO_ENTRY.equals(name)) {
                    continue;
                }
                if (!zip.canReadEntryData(entry)) {
                    throw new IOException(AppText.Import.UNSUPPORTED_COMPRESSION2 + name);
                }

                File target = null;
                File root = null;
                String relative;
                if (name.startsWith("files/")) {
                    root = internal;
                    relative = name.substring("files/".length());
                    target = new File(internal, relative);
                } else if (name.startsWith("external/")) {
                    if (external != null) {
                        root = external;
                        relative = name.substring("external/".length());
                        target = new File(external, relative);
                    }
                } else if (name.startsWith("shared_prefs/")) {
                    root = prefs;
                    relative = name.substring("shared_prefs/".length());
                    target = new File(prefs, relative);
                } else if (name.startsWith("custom_root/")) {
                    relative = name.substring("custom_root/".length());
                    if (relative.length() > 0) {
                        root = customTmp;
                        target = new File(customTmp, relative);
                    }
                }

                if (target == null) {
                    continue;
                }
                ensureInside(root, target);
                File parent = target.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new IOException(AppText.Glue.CREATE_DIR_FAILED + parent);
                }
                OutputStream out = new BufferedOutputStream(new FileOutputStream(target), 65536);
                try {
                    int n;
                    while ((n = zip.read(buffer)) > 0) {
                        out.write(buffer, 0, n);
                        bytes += n;
                    }
                } finally {
                    out.close();
                }
                files++;
            }
        } finally {
            try {
                zip.close();
            } catch (IOException ignored) {
            }
        }
        String note = applyCustomRoot(context, customTmp, prefs, internal);
        return new Result(files, bytes, 0, note);
    }

    /**
     * Restores the archived custom data root. If the original path is missing
     * or not writable (common after reinstalling the app or using another
     * device), its contents go to the app's internal data root instead and a
     * restore-time override makes DataPaths use that internal root.
     */
    private static String applyCustomRoot(Context context, File customTmp,
                                          File prefs, File internal) throws IOException {
        boolean hasData = hasAnyFile(customTmp);
        String configured = readPrefString(new File(prefs, "mrpbox_settings.xml"), "data_root");
        DataPaths.clearOverride(context);

        if (!hasData) {
            if (configured.length() > 0) {
                File configuredRoot = new File(configured);
                if (DataPaths.isCustomRoot(context, configuredRoot)
                        && !configuredRoot.isDirectory()) {
                    DataPaths.writeOverride(context, "internal");
                    return AppText.Settings.UNAVAILABLE_INTERNAL;
                }
            }
            deleteRecursive(customTmp);
            return null;
        }

        File target = null;
        if (configured.length() > 0) {
            File configuredRoot = new File(configured);
            if (configuredRoot.isDirectory() && configuredRoot.canWrite()) {
                target = configuredRoot;
            }
        }
        boolean toInternal = target == null;
        if (target == null) {
            target = internal;
        }
        copyTree(customTmp, target);
        deleteRecursive(customTmp);

        if (toInternal) {
            DataPaths.writeOverride(context, "internal");
            return AppText.Settings.UNAVAILABLE_RESTORED;
        }
        DataPaths.writeOverride(context, target.getAbsolutePath());
        return AppText.Settings.RESTORED_DIR + target.getAbsolutePath();
    }

    private static boolean hasAnyFile(File dir) {
        if (dir == null || !dir.isDirectory()) {
            return false;
        }
        SafeFiles.Listing listing = SafeFiles.list(dir);
        for (File child : listing.files) {
            if (child.isFile() || hasAnyFile(child)) {
                return true;
            }
        }
        return false;
    }

    private static void copyTree(File src, File dst) throws IOException {
        if (src == null || !src.isDirectory()) {
            return;
        }
        if (!dst.exists() && !dst.mkdirs()) {
            throw new IOException(AppText.Glue.CREATE_DIR_FAILED + dst);
        }
        for (File child : SafeFiles.list(src).files) {
            File target = new File(dst, child.getName());
            if (child.isDirectory()) {
                copyTree(child, target);
            } else if (child.isFile()) {
                File parent = target.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new IOException(AppText.Glue.CREATE_DIR_FAILED + parent);
                }
                try (InputStream in = new BufferedInputStream(new FileInputStream(child), 65536);
                     OutputStream out = new BufferedOutputStream(new FileOutputStream(target), 65536)) {
                    byte[] buffer = new byte[65536];
                    int n;
                    while ((n = in.read(buffer)) > 0) {
                        out.write(buffer, 0, n);
                    }
                }
            }
        }
    }

    private static String readPrefString(File file, String key) {
        if (file == null || !file.isFile()) {
            return "";
        }
        try {
            byte[] data = new byte[(int) Math.min(file.length(), 262144)];
            try (InputStream in = new FileInputStream(file)) {
                int offset = 0;
                int n;
                while (offset < data.length
                        && (n = in.read(data, offset, data.length - offset)) > 0) {
                    offset += n;
                }
            }
            String xml = new String(data, UTF8);
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
                    "<string name=\"" + key + "\">(.*?)</string>",
                    java.util.regex.Pattern.DOTALL).matcher(xml);
            return matcher.find() ? matcher.group(1) : "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Old VMRP backups used {@code vmrp*.xml} preference files and
     * {@code *.vmrp.json} per-game configs.  Rename them while restoring so a
     * backup made before the MRPBox rename still restores into the new app.
     */
    private static String migrateLegacyName(String name) {
        if (name.startsWith("shared_prefs/vmrp")) {
            return "shared_prefs/mrpbox" + name.substring("shared_prefs/vmrp".length());
        }
        if (name.startsWith("files/game_configs/") && name.endsWith(".vmrp.json")) {
            return name.substring(0, name.length() - ".vmrp.json".length()) + ".mrpbox.json";
        }
        return name;
    }

    private static ZipArchiveInputStream openZip(InputStream raw) {
        return new ZipArchiveInputStream(
                new BufferedInputStream(raw, 65536), UTF8.name(), true, true);
    }

    private static void validate(Context context, Uri source) throws IOException {
        InputStream raw = context.getContentResolver().openInputStream(source);
        if (raw == null) {
            throw new IOException(AppText.Import.NO_BACKUP_FILE);
        }
        ZipArchiveInputStream zip = openZip(raw);
        try {
            ZipArchiveEntry entry;
            while ((entry = zip.getNextZipEntry()) != null) {
                if (INFO_ENTRY.equals(entry.getName())) {
                    if (!zip.canReadEntryData(entry)) {
                        throw new IOException(AppText.Import.UNSUPPORTED_COMPRESSION);
                    }
                    ByteArrayOutputStream info = new ByteArrayOutputStream();
                    byte[] buffer = new byte[512];
                    int n;
                    while ((n = zip.read(buffer)) > 0 && info.size() < 4096) {
                        info.write(buffer, 0, n);
                    }
                    String text = new String(info.toByteArray(), UTF8);
                    if (!text.startsWith(MAGIC) && !text.startsWith(LEGACY_MAGIC)) {
                        throw new IOException(AppText.Import.NOT_MRPBOX_BACKUP);
                    }
                    return;
                }
            }
            throw new IOException(AppText.Import.BACKUP_MISSING + INFO_ENTRY);
        } finally {
            try {
                zip.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void ensureInside(File root, File target) throws IOException {
        String rootPath = root.getCanonicalPath();
        String targetPath = target.getCanonicalPath();
        if (!targetPath.equals(rootPath)
                && !targetPath.startsWith(rootPath + File.separator)) {
            throw new IOException(AppText.Import.BACKUP_ILLEGAL_PATH);
        }
    }

    private static void deleteContents(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        for (File child : SafeFiles.list(dir).files) {
            deleteRecursive(child);
        }
    }

    private static void deleteRecursive(File file) {
        if (file.isDirectory()) {
            for (File child : SafeFiles.list(file).files) {
                deleteRecursive(child);
            }
        }
        file.delete();
    }
}
