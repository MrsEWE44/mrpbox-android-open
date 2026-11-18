package com.mrpbox.emulator;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.config.ProfileModel;
import ru.playsoftware.j2meloader.config.ProfilesManager;

/**
 * Global defaults for J2ME/JAR games, edited from the unified Settings screen.
 * A template profile is kept in files/j2me/defaults and copied to every new
 * game; changes can also be pushed to all already imported games.
 */
public final class J2meDefaults {
    private static final String TEMPLATE_DIR = "defaults";
    private static final String CONFIG_FILE = "config.json";

    private J2meDefaults() {
    }

    public interface Updater {
        void apply(ProfileModel model);
    }

    public static File templateDir() {
        return new File(Config.getEmulatorDir(), TEMPLATE_DIR);
    }

    public static ProfileModel loadTemplate() {
        File dir = templateDir();
        ProfileModel model = ProfilesManager.loadConfig(dir);
        if (model == null) {
            model = new ProfileModel(dir);
            model.showKeyboard = false;
            model.showFps = false;
            dir.mkdirs();
            ProfilesManager.saveConfig(model);
        }
        return model;
    }

    /** Updates only the template; existing games keep their own config. */
    public static void updateTemplate(Updater updater) {
        ProfileModel template = loadTemplate();
        updater.apply(template);
        template.showKeyboard = false;
        ProfilesManager.saveConfig(template);
    }

    /** Updates the template and every imported JAR game configuration. */
    public static void updateAll(Updater updater) {
        ProfileModel template = loadTemplate();
        updater.apply(template);
        template.showKeyboard = false;
        ProfilesManager.saveConfig(template);

        File appsDir = new File(Config.getAppDir());
        File[] apps = appsDir.listFiles();
        if (apps == null) {
            return;
        }
        for (File app : apps) {
            if (!app.isDirectory() || app.getName().startsWith(".")) {
                continue;
            }
            if (!new File(app, Config.MIDLET_DEX_FILE).isFile()) {
                continue;
            }
            File configDir = new File(Config.getConfigsDir(), app.getName());
            ensureFromTemplate(configDir);
            ProfileModel model = ProfilesManager.loadConfig(configDir);
            if (model == null) {
                model = new ProfileModel(configDir);
            }
            updater.apply(model);
            model.showKeyboard = false;
            ProfilesManager.saveConfig(model);
        }
    }

    /** Makes sure a game has a config.json before its activity is started. */
    public static void ensureConfig(File appDir) {
        if (appDir == null) {
            return;
        }
        File configDir = new File(Config.getConfigsDir(), appDir.getName());
        boolean created = ensureFromTemplate(configDir);
        ProfileModel model = ProfilesManager.loadConfig(configDir);
        if (model == null) {
            return;
        }
        if (created || isDefaultConfig(model)) {
            applyManifestDefaults(appDir, model);
            applyFontSizesForResolution(model);
            ProfilesManager.saveConfig(model);
        }
    }

    private static boolean isDefaultConfig(ProfileModel model) {
        return model.screenWidth == 240 && model.screenHeight == 320
                && model.orientation == 0;
    }

    /**
     * Applies manifest orientation even when the game was already installed
     * before (for example re-importing another variant of a game).
     */
    public static void applyForImport(File appDir) {
        if (appDir == null) {
            return;
        }
        File configDir = new File(Config.getConfigsDir(), appDir.getName());
        ensureFromTemplate(configDir);
        ProfileModel model = ProfilesManager.loadConfig(configDir);
        if (model == null) {
            return;
        }
        if (isDefaultConfig(model)) {
            applyManifestDefaults(appDir, model);
            applyFontSizesForResolution(model);
            ProfilesManager.saveConfig(model);
        }
    }

    /**
     * Picks font sizes that match the game's virtual resolution.  The stock
     * profile defaults (18/22/26) are sized for 240x320; on a 128x160 game
     * they are so large that menus and dialogs get clipped.
     */
    private static void applyFontSizesForResolution(ProfileModel model) {
        if (model.fontSizeSmall != 18 || model.fontSizeMedium != 22
                || model.fontSizeLarge != 26) {
            // The user configured custom font sizes; keep them.
            return;
        }
        applyAutoFontSizes(model);
    }

    /** Picks font sizes from the virtual resolution, ignoring current values. */
    public static void applyAutoFontSizes(ProfileModel model) {
        int max = Math.max(model.screenWidth, model.screenHeight);
        int[][] table = {
                {128, 9, 13, 15},
                {176, 13, 15, 20},
                {220, 15, 18, 22},
                {320, 18, 22, 26}
        };
        int[] sizes = table[table.length - 1];
        for (int[] row : table) {
            if (max <= row[0]) {
                sizes = row;
                break;
            }
        }
        model.fontSizeSmall = sizes[1];
        model.fontSizeMedium = sizes[2];
        model.fontSizeLarge = sizes[3];
    }

    private static void applyManifestDefaults(File appDir, ProfileModel model) {
        String orientation = readManifestValue(
                new File(appDir, "converted.dex.conf"), "Nokia-MIDlet-App-Orientation");
        if (orientation == null) {
            return;
        }
        if (orientation.toLowerCase(java.util.Locale.ROOT).contains("landscape")) {
            model.orientation = 3;
            if (model.screenWidth < model.screenHeight) {
                int tmp = model.screenWidth;
                model.screenWidth = model.screenHeight;
                model.screenHeight = tmp;
            }
        } else {
            model.orientation = 2;
        }
    }

    private static String readManifestValue(File file, String key) {
        if (file == null || !file.isFile()) {
            return null;
        }
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(new FileInputStream(file), "UTF-8"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                int colon = line.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                if (line.substring(0, colon).trim().equalsIgnoreCase(key)) {
                    return line.substring(colon + 1).trim();
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** @return true when a new config was created from the template. */
    private static boolean ensureFromTemplate(File configDir) {
        File target = new File(configDir, CONFIG_FILE);
        if (target.isFile()) {
            return false;
        }
        loadTemplate();
        if (!configDir.exists() && !configDir.mkdirs()) {
            return false;
        }
        File source = new File(templateDir(), CONFIG_FILE);
        try (InputStream in = new FileInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
