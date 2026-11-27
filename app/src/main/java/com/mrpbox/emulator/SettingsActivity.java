package com.mrpbox.emulator;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.util.SparseIntArray;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

import ru.playsoftware.j2meloader.config.ProfileModel;
import ru.playsoftware.j2meloader.util.Constants;

/**
 * Full settings screen.  Everything is built in code so the APK stays small
 * and the same layout works from 320x480 phones up to large tablets.
 */
public class SettingsActivity extends Activity {
    private SettingsUi ui;
    private LinearLayout content;
    private TextView dataPathValue;
    private TextView themeValue;
    private TextView overlayHideValue;
    private TextView keyMapValue;
    private TextView resolutionValue;
    private TextView orientationValue;
    private TextView displayValue;
    private TextView speedValue;
    private TextView memoryValue;
    private TextView keypadValue;
    private TextView opacityValue;
    private TextView customScaleValue;
    private Switch smoothSwitch;
    private Switch fpsSwitch;
    private Switch keepOnSwitch;
    private Switch soundSwitch;
    private Switch confirmExitSwitch;
    private TextView j2meGraphicsValue;
    private TextView j2meFontValue;
    private TextView j2meFpsLimitValue;
    private Switch j2meAaSwitch;
    private Switch j2meTouchSwitch;
    private Switch j2meVibrateSwitch;
    private TextView symbianDeviceValue;
    private TextView symbianScaleValue;
    private TextView symbianRatioValue;
    private TextView symbianOrientationValue;
    private TextView symbianKeypadValue;
    private Switch symbianBuiltinSwitch;
    private Switch symbianVibrateSwitch;
    private Switch symbianTouchSwitch;
    private ProfileModel j2meTemplate;
    private boolean builtDarkTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        builtDarkTheme = AppTheme.isDark(this);
        ui = new SettingsUi(this);
        ui.applyLightSystemBars();
        setContentView(buildRoot());
        refreshValues();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (builtDarkTheme != AppTheme.isDark(this)) {
            recreate();
            return;
        }
        refreshValues();
    }

    private View buildRoot() {
        SettingsUi.Page page = ui.buildPage(AppText.SETTINGS, AppText.Options.SETTINGS_SUBTITLE, 32);
        content = page.content;

        buildFileSection();
        buildAppearanceSection();
        buildControlSection();
        buildSharedDisplaySection();
        buildMrpSection();
        buildJ2meSection();
        buildSymbianSection();
        buildKeypadSection();
        buildLibrarySection();
        buildBackupSection();
        buildAboutSection();
        return page.root;
    }

    // ------------------------------------------------------------------
    // Sections
    // ------------------------------------------------------------------

    private void buildFileSection() {
        ui.addSection(content, AppText.Options.SECTION_GAMES_FILES);
        LinearLayout card = ui.addCard(content);
        ui.addRow(card, AppText.IMPORT_MRP, AppText.Options.IMPORT_MRP_DESC, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goMain(MainActivity.ACTION_IMPORT_FILES);
                    }
                });
        ui.addRow(card, AppText.IMPORT_JAR, AppText.Options.IMPORT_JAR_DESC, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goMain(MainActivity.ACTION_IMPORT_JAR);
                    }
                });
        ui.addRow(card, AppText.Symbian.IMPORT_SIS, AppText.Symbian.IMPORT_SIS_DESC, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goMain(MainActivity.ACTION_IMPORT_SIS);
                    }
                });
        ui.addRow(card, AppText.Glue.IMPORT_FOLDER,
                AppText.Options.IMPORT_FOLDER_DESC, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goMain(MainActivity.ACTION_IMPORT_FOLDER);
                    }
                });
        ui.addRow(card, AppText.Glue.DIRECT_RUN_GAME, AppText.Options.DIRECT_RUN_DESC, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goMain(MainActivity.ACTION_DIRECT_RUN);
                    }
                });
        dataPathValue = ui.addRow(card, AppText.Settings.DATA_DIR_SETTINGS,
                AppText.Settings.DATA_DIR_HINT,
                DataPaths.shortLabel(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showDataPathDialog();
                    }
                });
        ui.addNote(content, AppText.Settings.DATA_DIR_NOTE);
    }

    private void showDataPathDialog() {
        final File internal = DataPaths.getInternalRoot(this);
        final File external = DataPaths.getExternalRoot(this);
        File current = DataPaths.getRoot(this);
        String[] items = new String[]{
                AppText.Settings.INTERNAL_STORAGE_PRIVATE + (samePath(current, internal) ? "  ✓" : ""),
                AppText.Settings.EXTERNAL_STORAGE_ANDROID + getPackageName() + "/files）"
                        + (samePath(current, external) ? "  ✓" : ""),
                AppText.Settings.CUSTOM_FOLDER_PATH
        };
        new AlertDialog.Builder(this)
                .setTitle(AppText.Settings.DATA_DIR)
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        switchRoot(internal);
                    } else if (which == 1) {
                        switchRoot(external);
                    } else {
                        pickCustomFolder();
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private static final int REQ_ALL_FILES = 8001;
    private static final int REQ_PICK_DIR = 8002;
    private boolean pendingPickDir;

    private void pickCustomFolder() {
        if (!StoragePermission.hasAccess(this)) {
            pendingPickDir = true;
            StoragePermission.request(this, REQ_ALL_FILES);
            return;
        }
        openFolderPicker();
    }

    private void openFolderPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_PICK_DIR);
        } catch (Exception e) {
            Toast.makeText(this, AppText.Settings.OPEN_FOLDER_PICKER_FAILED, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_ALL_FILES) {
            if (pendingPickDir) {
                pendingPickDir = false;
                if (StoragePermission.hasAccess(this)) {
                    openFolderPicker();
                } else {
                    Toast.makeText(this, AppText.Options.NO_PERMISSION, Toast.LENGTH_SHORT).show();
                }
            }
            return;
        }
        if (requestCode == REQ_PICK_DIR) {
            if (resultCode != RESULT_OK || data == null) {
                return;
            }
            File dir = TreeUriPath.resolve(this, data.getData());
            if (dir == null) {
                Toast.makeText(this, AppText.Settings.PICK_INTERNAL_FOLDER, Toast.LENGTH_LONG).show();
                return;
            }
            if (!dir.exists() && !dir.mkdirs()) {
                Toast.makeText(this, AppText.Options.DIR_UNAVAILABLE, Toast.LENGTH_SHORT).show();
                return;
            }
            if (!dir.canWrite()) {
                Toast.makeText(this, AppText.Settings.DIR_NOT_WRITABLE, Toast.LENGTH_SHORT).show();
                return;
            }
            switchRoot(dir);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_ALL_FILES && pendingPickDir) {
            pendingPickDir = false;
            if (StoragePermission.hasAccess(this)) {
                openFolderPicker();
            } else {
                Toast.makeText(this, AppText.Options.NO_PERMISSION, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void switchRoot(File newRoot) {
        if (newRoot == null) {
            return;
        }
        if (!newRoot.exists() && !newRoot.mkdirs()) {
            Toast.makeText(this, AppText.Options.DIR_UNAVAILABLE, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(AppText.Settings.SWITCH_DATA_DIR)
                .setMessage("将把 mythroad、J2ME 与塞班数据一起移动到：\n" + newRoot.getAbsolutePath())
                .setNegativeButton(AppText.CANCEL, null)
                .setPositiveButton(AppText.OK, (d, w) -> {
                    final ProgressDialog dialog = new ProgressDialog(this);
                    dialog.setMessage(AppText.Settings.MIGRATING);
                    dialog.setCancelable(false);
                    dialog.show();
                    new Thread(() -> {
                        File oldRoot = DataPaths.getRoot(SettingsActivity.this);
                        DataPaths.switchTo(SettingsActivity.this, newRoot);
                        DataRoots.relocate(SettingsActivity.this, oldRoot, newRoot);
                        DataRoots.apply(SettingsActivity.this);
                        runOnUiThread(() -> {
                            dialog.dismiss();
                            refreshValues();
                            Toast.makeText(SettingsActivity.this,
                                    AppText.Settings.DATA_DIR_SWITCHED, Toast.LENGTH_SHORT).show();
                            promptRestartAfterMove();
                        });
                    }, "mrpbox-data-switch").start();
                })
                .show();
    }

    /**
     * The MRP runtime reads its root on the fly, but J2ME and EKA2L1 cache
     * their working directory, so a restart is required after moving data.
     */
    private void promptRestartAfterMove() {
        new AppDialog.Builder(this)
                .title(AppText.Settings.SWITCH_DATA_DIR)
                .message("数据目录已切换，J2ME 与塞班数据也已移动。\n\n需要重启应用使新的目录生效。")
                .cancelable(false)
                .positive(AppText.Import.RESTART_APP, new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Intent intent = new Intent(SettingsActivity.this, MainActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                    | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        } catch (Throwable ignored) {
                        }
                        finishAffinity();
                        android.os.Process.killProcess(android.os.Process.myPid());
                    }
                })
                .show();
    }

    private static boolean samePath(File a, File b) {
        if (a == null || b == null) {
            return false;
        }
        try {
            return a.getCanonicalPath().equals(b.getCanonicalPath());
        } catch (Exception ignored) {
            return a.getAbsolutePath().equals(b.getAbsolutePath());
        }
    }

    private void buildAppearanceSection() {
        ui.addSection(content, AppText.Settings.APPEARANCE);
        LinearLayout card = ui.addCard(content);
        themeValue = ui.addRow(card, AppText.THEME,
                AppText.Settings.THEME_ROW_HINT,
                AppTheme.name(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseTheme();
                    }
                });
    }

    private void chooseTheme() {
        AppTheme.Mode mode = AppTheme.getMode(this);
        final int checked = mode == AppTheme.Mode.DARK ? 1
                : mode == AppTheme.Mode.LIGHT ? 0 : 2;
        AppDialog.showChoice(this, AppText.THEME,
                AppText.THEME_DIALOG_SUBTITLE,
                new String[]{AppText.THEME_LIGHT, AppText.THEME_DARK, AppText.THEME_SYSTEM},
                checked, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        AppTheme.Mode newMode = which == 0 ? AppTheme.Mode.LIGHT
                                : which == 1 ? AppTheme.Mode.DARK
                                : AppTheme.Mode.SYSTEM;
                        if (newMode == AppTheme.getMode(SettingsActivity.this)) {
                            return;
                        }
                        AppTheme.setMode(SettingsActivity.this, newMode);
                        recreate();
                    }
                });
    }

    private void buildControlSection() {
        ui.addSection(content, AppText.Settings.CONTROL_SECTION);
        LinearLayout card = ui.addCard(content);
        overlayHideValue = ui.addRow(card, AppText.Settings.OVERLAY_AUTO_HIDE,
                AppText.Settings.OVERLAY_AUTO_HIDE_HINT,
                AppSettings.overlayHideLabel(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseOverlayHide();
                    }
                });
        keyMapValue = ui.addRow(card, AppText.Settings.HARDWARE_KEYS,
                AppText.Settings.HARDWARE_KEYS_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this,
                                KeyMapActivity.class));
                    }
                });
    }

    private void chooseOverlayHide() {
        final int[] values = {0, 3, 5, 10, 15, 30};
        String[] names = new String[values.length];
        int current = AppSettings.getOverlayHideSeconds(this);
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            names[i] = values[i] <= 0 ? AppText.Settings.OVERLAY_OFF
                    : values[i] + AppText.Settings.OVERLAY_SECONDS;
            if (values[i] == current) {
                checked = i;
            }
        }
        AppDialog.showChoice(this, AppText.Settings.OVERLAY_AUTO_HIDE,
                AppText.Settings.OVERLAY_AUTO_HIDE_HINT, names, checked,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        AppSettings.setOverlayHideSeconds(
                                SettingsActivity.this, values[which]);
                        refreshValues();
                    }
                });
    }

    private void buildSharedDisplaySection() {
        ui.addSection(content, AppText.Settings.DISPLAY_GENERAL);
        LinearLayout card = ui.addCard(content);
        resolutionValue = ui.addRow(card, AppText.Settings.DEFAULT_RESOLUTION,
                AppText.Settings.DEFAULT_RESOLUTION_HINT,
                AppSettings.screenResolutionName(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseResolution();
                    }
                });
        orientationValue = ui.addRow(card, AppText.Config.SCREEN_ORIENTATION,
                AppText.Settings.DEFAULT_ORIENTATION_HINT,
                AppSettings.orientationName(AppSettings.getOrientation(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseOrientation();
                    }
                });
        displayValue = ui.addRow(card, AppText.Config.DISPLAY_MODE,
                AppText.Settings.DISPLAY_MODE_HINT,
                AppSettings.displayModeName(AppSettings.getDisplayMode(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseDisplayMode();
                    }
                });
        fpsSwitch = ui.addSwitchRow(card, AppText.Options.SHOW_FPS,
                AppText.Settings.FPS_HINT,
                AppSettings.isShowFps(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        AppSettings.setShowFps(SettingsActivity.this, isChecked);
                        updateJ2me(new J2meDefaults.Updater() {
                            @Override
                            public void apply(ProfileModel model) {
                                model.showFps = isChecked;
                            }
                        }, isChecked ? AppText.Settings.FPS_ON : AppText.Settings.FPS_OFF);
                    }
                });
        keepOnSwitch = ui.addSwitchRow(card, AppText.Config.KEEP_ON,
                AppText.Settings.KEEP_ON_HINT,
                AppSettings.isKeepScreenOn(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        AppSettings.setKeepScreenOn(SettingsActivity.this, isChecked);
                        defaultPrefs().edit()
                                .putBoolean(Constants.PREF_KEEP_SCREEN, isChecked).apply();
                    }
                });
        ui.addNote(content, AppText.Settings.DISPLAY_NOTE);
    }

    private void buildMrpSection() {
        ui.addSection(content, AppText.Settings.MRP_GAMES);
        LinearLayout card = ui.addCard(content);
        speedValue = ui.addRow(card, AppText.Speed.TITLE,
                AppText.Settings.SPEED_HINT,
                AppSettings.speedLabel(AppSettings.getSpeedPercent(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSpeed();
                    }
                });
        memoryValue = ui.addRow(card, AppText.Config.MEMORY,
                AppText.Settings.MEMORY_HINT,
                AppSettings.getMemoryMb(this) + " MB",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseMemory();
                    }
                });
        smoothSwitch = ui.addSwitchRow(card, AppText.Config.SMOOTH,
                AppText.Settings.SMOOTH_HINT,
                AppSettings.isSmoothScaling(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        AppSettings.setSmoothScaling(SettingsActivity.this, isChecked);
                    }
                });
        soundSwitch = ui.addSwitchRow(card, AppText.Settings.SOUND_MASTER,
                AppText.Settings.SOUND_OFF_HINT,
                AppSettings.isSoundEnabled(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        AppSettings.setSoundEnabled(SettingsActivity.this, isChecked);
                    }
                });
        confirmExitSwitch = ui.addSwitchRow(card, AppText.Settings.CONFIRM_EXIT_GAME,
                AppText.Settings.CONFIRM_EXIT_HINT,
                AppSettings.isConfirmExit(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        AppSettings.setConfirmExit(SettingsActivity.this, isChecked);
                    }
                });
        ui.addNote(content, AppText.Settings.MRP_NOTE_EXACT);
    }

    private void buildJ2meSection() {
        ui.addSection(content, AppText.Settings.J2ME_GAMES);
        LinearLayout card = ui.addCard(content);
        j2meGraphicsValue = ui.addRow(card, AppText.Settings.GRAPHICS_MODE,
                AppText.Settings.GRAPHICS_HINT,
                j2meGraphicsName(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseJ2meGraphics();
                    }
                });
        j2meFontValue = ui.addRow(card, AppText.Config.FONT_SIZE,
                AppText.Settings.JAVA_FONT_HINT,
                j2meFontName(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseJ2meFont();
                    }
                });
        j2meAaSwitch = ui.addSwitchRow(card, AppText.Config.ANTIALIAS,
                AppText.Settings.ANTIALIAS_HINT,
                j2meTemplate().fontAA,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        updateJ2me(new J2meDefaults.Updater() {
                            @Override
                            public void apply(ProfileModel model) {
                                model.fontAA = isChecked;
                            }
                        }, AppText.Settings.JAVA_FONT_APPLIED);
                    }
                });
        j2meTouchSwitch = ui.addSwitchRow(card, AppText.Config.TOUCH_INPUT,
                AppText.Settings.JAVA_TOUCH_HINT,
                j2meTemplate().touchInput,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        updateJ2me(new J2meDefaults.Updater() {
                            @Override
                            public void apply(ProfileModel model) {
                                model.touchInput = isChecked;
                            }
                        }, AppText.Settings.JAVA_TOUCH_APPLIED);
                    }
                });
        j2meFpsLimitValue = ui.addRow(card, AppText.Config.FPS_LIMIT,
                AppText.Settings.JAVA_FPS_HINT,
                j2meFpsLimitName(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseJ2meFpsLimit();
                    }
                });
        j2meVibrateSwitch = ui.addSwitchRow(card, AppText.Config.VIBRATION,
                AppText.Settings.VIBRATION_HINT,
                defaultPrefs().getBoolean(Constants.PREF_VIBRATION, true),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        defaultPrefs().edit()
                                .putBoolean(Constants.PREF_VIBRATION, isChecked).apply();
                    }
                });
        ui.addNote(content, AppText.Settings.JAVA_NOTE);
    }

    private android.content.SharedPreferences defaultPrefs() {
        return getSharedPreferences(getPackageName() + "_preferences", MODE_PRIVATE);
    }

    private ProfileModel j2meTemplate() {
        if (j2meTemplate == null) {
            j2meTemplate = J2meDefaults.loadTemplate();
        }
        return j2meTemplate;
    }

    private void updateJ2me(J2meDefaults.Updater updater, String message) {
        J2meDefaults.updateAll(updater);
        j2meTemplate = null;
        refreshValues();
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private String j2meGraphicsName() {
        return j2meTemplate().graphicsMode == 1 ? "OpenGL" : AppText.Settings.SOFTWARE;
    }

    private String j2meFontName() {
        int medium = j2meTemplate().fontSizeMedium;
        if (medium <= 20) {
            return AppText.Options.SMALL;
        }
        return medium >= 26 ? AppText.Options.LARGE : AppText.Settings.STANDARD;
    }

    private String j2meFpsLimitName() {
        int limit = j2meTemplate().fpsLimit;
        return limit == 30 ? "30 FPS" : limit == 60 ? "60 FPS" : AppText.Options.UNLIMITED;
    }

    private void chooseJ2meGraphics() {
        String[] names = {AppText.Settings.SOFTWARE, "OpenGL"};
        int checked = j2meTemplate().graphicsMode == 1 ? 1 : 0;
        AppDialog.showChoice(this, AppText.Settings.JAVA_GRAPHICS, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                updateJ2me(new J2meDefaults.Updater() {
                    @Override
                    public void apply(ProfileModel model) {
                        model.graphicsMode = which == 1 ? 1 : 0;
                        model.hwAcceleration = which == 1;
                    }
                }, AppText.Settings.JAVA_GRAPHICS_APPLIED);
            }
        });
    }

    private void chooseJ2meFont() {
        final int[][] sizes = {{16, 20, 24}, {18, 22, 26}, {22, 26, 30}};
        String[] names = {AppText.Options.SMALL, AppText.Settings.STANDARD, AppText.Options.LARGE};
        int medium = j2meTemplate().fontSizeMedium;
        int checked = medium <= 20 ? 0 : (medium >= 26 ? 2 : 1);
        AppDialog.showChoice(this, AppText.Settings.JAVA_FONT, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                updateJ2me(new J2meDefaults.Updater() {
                    @Override
                    public void apply(ProfileModel model) {
                        model.fontSizeSmall = sizes[which][0];
                        model.fontSizeMedium = sizes[which][1];
                        model.fontSizeLarge = sizes[which][2];
                    }
                }, AppText.Settings.JAVA_FONT_ALL_APPLIED);
            }
        });
    }

    private void chooseJ2meFpsLimit() {
        final int[] values = {0, 30, 60};
        String[] names = {AppText.Options.UNLIMITED, "30 FPS", "60 FPS"};
        int checked = 0;
        int current = j2meTemplate().fpsLimit;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                checked = i;
            }
        }
        AppDialog.showChoice(this, AppText.Settings.JAVA_FPS, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                final int value = values[which];
                updateJ2me(new J2meDefaults.Updater() {
                    @Override
                    public void apply(ProfileModel model) {
                        model.fpsLimit = value;
                    }
                }, AppText.Settings.JAVA_FPS_ALL_APPLIED);
            }
        });
    }

    // ------------------------------------------------------------------
    // Symbian (EKA2L1)
    // ------------------------------------------------------------------

    private void buildSymbianSection() {
        ui.addSection(content, AppText.Symbian.SECTION_SETTINGS);
        LinearLayout card = ui.addCard(content);
        symbianDeviceValue = ui.addRow(card, AppText.Symbian.DEVICE,
                AppText.Symbian.DEVICE_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSymbianDevice();
                    }
                });
        symbianScaleValue = ui.addRow(card, AppText.GameMenu.DISPLAY_SETTINGS,
                AppText.Symbian.SCALE_HINT,
                SymbianSettings.scaleTypeName(SymbianSettings.getScaleType(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSymbianScale();
                    }
                });
        symbianRatioValue = ui.addRow(card, AppText.Symbian.SCALE_RATIO,
                AppText.Symbian.RATIO_HINT,
                SymbianSettings.getScaleRatio(this) + "%",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSymbianRatio();
                    }
                });
        symbianOrientationValue = ui.addRow(card, AppText.Config.SCREEN_ORIENTATION,
                AppText.Symbian.ORIENTATION_HINT,
                AppSettings.orientationName(SymbianSettings.getOrientation(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSymbianOrientation();
                    }
                });
        symbianKeypadValue = ui.addRow(card, AppText.KEYPAD_SETTINGS,
                AppText.Symbian.KEYPAD_HINT, KeypadView.modeLabel(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSymbianKeypad();
                    }
                });
        symbianVibrateSwitch = ui.addSwitchRow(card, AppText.Symbian.VIBRATION,
                "", SymbianSettings.isVibration(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        SymbianSettings.setVibration(SettingsActivity.this, isChecked);
                    }
                });
        symbianTouchSwitch = ui.addSwitchRow(card, AppText.Symbian.TOUCH_INPUT,
                AppText.Symbian.TOUCH_INPUT_HINT, SymbianSettings.isTouchInput(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        SymbianSettings.setTouchInput(SettingsActivity.this, isChecked);
                    }
                });
        symbianBuiltinSwitch = ui.addSwitchRow(card, AppText.Symbian.SHOW_BUILTIN,
                AppText.Symbian.SHOW_BUILTIN_HINT, SymbianSettings.isShowBuiltinApps(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        applySymbianBuiltin(isChecked);
                    }
                });
        ui.addRow(card, AppText.Symbian.RESET, "", "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        SymbianSettings.reset(SettingsActivity.this);
                        refreshValues();
                        Toast.makeText(SettingsActivity.this, AppText.Symbian.RESET_DONE,
                                Toast.LENGTH_SHORT).show();
                    }
                });
        ui.addNote(content, AppText.Symbian.SETTINGS_NOTE);
    }

    private void chooseSymbianDevice() {
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Symbian.SHOW_BUILTIN_LOADING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String[] devices = SymbianManager.deviceNames(SettingsActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        if (devices.length == 0) {
                            Toast.makeText(SettingsActivity.this,
                                    AppText.Symbian.DEVICE_NONE, Toast.LENGTH_SHORT).show();
                            return;
                        }
                        final int current = SymbianSettings.getDeviceIndex(SettingsActivity.this);
                        String[] items = new String[devices.length];
                        for (int i = 0; i < devices.length; i++) {
                            items[i] = devices[i] + (i == current ? "  ✓" : "");
                        }
                        new AlertDialog.Builder(SettingsActivity.this)
                                .setTitle(AppText.Symbian.DEVICE)
                                .setItems(items, (d, which) -> {
                                    SymbianSettings.setDeviceIndex(SettingsActivity.this, which);
                                    if (symbianDeviceValue != null) {
                                        symbianDeviceValue.setText(devices[which]);
                                    }
                                    Toast.makeText(SettingsActivity.this,
                                            AppText.Symbian.DEVICE_HINT, Toast.LENGTH_SHORT).show();
                                })
                                .setNegativeButton(AppText.CANCEL, null)
                                .show();
                    }
                });
            }
        }, "mrpbox-symbian-devices").start();
    }

    private void chooseSymbianScale() {
        String[] items = new String[]{
                SymbianSettings.scaleTypeName(SymbianSettings.SCALE_FILL),
                SymbianSettings.scaleTypeName(SymbianSettings.SCALE_FIT),
                SymbianSettings.scaleTypeName(SymbianSettings.SCALE_NONE)
        };
        new AlertDialog.Builder(this)
                .setTitle(AppText.GameMenu.DISPLAY_SETTINGS)
                .setItems(items, (dialog, which) -> {
                    SymbianSettings.setScaleType(this, which);
                    if (symbianScaleValue != null) {
                        symbianScaleValue.setText(SymbianSettings.scaleTypeName(which));
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void chooseSymbianRatio() {
        SliderDialog.show(this, AppText.Symbian.SCALE_RATIO, 50, 200, 5,
                SymbianSettings.getScaleRatio(this), "%", false, null,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        SymbianSettings.setScaleRatio(SettingsActivity.this, value);
                        if (symbianRatioValue != null) {
                            symbianRatioValue.setText(value + "%");
                        }
                    }
                });
    }

    private void chooseSymbianOrientation() {
        String[] items = new String[]{
                AppText.Options.PORTRAIT,
                AppText.Options.LANDSCAPE,
                AppText.Options.AUTO_ROTATE
        };
        new AlertDialog.Builder(this)
                .setTitle(AppText.Config.SCREEN_ORIENTATION)
                .setItems(items, (dialog, which) -> {
                    SymbianSettings.setOrientation(this, which);
                    if (symbianOrientationValue != null) {
                        symbianOrientationValue.setText(AppSettings.orientationName(which));
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void chooseSymbianKeypad() {
        final int[] modes = new int[]{
                KeypadView.MODE_HIDDEN, KeypadView.MODE_FULL, KeypadView.MODE_SIMPLE,
                KeypadView.MODE_T9, KeypadView.MODE_CUSTOM, KeypadView.MODE_FULL_SWAPPED
        };
        String[] items = new String[modes.length];
        for (int i = 0; i < modes.length; i++) {
            items[i] = KeypadView.modeLabel(this, modes[i]);
        }
        new AlertDialog.Builder(this)
                .setTitle(AppText.Keypad.CHOOSE_LAYOUT_TITLE)
                .setItems(items, (dialog, which) -> {
                    KeypadView.setSavedMode(this, modes[which]);
                    if (symbianKeypadValue != null) {
                        symbianKeypadValue.setText(KeypadView.modeLabel(this, modes[which]));
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void applySymbianBuiltin(final boolean value) {
        SymbianSettings.setShowBuiltinApps(this, value);
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Symbian.SHOW_BUILTIN_LOADING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                SymbianManager.syncInstalledApps(SettingsActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        Toast.makeText(SettingsActivity.this,
                                AppText.Symbian.SHOW_BUILTIN_DONE, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }, "mrpbox-symbian-builtin").start();
    }

    private void buildKeypadSection() {
        ui.addSection(content, AppText.Settings.KEYPAD_GENERAL);
        LinearLayout card = ui.addCard(content);
        keypadValue = ui.addRow(card, AppText.Config.KEYPAD_MODE,
                AppText.Settings.KEYPAD_MODE_HINT,
                KeypadView.modeLabel(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseKeypadMode();
                    }
                });
        opacityValue = ui.addRow(card, AppText.KEYPAD_OPACITY,
                AppText.Keypad.OPACITY_HINT,
                AppSettings.opacityPercent(KeypadView.getSavedOpacity(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseOpacity();
                    }
                });
        customScaleValue = ui.addRow(card, AppText.Keypad.SCALE_CUSTOM,
                AppText.Settings.CUSTOM_ONLY,
                KeypadView.getSavedCustomScale(this) + "%",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseCustomScale();
                    }
                });
        ui.addRow(card, AppText.Config.RESET_LAYOUT, AppText.Settings.RESET_ALL_KEYS_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmResetKeypad();
                    }
                });
        ui.addNote(content, AppText.Settings.KEYPAD_NOTE);
    }

    private void buildLibrarySection() {
        ui.addSection(content, AppText.Settings.LIBRARY_GENERAL);
        LinearLayout card = ui.addCard(content);
        ui.addRow(card, AppText.Options.CLEAR_HISTORY, AppText.Settings.CLEAR_HISTORY_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmClearHistory();
                    }
                });
    }

    private void buildBackupSection() {
        ui.addSection(content, AppText.Settings.BACKUP_GENERAL);
        LinearLayout card = ui.addCard(content);
        ui.addRow(card, AppText.Settings.BACKUP_DATA, AppText.Settings.BACKUP_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goMain(MainActivity.ACTION_BACKUP);
                    }
                });
        ui.addRow(card, AppText.Settings.RESTORE_DATA, AppText.Settings.RESTORE_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        goMain(MainActivity.ACTION_RESTORE);
                    }
                });
        ui.addNote(content, AppText.Settings.RESTORE_NOTE);
    }

    private void buildAboutSection() {
        ui.addSection(content, AppText.Settings.ABOUT);
        LinearLayout card = ui.addCard(content);
        ui.addRow(card, AppText.Options.ABOUT_APP, AppText.Settings.ABOUT_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showAbout();
                    }
                });
    }

    // ------------------------------------------------------------------
    // Dialogs
    // ------------------------------------------------------------------

    private void chooseResolution() {
        ResolutionDialog.show(this, AppSettings.getScreenWidth(this),
                AppSettings.getScreenHeight(this), new ResolutionDialog.Listener() {
                    @Override
                    public void onResolutionSelected(final int width, final int height) {
                        AppSettings.setScreenResolution(SettingsActivity.this, width, height);
                        J2meDefaults.updateTemplate(new J2meDefaults.Updater() {
                            @Override
                            public void apply(ProfileModel model) {
                                model.screenWidth = width;
                                model.screenHeight = height;
                            }
                        });
                        j2meTemplate = null;
                        refreshValues();
                        Toast.makeText(SettingsActivity.this,
                                AppText.Settings.RESOLUTION_SAVED,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void chooseOrientation() {
        final int[] values = {
                AppSettings.ORIENTATION_PORTRAIT,
                AppSettings.ORIENTATION_LANDSCAPE,
                AppSettings.ORIENTATION_AUTO
        };
        String[] names = {AppText.Options.PORTRAIT, AppText.Options.LANDSCAPE, AppText.Options.AUTO_ROTATE};
        int checked = 0;
        int current = AppSettings.getOrientation(this);
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                checked = i;
            }
        }
        AppDialog.showChoice(this, AppText.Config.SCREEN_ORIENTATION, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                final int value = values[which];
                AppSettings.setOrientation(SettingsActivity.this, value);
                // MRP uses 0/1/2, Java profiles use 2/3/1.
                final int j2meValue = value == AppSettings.ORIENTATION_LANDSCAPE ? 3
                        : value == AppSettings.ORIENTATION_AUTO ? 1 : 2;
                J2meDefaults.updateTemplate(new J2meDefaults.Updater() {
                    @Override
                    public void apply(ProfileModel model) {
                        model.orientation = j2meValue;
                    }
                });
                j2meTemplate = null;
                refreshValues();
                Toast.makeText(SettingsActivity.this,
                        AppText.Settings.ORIENTATION_SAVED, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void chooseDisplayMode() {
        String[] names = {
                AppText.Options.FIT_TOP,
                AppText.Options.FIT_CENTER,
                AppText.Options.STRETCH,
                AppText.Options.CROP
        };
        AppDialog.showChoice(this, AppText.Config.DISPLAY_MODE, names,
                AppSettings.getDisplayMode(this), new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(final int which) {
                        AppSettings.setDisplayMode(SettingsActivity.this, which);
                        J2meDefaults.updateTemplate(new J2meDefaults.Updater() {
                            @Override
                            public void apply(ProfileModel model) {
                                if (which == AppSettings.DISPLAY_STRETCH
                                        || which == AppSettings.DISPLAY_CROP) {
                                    model.screenScaleType = 2;
                                    model.screenGravity = 2;
                                    model.screenKeepAspectRatio = false;
                                } else {
                                    model.screenScaleType = 1;
                                    model.screenGravity = which == AppSettings.DISPLAY_FIT_CENTER
                                            ? 2 : 1;
                                    model.screenKeepAspectRatio = true;
                                }
                                model.screenScaleToFit = true;
                                model.screenScaleRatio = 100;
                            }
                        });
                        j2meTemplate = null;
                        refreshValues();
                        Toast.makeText(SettingsActivity.this,
                                AppText.Settings.DISPLAY_MODE_SAVED, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void chooseSpeed() {
        SpeedDialog.show(this, AppSettings.getSpeedPercent(this),
                new SpeedDialog.Listener() {
                    @Override
                    public void onSpeedSelected(int percent) {
                        AppSettings.setSpeedPercent(SettingsActivity.this, percent);
                        refreshValues();
                        Toast.makeText(SettingsActivity.this,
                                AppText.Glue.SPEED_PREFIX + AppSettings.speedLabel(percent),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void chooseMemory() {
        final int[] values = {4, 6, 8, 12, 16, 24, 32, 48, 64, 96, 128};
        String[] names = new String[values.length];
        int checked = 0;
        int current = AppSettings.getMemoryMb(this);
        for (int i = 0; i < values.length; i++) {
            names[i] = values[i] + " MB";
            if (values[i] == current) {
                checked = i;
            }
        }
        AppDialog.showChoice(this, AppText.Config.MEMORY, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                AppSettings.setMemoryMb(SettingsActivity.this, values[which]);
                refreshValues();
                Toast.makeText(SettingsActivity.this,
                        AppText.Glue.MEMORY_SET_PREFIX + values[which] + AppText.Settings.MB_NEXT_RUN,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void chooseKeypadMode() {
        KeypadLayoutDialog.show(this, new KeypadLayoutDialog.Listener() {
            @Override
            public void onLayoutChanged(int mode) {
                KeypadView.setSavedMode(SettingsActivity.this, mode);
                GameConfigStore.applyKeypadModeToAll(SettingsActivity.this, mode);
                refreshValues();
            }
        });
    }

    private void chooseCustomScale() {
        SliderDialog.show(this, AppText.Keypad.SCALE_CUSTOM, 50, 180, 5,
                KeypadView.getSavedCustomScale(this), "%", false,
                AppText.Settings.CUSTOM_LAYOUT_ONLY2,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        KeypadView.setSavedCustomScale(SettingsActivity.this, value);
                        refreshValues();
                    }
                });
    }

    private void chooseOpacity() {
        SliderDialog.show(this, AppText.KEYPAD_OPACITY, 20, 255, 5,
                KeypadView.getSavedOpacity(this), "%", true,
                AppText.GameMenu.TRANSPARENCY_HINT,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        KeypadView.setSavedOpacity(SettingsActivity.this, value);
                        refreshValues();
                    }
                });
    }

    private void confirmResetKeypad() {
        new AlertDialog.Builder(this)
                .setTitle(AppText.Config.RESET_LAYOUT)
                .setMessage(AppText.Settings.RESET_ALL_KEYS_CONFIRM)
                .setPositiveButton(AppText.RESET, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        KeypadView.resetSavedLayout(SettingsActivity.this);
                        KeypadProfiles.reset(SettingsActivity.this,
                                KeypadProfiles.activeId(SettingsActivity.this));
                        GameConfigStore.resetKeypadLayoutsForAll(SettingsActivity.this);
                        refreshValues();
                        Toast.makeText(SettingsActivity.this, AppText.Settings.KEYPAD_RESET,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this)
                .setTitle(AppText.Options.CLEAR_HISTORY)
                .setMessage(AppText.Settings.CLEAR_HISTORY_CONFIRM)
                .setPositiveButton(AppText.CLEAR, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        HistoryStore.clear(SettingsActivity.this);
                        Toast.makeText(SettingsActivity.this, AppText.Settings.HISTORY_CLEARED,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void showAbout() {
        String version = "1.1.0";
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            version = info.versionName;
        } catch (Exception ignored) {
        }
        String message = AppText.Settings.ABOUT_LINE1 + version + "\n\n"
                + "一个可以在手机上运行经典冒泡（MRP）与 Java（J2ME）游戏的模拟器。\n\n"
                + AppText.Settings.ABOUT_LINE2
                + AppText.Settings.ABOUT_LINE3;
        new AlertDialog.Builder(this)
                .setTitle(AppText.Options.ABOUT_APP)
                .setMessage(message)
                .setPositiveButton(AppText.OK, null)
                .show();
    }

    private void refreshValues() {
        if (dataPathValue != null) {
            dataPathValue.setText(DataPaths.shortLabel(this));
        }
        if (themeValue != null) {
            themeValue.setText(AppTheme.name(this));
        }
        if (overlayHideValue != null) {
            overlayHideValue.setText(AppSettings.overlayHideLabel(this));
        }
        if (keyMapValue != null) {
            SparseIntArray map = KeyMapSettings.load(this);
            int mapped = 0;
            for (int action : KeyMapSettings.ACTIONS) {
                if (KeyMapSettings.keyForAction(map, action) != Integer.MIN_VALUE) {
                    mapped++;
                }
            }
            keyMapValue.setText(AppText.Settings.KEY_MAP_MAPPED_PREFIX
                    + mapped + AppText.Settings.KEY_MAP_MAPPED_SUFFIX);
        }
        if (resolutionValue != null) {
            resolutionValue.setText(AppSettings.screenResolutionName(this));
        }
        if (orientationValue != null) {
            orientationValue.setText(AppSettings.orientationName(
                    AppSettings.getOrientation(this)));
        }
        if (displayValue != null) {
            displayValue.setText(AppSettings.displayModeName(AppSettings.getDisplayMode(this)));
        }
        if (speedValue != null) {
            speedValue.setText(AppSettings.speedLabel(AppSettings.getSpeedPercent(this)));
        }
        if (memoryValue != null) {
            memoryValue.setText(AppSettings.getMemoryMb(this) + " MB");
        }
        if (keypadValue != null) {
            keypadValue.setText(KeypadView.modeLabel(this));
        }
        if (opacityValue != null) {
            opacityValue.setText(AppSettings.opacityPercent(KeypadView.getSavedOpacity(this)));
        }
        if (customScaleValue != null) {
            customScaleValue.setText(KeypadView.getSavedCustomScale(this) + "%");
        }
        if (symbianScaleValue != null) {
            symbianScaleValue.setText(SymbianSettings.scaleTypeName(
                    SymbianSettings.getScaleType(this)));
        }
        if (symbianRatioValue != null) {
            symbianRatioValue.setText(SymbianSettings.getScaleRatio(this) + "%");
        }
        if (symbianOrientationValue != null) {
            symbianOrientationValue.setText(AppSettings.orientationName(
                    SymbianSettings.getOrientation(this)));
        }
        if (symbianKeypadValue != null) {
            symbianKeypadValue.setText(KeypadView.modeLabel(this));
        }
        if (symbianDeviceValue != null && symbianDeviceValue.getText().length() == 0) {
            int index = SymbianSettings.getDeviceIndex(this);
            symbianDeviceValue.setText(index == 0 ? "5320" : AppText.Symbian.DEVICE + " "
                    + (index + 1));
        }
        if (symbianVibrateSwitch != null
                && symbianVibrateSwitch.isChecked() != SymbianSettings.isVibration(this)) {
            symbianVibrateSwitch.setChecked(SymbianSettings.isVibration(this));
        }
        if (symbianTouchSwitch != null
                && symbianTouchSwitch.isChecked() != SymbianSettings.isTouchInput(this)) {
            symbianTouchSwitch.setChecked(SymbianSettings.isTouchInput(this));
        }
        if (symbianBuiltinSwitch != null
                && symbianBuiltinSwitch.isChecked() != SymbianSettings.isShowBuiltinApps(this)) {
            symbianBuiltinSwitch.setChecked(SymbianSettings.isShowBuiltinApps(this));
        }
        if (smoothSwitch != null && smoothSwitch.isChecked() != AppSettings.isSmoothScaling(this)) {
            smoothSwitch.setChecked(AppSettings.isSmoothScaling(this));
        }
        if (fpsSwitch != null && fpsSwitch.isChecked() != AppSettings.isShowFps(this)) {
            fpsSwitch.setChecked(AppSettings.isShowFps(this));
        }
        if (keepOnSwitch != null && keepOnSwitch.isChecked() != AppSettings.isKeepScreenOn(this)) {
            keepOnSwitch.setChecked(AppSettings.isKeepScreenOn(this));
        }
        if (soundSwitch != null && soundSwitch.isChecked() != AppSettings.isSoundEnabled(this)) {
            soundSwitch.setChecked(AppSettings.isSoundEnabled(this));
        }
        if (confirmExitSwitch != null
                && confirmExitSwitch.isChecked() != AppSettings.isConfirmExit(this)) {
            confirmExitSwitch.setChecked(AppSettings.isConfirmExit(this));
        }
        j2meTemplate = null;
        if (j2meGraphicsValue != null) {
            j2meGraphicsValue.setText(j2meGraphicsName());
        }
        if (j2meFontValue != null) {
            j2meFontValue.setText(j2meFontName());
        }
        if (j2meFpsLimitValue != null) {
            j2meFpsLimitValue.setText(j2meFpsLimitName());
        }
        if (j2meAaSwitch != null && j2meAaSwitch.isChecked() != j2meTemplate().fontAA) {
            j2meAaSwitch.setChecked(j2meTemplate().fontAA);
        }
        if (j2meTouchSwitch != null
                && j2meTouchSwitch.isChecked() != j2meTemplate().touchInput) {
            j2meTouchSwitch.setChecked(j2meTemplate().touchInput);
        }
        if (j2meVibrateSwitch != null) {
            boolean enabled = defaultPrefs().getBoolean(Constants.PREF_VIBRATION, true);
            if (j2meVibrateSwitch.isChecked() != enabled) {
                j2meVibrateSwitch.setChecked(enabled);
            }
        }
    }

    private void goMain(String action) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setAction(action);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
