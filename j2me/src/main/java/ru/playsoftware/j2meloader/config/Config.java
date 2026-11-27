/*
 * Copyright 2018-2019 Nikita Shakarun
 * Copyright 2020-2023 Yury Kharchenko
 * Copyright 2022 Arman Jussupgaliyev
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ru.playsoftware.j2meloader.config;

import static ru.playsoftware.j2meloader.util.Constants.KEY_MIDLET_NAME;
import static ru.playsoftware.j2meloader.util.Constants.PREF_EMULATOR_DIR;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Environment;

import androidx.annotation.Keep;
import androidx.preference.PreferenceManager;

import java.io.File;

import javax.microedition.shell.MicroActivity;
import javax.microedition.util.ContextHolder;

import ru.playsoftware.j2meloader.BuildConfig;
import ru.playsoftware.j2meloader.R;

import static ru.playsoftware.j2meloader.util.Constants.*;

import ru.playsoftware.j2meloader.util.FileUtils;

public class Config {
	public static final String DEX_OPT_CACHE_DIR = "dex_opt";
	public static final String FS_DIR = "/fs/";
	public static final String MIDLET_CONFIG_FILE = "/config.json";
	public static final String MIDLET_CONFIGS_DIR = "/configs/";
	public static final String MIDLET_DATA_DIR = "/data/";
	public static final String MIDLET_DEX_FILE = "/converted.dex";
	public static final String MIDLET_ICON_FILE = "/icon.png";
	public static final String MIDLET_KEY_LAYOUT_FILE = "/VirtualKeyboardLayout";
	public static final String MIDLET_MANIFEST_FILE = MIDLET_DEX_FILE + ".conf";
	public static final String MIDLET_RES_DIR = "/res";
	public static final String MIDLET_RES_FILE = "/res.jar";
	public static final String SCREENSHOTS_DIR;
	public static final String SHADERS_DIR = "/shaders/";
	public static final String SOUNDBANKS_DIR = "/soundbanks/";
	public static final String APPS_DB_NAME = "/J2ME-apps.db";

	private static String emulatorDir;
	private static String dataDir;
	private static String configsDir;
	private static String profilesDir;
	private static String appDir;
	private static String gameActivityClass = MicroActivity.class.getName();
	private static boolean ownKeyboard;

	@Keep
	private static final SharedPreferences.OnSharedPreferenceChangeListener sPrefListener =
			(sharedPreferences, key) -> {
				if (PREF_EMULATOR_DIR.equals(key)) {
					initDirs(sharedPreferences.getString(key, emulatorDir));
				}
			};

	static {
		Context context = ContextHolder.getAppContext();
		String appName = "J2ME-Loader";
		if (!BuildConfig.FULL_EMULATOR) {
			appName = context.getString(R.string.app_name);
		}
		SCREENSHOTS_DIR = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
				+ "/" + appName;
		SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
		File appFiles = context.getExternalFilesDir(null);
		if (appFiles == null) {
			appFiles = context.getFilesDir();
		}
		String path = new File(appFiles, "j2me").getPath();
		initDirs(path);
		preferences.registerOnSharedPreferenceChangeListener(sPrefListener);
	}

	public static String getEmulatorDir() {
		return emulatorDir;
	}

	/** Lets the host app move the J2ME data directory with the MRP data root. */
	public static void setEmulatorDir(String path) {
		if (path != null && path.length() > 0) {
			initDirs(path);
		}
	}

	public static String getDataDir() {
		return dataDir;
	}

	public static String getConfigsDir() {
		return configsDir;
	}

	public static String getProfilesDir() {
		return profilesDir;
	}

	public static String getAppDir() {
		return appDir;
	}

	/** Lets the host app provide its own game activity with a shared overlay. */
	public static void setGameActivityClass(String className) {
		if (className != null && className.length() > 0) {
			gameActivityClass = className;
		}
	}

	/**
	 * When true, the host application provides its own on-screen keypad and the
	 * J2ME-Loader virtual keyboard must not be added on top of the game.
	 */
	public static void setOwnKeyboard(boolean value) {
		ownKeyboard = value;
	}

	public static boolean isOwnKeyboard() {
		return ownKeyboard;
	}

	public static String getShadersDir() {
		return emulatorDir + SHADERS_DIR;
	}

	public static String getSoundbanksDir() {
		return emulatorDir + SOUNDBANKS_DIR;
	}

	public static String getFsInternalDir() {
		return emulatorDir + FS_DIR + "c/";
	}

	public static String getFsExternalDir() {
		if (FileUtils.isExternalStorageLegacy()) {
			return Environment.getExternalStorageDirectory().getPath() + "/";
		} else {
			return emulatorDir + FS_DIR + "e/";
		}
	}

	public static void startApp(Context context, String name, String path, boolean showSettings) {
		startApp(context, name, path, showSettings, null);
	}

	public static void startApp(Context context, String name, String path, boolean showSettings, String arguments) {
		File appDir = new File(path);
		File file = new File(Config.getConfigsDir() + appDir.getName());
		if (showSettings || !file.exists()) {
			// The host application owns the per-game settings screen.  Use its
			// activity instead of the removed J2ME-Loader ConfigActivity.
			Intent intent = new Intent();
			intent.setClassName(context.getPackageName(),
					"com.mrpbox.emulator.J2meConfigActivity");
			intent.putExtra("com.mrpbox.emulator.EXTRA_J2ME_APP_PATH", path);
			intent.putExtra(KEY_MIDLET_NAME, name);
			context.startActivity(intent);
		} else {
			Intent intent = new Intent(Intent.ACTION_DEFAULT, Uri.parse(path));
			intent.setClassName(context.getPackageName(), gameActivityClass);
			intent.putExtra(KEY_MIDLET_NAME, name);
			intent.putExtra(KEY_START_ARGUMENTS, arguments);
			context.startActivity(intent);
		}
	}

	private static void initDirs(String path) {
		emulatorDir = path;
		dataDir = emulatorDir + MIDLET_DATA_DIR;
		configsDir = emulatorDir + MIDLET_CONFIGS_DIR;
		profilesDir = emulatorDir + "/templates/";
		File base = new File(path).getParentFile();
		appDir = new File(base != null ? base : new File(path), "jar").getPath() + "/";
		new File(emulatorDir).mkdirs();
		new File(dataDir).mkdirs();
		new File(configsDir).mkdirs();
		new File(profilesDir).mkdirs();
		new File(appDir).mkdirs();
	}
}
