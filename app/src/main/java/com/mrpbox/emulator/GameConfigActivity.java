package com.mrpbox.emulator;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * Editor for one MRP's parameter file.  The same values are also editable from
 * the in-game menu; this screen is useful before the first launch, when the
 * correct resolution or orientation is not known yet.
 */
public class GameConfigActivity extends Activity {
    public static final String EXTRA_MRP_PATH = "com.mrpbox.emulator.EXTRA_CONFIG_MRP_PATH";

    private SettingsUi ui;
    private LinearLayout content;
    private TextView resolutionValue;
    private TextView orientationValue;
    private TextView displayValue;
    private TextView speedValue;
    private TextView memoryValue;
    private TextView keypadValue;
    private TextView opacityValue;
    private Switch smoothSwitch;
    private Switch fpsSwitch;
    private Switch keepOnSwitch;
    private Switch soundSwitch;

    private String mrpPath;
    private GameConfig config;
    private MrpInfo info;
    private boolean builtDarkTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        builtDarkTheme = AppTheme.isDark(this);
        mrpPath = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_MRP_PATH);
        if (mrpPath == null || mrpPath.length() == 0 || !new File(mrpPath).isFile()) {
            Toast.makeText(this, AppText.Config.MRP_MISSING, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        config = GameConfigStore.loadOrCreate(this, mrpPath);
        info = MrpInfoReader.read(new File(mrpPath));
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
        SettingsUi.Page page = ui.buildPage(AppText.GAME_PARAMS,
                info == null ? AppText.Config.ONLY_CURRENT_MRP : info.displayName(), 32);
        content = page.content;

        buildFileSection();
        buildDisplaySection();
        buildPerformanceSection();
        buildKeypadSection();
        buildSoundSection();
        buildResetSection();
        return page.root;
    }

    // ------------------------------------------------------------------
    // Sections
    // ------------------------------------------------------------------

    private void buildFileSection() {
        ui.addSection(content, AppText.Config.CURRENT_GAME);
        LinearLayout card = ui.addCard(content);
        ui.addInfoRow(card, AppText.Files.FILE_NAME, info == null ? new File(mrpPath).getName()
                : info.fileName);
        ui.addInfoRow(card, AppText.Config.MRP_PATH, mrpPath);
        ui.addInfoRow(card, AppText.Files.PARAM_FILE, config.configPath);
        ui.addNote(content, AppText.Config.CONFIG_NOTE);
    }

    private void buildDisplaySection() {
        ui.addSection(content, AppText.Options.DISPLAY);
        LinearLayout card = ui.addCard(content);
        resolutionValue = ui.addRow(card, AppText.Config.RESOLUTION,
                AppText.Config.RESOLUTION_HINT,
                "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseResolution();
                    }
                });
        orientationValue = ui.addRow(card, AppText.Config.SCREEN_ORIENTATION,
                AppText.Config.ORIENTATION_HINT,
                "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseOrientation();
                    }
                });
        displayValue = ui.addRow(card, AppText.Config.DISPLAY_MODE,
                AppText.Config.DISPLAY_MODE_HINT,
                "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseDisplayMode();
                    }
                });
        smoothSwitch = ui.addSwitchRow(card, AppText.Config.SMOOTH,
                AppText.Config.SMOOTH_HINT,
                config.smoothScaling,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        config.smoothScaling = isChecked;
                        save();
                    }
                });
        fpsSwitch = ui.addSwitchRow(card, AppText.Options.SHOW_FPS,
                AppText.Config.FPS_HINT,
                config.showFps,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        config.showFps = isChecked;
                        save();
                    }
                });
        keepOnSwitch = ui.addSwitchRow(card, AppText.Config.KEEP_ON,
                AppText.Config.KEEP_ON_HINT,
                config.keepScreenOn,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        config.keepScreenOn = isChecked;
                        save();
                    }
                });
    }

    private void buildPerformanceSection() {
        ui.addSection(content, AppText.Config.PERFORMANCE);
        LinearLayout card = ui.addCard(content);
        speedValue = ui.addRow(card, AppText.Speed.TITLE,
                AppText.Config.SPEED_HINT,
                "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseSpeed();
                    }
                });
        memoryValue = ui.addRow(card, AppText.Config.MEMORY,
                AppText.Config.MEMORY_HINT,
                "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseMemory();
                    }
                });
        ui.addNote(content, AppText.Config.APPLY_NOTE);
    }

    private void buildKeypadSection() {
        ui.addSection(content, AppText.Config.KEYPAD);
        LinearLayout card = ui.addCard(content);
        keypadValue = ui.addRow(card, AppText.Config.KEYPAD_MODE,
                AppText.Config.KEYPAD_MODE_HINT,
                "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseKeypadMode();
                    }
                });
        opacityValue = ui.addRow(card, AppText.KEYPAD_OPACITY,
                AppText.Keypad.OPACITY_HINT,
                "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseOpacity();
                    }
                });
        ui.addRow(card, AppText.Keypad.RESET_CONFIRM2,
                AppText.Config.RESET_KEYPAD_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmResetKeypad();
                    }
                });
        ui.addNote(content, AppText.Config.KEYPAD_NOTE);
    }

    private void buildSoundSection() {
        ui.addSection(content, AppText.GameMenu.SOUND);
        LinearLayout card = ui.addCard(content);
        soundSwitch = ui.addSwitchRow(card, AppText.GameMenu.SOUND,
                AppText.Config.SOUND_OFF_HINT,
                config.soundEnabled,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        config.soundEnabled = isChecked;
                        save();
                    }
                });
    }

    private void buildResetSection() {
        ui.addSection(content, AppText.Files.PARAM_FILE);
        LinearLayout card = ui.addCard(content);
        ui.addRow(card, AppText.Options.RESTORE_DEFAULT_PARAMS,
                AppText.Config.RESTORE_DEFAULTS_HINT, "",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmResetAll();
                    }
                });
        ui.addNote(content, AppText.Config.CONFIG_NOTE2);
    }

    // ------------------------------------------------------------------
    // Dialogs
    // ------------------------------------------------------------------

    private void chooseResolution() {
        ResolutionDialog.show(this, config.screenWidth, config.screenHeight,
                new ResolutionDialog.Listener() {
                    @Override
                    public void onResolutionSelected(int width, int height) {
                        config.screenWidth = width;
                        config.screenHeight = height;
                        save();
                        refreshValues();
                        Toast.makeText(GameConfigActivity.this,
                                AppText.Config.RESOLUTION_SAVED,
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
        for (int i = 0; i < values.length; i++) {
            if (values[i] == config.orientation) {
                checked = i;
            }
        }
        AppDialog.showChoice(this, AppText.Config.SCREEN_ORIENTATION, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                config.orientation = values[which];
                save();
                refreshValues();
                Toast.makeText(GameConfigActivity.this,
                        AppText.Config.ORIENTATION_SAVED,
                        Toast.LENGTH_SHORT).show();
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
        AppDialog.showChoice(this, AppText.Config.DISPLAY_MODE, names, config.displayMode,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        config.displayMode = which;
                        save();
                        refreshValues();
                    }
                });
    }

    private void chooseSpeed() {
        SpeedDialog.show(this, config.speedPercent, new SpeedDialog.Listener() {
            @Override
            public void onSpeedSelected(int percent) {
                config.speedPercent = percent;
                save();
                refreshValues();
                Toast.makeText(GameConfigActivity.this,
                        AppText.Glue.SPEED_PREFIX + AppSettings.speedLabel(percent),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void chooseMemory() {
        final int[] values = {4, 6, 8, 12, 16, 24, 32, 48, 64, 96, 128};
        String[] names = new String[values.length];
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            names[i] = values[i] + " MB";
            if (values[i] == config.memoryMb) {
                checked = i;
            }
        }
        AppDialog.showChoice(this, AppText.Config.MEMORY, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                config.memoryMb = values[which];
                save();
                refreshValues();
                Toast.makeText(GameConfigActivity.this,
                        AppText.Glue.MEMORY_SET_PREFIX + values[which] + AppText.Config.MB_NEXT_RUN,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void chooseKeypadMode() {
        String[] names = {AppText.HIDDEN, AppText.FULL_KEYBOARD,
                AppText.FULL_KEYBOARD_SWAPPED, AppText.SIMPLE_KEYBOARD,
                AppText.T9_KEYBOARD, AppText.CUSTOM_LAYOUT};
        final int[] values = {KeypadView.MODE_HIDDEN, KeypadView.MODE_FULL,
                KeypadView.MODE_FULL_SWAPPED, KeypadView.MODE_SIMPLE,
                KeypadView.MODE_T9, KeypadView.MODE_CUSTOM};
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == config.keypadMode) {
                checked = i;
                break;
            }
        }
        AppDialog.showChoice(this, AppText.Config.KEYPAD_MODE, names, checked,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        config.keypadMode = values[which];
                        save();
                        refreshValues();
                    }
                });
    }

    private void chooseOpacity() {
        SliderDialog.show(this, AppText.KEYPAD_OPACITY, 20, 255, 5, config.keypadOpacity,
                "%", true, AppText.GameMenu.TRANSPARENCY_HINT,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        config.keypadOpacity = value;
                        save();
                        refreshValues();
                    }
                });
    }

    private void confirmResetKeypad() {
        new AlertDialog.Builder(this)
                .setTitle(AppText.Keypad.RESET_CONFIRM2)
                .setMessage(AppText.Config.RESET_KEYPAD_CONFIRM)
                .setPositiveButton(AppText.RESET, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        config.keypadLayoutFull = "";
                        config.keypadLayoutSimple = "";
                        save();
                        Toast.makeText(GameConfigActivity.this,
                                AppText.Config.KEYPAD_RESTORED,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void confirmResetAll() {
        new AlertDialog.Builder(this)
                .setTitle(AppText.Options.RESTORE_DEFAULT_PARAMS)
                .setMessage(AppText.Config.RESTORE_DEFAULTS_CONFIRM
                        + "\n按键位置、分辨率、方向、加速等都会恢复默认。")
                .setPositiveButton(AppText.RESTORE, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        GameConfig defaults = GameConfig.createDefault(
                                GameConfigActivity.this, mrpPath);
                        config.copySettingsFrom(defaults);
                        save();
                        refreshValues();
                        Toast.makeText(GameConfigActivity.this,
                                AppText.Config.RESTORED_DEFAULTS, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void refreshValues() {
        if (resolutionValue != null) {
            resolutionValue.setText(AppSettings.resolutionName(
                    config.screenWidth, config.screenHeight));
        }
        if (orientationValue != null) {
            orientationValue.setText(AppSettings.orientationName(config.orientation));
        }
        if (displayValue != null) {
            displayValue.setText(AppSettings.displayModeName(config.displayMode));
        }
        if (speedValue != null) {
            speedValue.setText(AppSettings.speedLabel(config.speedPercent));
        }
        if (memoryValue != null) {
            memoryValue.setText(config.memoryMb + " MB");
        }
        if (keypadValue != null) {
            keypadValue.setText(KeypadView.modeName(config.keypadMode));
        }
        if (opacityValue != null) {
            opacityValue.setText(AppSettings.opacityPercent(config.keypadOpacity));
        }
        if (smoothSwitch != null && smoothSwitch.isChecked() != config.smoothScaling) {
            smoothSwitch.setChecked(config.smoothScaling);
        }
        if (fpsSwitch != null && fpsSwitch.isChecked() != config.showFps) {
            fpsSwitch.setChecked(config.showFps);
        }
        if (keepOnSwitch != null && keepOnSwitch.isChecked() != config.keepScreenOn) {
            keepOnSwitch.setChecked(config.keepScreenOn);
        }
        if (soundSwitch != null && soundSwitch.isChecked() != config.soundEnabled) {
            soundSwitch.setChecked(config.soundEnabled);
        }
    }

    private void save() {
        config.save(this);
    }
}
