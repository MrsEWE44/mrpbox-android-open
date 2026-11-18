package com.mrpbox.emulator;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.config.ProfileModel;
import ru.playsoftware.j2meloader.config.ProfilesManager;

/**
 * Standalone per-game parameter editor for JAR/J2ME games.
 *
 * <p>Long-pressing a J2ME game in the library opens this screen instead of
 * launching the MIDlet, so a game that fails to start can still be configured.
 * Values are written to the game's {@code config.json} and take effect on the
 * next launch.</p>
 */
public class J2meConfigActivity extends Activity {
    public static final String EXTRA_APP_PATH =
            "com.mrpbox.emulator.EXTRA_J2ME_APP_PATH";

    private SettingsUi ui;
    private LinearLayout content;

    private String appPath;
    private File appDir;
    private File profileDir;
    private ProfileModel profile;
    private boolean builtDarkTheme;

    private TextView resolutionValue;
    private TextView orientationValue;
    private TextView displayValue;
    private TextView backgroundValue;
    private TextView graphicsValue;
    private TextView fpsValue;
    private TextView fontValue;
    private TextView keyLayoutValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        builtDarkTheme = AppTheme.isDark(this);
        appPath = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_APP_PATH);
        appDir = appPath == null ? null : new File(appPath);
        if (appDir == null || !appDir.isDirectory()) {
            Toast.makeText(this, AppText.Main.FILE_MISSING,
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        J2meDefaults.ensureConfig(appDir);
        profileDir = new File(Config.getConfigsDir(), appDir.getName());
        profile = ProfilesManager.loadConfig(profileDir);
        if (profile == null) {
            profile = new ProfileModel(profileDir);
        }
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
                appDir.getName(), 32);
        content = page.content;

        buildGameSection();
        buildDisplaySection();
        buildPerformanceSection();
        buildFontSection();
        buildKeySection();
        buildResetSection();
        return page.root;
    }

    private void buildGameSection() {
        ui.addSection(content, AppText.Config.CURRENT_GAME);
        LinearLayout card = ui.addCard(content);
        ui.addInfoRow(card, AppText.Files.FILE_NAME, appDir.getName());
        ui.addInfoRow(card, AppText.Main.FILE_PATH, appPath);
        ui.addInfoRow(card, AppText.Files.PARAM_FILE,
                new File(profileDir, "config.json").getAbsolutePath());
        ui.addNote(content, AppText.Config.J2ME_CONFIG_NOTE);
    }

    private void buildDisplaySection() {
        ui.addSection(content, AppText.Options.DISPLAY);
        LinearLayout card = ui.addCard(content);

        resolutionValue = ui.addRow(card, AppText.Config.RESOLUTION,
                AppText.Config.RESOLUTION_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseResolution();
                    }
                });
        orientationValue = ui.addRow(card, AppText.Config.SCREEN_ORIENTATION,
                AppText.Config.ORIENTATION_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseOrientation();
                    }
                });
        displayValue = ui.addRow(card, AppText.Config.DISPLAY_MODE,
                AppText.Config.DISPLAY_MODE_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseDisplayMode();
                    }
                });
        backgroundValue = ui.addRow(card, AppText.Config.BACKGROUND_COLOR,
                AppText.Config.BACKGROUND_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseBackground();
                    }
                });
    }

    private void buildPerformanceSection() {
        ui.addSection(content, AppText.Config.PERFORMANCE);
        LinearLayout card = ui.addCard(content);

        graphicsValue = ui.addRow(card, AppText.Config.J2ME_GRAPHICS,
                AppText.Config.J2ME_GRAPHICS_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseGraphics();
                    }
                });
        fpsValue = ui.addRow(card, AppText.Config.FPS_LIMIT,
                AppText.Settings.JAVA_FPS_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseFpsLimit();
                    }
                });
        ui.addSwitchRow(card, AppText.GameMenu.FPS,
                AppText.Config.FPS_HINT, profile.showFps,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView,
                                                 boolean isChecked) {
                        profile.showFps = isChecked;
                        save();
                    }
                });
    }

    private void buildFontSection() {
        ui.addSection(content, AppText.Config.FONT_SIZE);
        LinearLayout card = ui.addCard(content);

        fontValue = ui.addRow(card, AppText.Config.FONT_SIZE,
                AppText.Settings.JAVA_FONT_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseFontSize();
                    }
                });
        ui.addSwitchRow(card, AppText.Config.ANTIALIAS,
                AppText.Settings.ANTIALIAS_HINT, profile.fontAA,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView,
                                                 boolean isChecked) {
                        profile.fontAA = isChecked;
                        save();
                    }
                });
        ui.addSwitchRow(card, AppText.Config.TOUCH_INPUT,
                AppText.Settings.JAVA_TOUCH_HINT, profile.touchInput,
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView,
                                                 boolean isChecked) {
                        profile.touchInput = isChecked;
                        save();
                    }
                });
    }

    private void buildKeySection() {
        ui.addSection(content, AppText.Config.KEY_MAPPING);
        LinearLayout card = ui.addCard(content);
        keyLayoutValue = ui.addRow(card, AppText.Keypad.LAYOUT,
                AppText.Config.KEY_MAPPING_HINT, "", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseKeyLayout();
                    }
                });
    }

    private void buildResetSection() {
        ui.addSection(content, AppText.Config.RESET_DEFAULTS);
        LinearLayout card = ui.addCard(content);
        ui.addRow(card, AppText.Options.RESTORE_DEFAULT_PARAMS,
                AppText.Config.RESET_J2ME_ALL_CONFIRM,
                AppText.RESTORE_DEFAULT, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmReset();
                    }
                });
    }

    private void refreshValues() {
        if (resolutionValue != null) {
            resolutionValue.setText(AppSettings.resolutionName(
                    profile.screenWidth, profile.screenHeight));
        }
        if (orientationValue != null) {
            orientationValue.setText(orientationName());
        }
        if (displayValue != null) {
            displayValue.setText(displayModeName());
        }
        if (backgroundValue != null) {
            backgroundValue.setText(backgroundName());
        }
        if (graphicsValue != null) {
            graphicsValue.setText(profile.graphicsMode == 1
                    ? "OpenGL" : AppText.Settings.SOFTWARE);
        }
        if (fpsValue != null) {
            fpsValue.setText(fpsLimitName());
        }
        if (fontValue != null) {
            fontValue.setText(fontSizeName());
        }
        if (keyLayoutValue != null) {
            keyLayoutValue.setText(keyLayoutName());
        }
    }

    private void chooseResolution() {
        ResolutionDialog.show(this, profile.screenWidth, profile.screenHeight,
                new ResolutionDialog.Listener() {
                    @Override
                    public void onResolutionSelected(int width, int height) {
                        boolean autoFont = fontSizeIndex() == 0;
                        profile.screenWidth = width;
                        profile.screenHeight = height;
                        if (autoFont) {
                            J2meDefaults.applyAutoFontSizes(profile);
                        }
                        saveAndRefresh();
                    }
                });
    }

    private void chooseOrientation() {
        String[] items = {AppText.Options.PORTRAIT, AppText.Options.LANDSCAPE,
                AppText.THEME_SYSTEM};
        int checked = profile.orientation == 3 ? 1
                : profile.orientation == 1 ? 2 : 0;
        AppDialog.showChoice(this, AppText.Config.SCREEN_ORIENTATION, items,
                checked, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        profile.orientation = which == 1 ? 3
                                : which == 2 ? 1 : 2;
                        saveAndRefresh();
                    }
                });
    }

    private void chooseDisplayMode() {
        String[] items = {AppText.Options.FIT_TOP, AppText.Options.FIT_CENTER,
                AppText.Options.STRETCH, AppText.Config.CROP_FILL_J2ME};
        AppDialog.showChoice(this, AppText.Config.DISPLAY_MODE, items,
                displayModeIndex(), new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        profile.screenScaleToFit = true;
                        profile.screenScaleRatio = 100;
                        if (which == 2 || which == 3) {
                            profile.screenScaleType = 2;
                            profile.screenGravity = 2;
                            profile.screenKeepAspectRatio = false;
                        } else {
                            profile.screenScaleType = 1;
                            profile.screenGravity = which == 1 ? 2 : 1;
                            profile.screenKeepAspectRatio = true;
                        }
                        saveAndRefresh();
                    }
                });
    }

    private void chooseBackground() {
        final String[] items = {AppText.Config.LIGHT_GRAY_D0,
                AppText.Config.BLACK, AppText.Config.WHITE,
                AppText.Config.LIGHT_BLUE};
        final int[] colors = {0xFFD0D0D0, 0xFF000000, 0xFFFFFFFF, 0xFF87CEEB};
        int checked = 0;
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] == profile.screenBackgroundColor) {
                checked = i;
                break;
            }
        }
        AppDialog.showChoice(this, AppText.Config.BACKGROUND_COLOR, items,
                checked, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        profile.screenBackgroundColor = colors[which];
                        saveAndRefresh();
                    }
                });
    }

    private void chooseGraphics() {
        String[] items = {AppText.Settings.SOFTWARE, "OpenGL"};
        AppDialog.showChoice(this, AppText.Config.J2ME_GRAPHICS, items,
                profile.graphicsMode == 1 ? 1 : 0, new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        profile.graphicsMode = which == 1 ? 1 : 0;
                        saveAndRefresh();
                    }
                });
    }

    private void chooseFpsLimit() {
        String[] items = {AppText.Options.UNLIMITED, "30 FPS", "60 FPS"};
        final int[] values = {0, 30, 60};
        int checked = profile.fpsLimit == 30 ? 1
                : profile.fpsLimit == 60 ? 2 : 0;
        AppDialog.showChoice(this, AppText.Config.FPS_LIMIT, items, checked,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        profile.fpsLimit = values[which];
                        saveAndRefresh();
                    }
                });
    }

    private void chooseFontSize() {
        String[] items = {AppText.Options.AUTO_FONT, AppText.Options.SMALL,
                AppText.Config.NORMAL, AppText.Options.LARGE};
        AppDialog.showChoice(this, AppText.Config.FONT_SIZE, items,
                fontSizeIndex(), new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        if (which == 0) {
                            J2meDefaults.applyAutoFontSizes(profile);
                        } else if (which == 1) {
                            profile.fontSizeSmall = 16;
                            profile.fontSizeMedium = 19;
                            profile.fontSizeLarge = 22;
                        } else if (which == 3) {
                            profile.fontSizeSmall = 21;
                            profile.fontSizeMedium = 25;
                            profile.fontSizeLarge = 29;
                        } else {
                            profile.fontSizeSmall = 18;
                            profile.fontSizeMedium = 22;
                            profile.fontSizeLarge = 26;
                        }
                        saveAndRefresh();
                    }
                });
    }

    private void chooseKeyLayout() {
        String[] items = {AppText.Config.DEFAULT, AppText.Options.DEVICE_NOKIA_E62,
                AppText.Options.DEVICE_SIEMENS, AppText.Options.DEVICE_MOTOROLA};
        final int[] values = {0, 4, 1, 2};
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == profile.keyCodesLayout) {
                checked = i;
                break;
            }
        }
        AppDialog.showChoice(this, AppText.Keypad.LAYOUT, items, checked,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        profile.keyCodesLayout = values[which];
                        saveAndRefresh();
                    }
                });
    }

    private void confirmReset() {
        AppDialog.showConfirm(this, AppText.Options.RESTORE_DEFAULT_PARAMS,
                AppText.Config.RESET_J2ME_ALL_CONFIRM, AppText.RESTORE,
                new Runnable() {
                    @Override
                    public void run() {
                        profile = new ProfileModel(profileDir);
                        profile.showKeyboard = false;
                        save();
                        refreshValues();
                        Toast.makeText(J2meConfigActivity.this,
                                AppText.Config.RESTORED_DEFAULTS,
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private int displayModeIndex() {
        if (profile.screenScaleType == 2) {
            return 2;
        }
        return profile.screenGravity == 2 ? 1 : 0;
    }

    private String displayModeName() {
        switch (displayModeIndex()) {
            case 1:
                return AppText.Options.FIT_CENTER;
            case 2:
                return AppText.Options.STRETCH;
            default:
                return AppText.Options.FIT_TOP;
        }
    }

    private String orientationName() {
        if (profile.orientation == 3) {
            return AppText.Options.LANDSCAPE;
        }
        if (profile.orientation == 1) {
            return AppText.THEME_SYSTEM;
        }
        return AppText.Options.PORTRAIT;
    }

    private String backgroundName() {
        int color = profile.screenBackgroundColor;
        if (color == 0xFF000000) {
            return AppText.Config.BLACK;
        }
        if (color == 0xFFFFFFFF) {
            return AppText.Config.WHITE;
        }
        if (color == 0xFF87CEEB) {
            return AppText.Config.LIGHT_BLUE;
        }
        return AppText.Config.LIGHT_GRAY;
    }

    private String fpsLimitName() {
        if (profile.fpsLimit == 30) {
            return "30 FPS";
        }
        if (profile.fpsLimit == 60) {
            return "60 FPS";
        }
        return AppText.Options.UNLIMITED;
    }

    private int fontSizeIndex() {
        ProfileModel auto = new ProfileModel(profileDir);
        J2meDefaults.applyAutoFontSizes(auto);
        if (profile.fontSizeSmall == auto.fontSizeSmall
                && profile.fontSizeMedium == auto.fontSizeMedium
                && profile.fontSizeLarge == auto.fontSizeLarge) {
            return 0;
        }
        if (profile.fontSizeMedium <= 19) {
            return 1;
        }
        if (profile.fontSizeMedium >= 25) {
            return 3;
        }
        return 2;
    }

    private String fontSizeName() {
        switch (fontSizeIndex()) {
            case 0:
                return AppText.Options.AUTO_FONT;
            case 1:
                return AppText.Options.SMALL;
            case 3:
                return AppText.Options.LARGE;
            default:
                return AppText.Config.NORMAL;
        }
    }

    private String keyLayoutName() {
        switch (profile.keyCodesLayout) {
            case 4:
                return AppText.Options.DEVICE_NOKIA_E62;
            case 1:
                return AppText.Options.DEVICE_SIEMENS;
            case 2:
                return AppText.Options.DEVICE_MOTOROLA;
            default:
                return AppText.Config.DEFAULT;
        }
    }

    private void saveAndRefresh() {
        save();
        refreshValues();
    }

    private void save() {
        profile.showKeyboard = false;
        try {
            ProfilesManager.saveConfig(profile);
        } catch (Throwable error) {
            Toast.makeText(this, AppText.Config.SAVE_FAILED,
                    Toast.LENGTH_LONG).show();
        }
    }
}
