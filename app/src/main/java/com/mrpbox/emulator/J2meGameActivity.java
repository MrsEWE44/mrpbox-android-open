package com.mrpbox.emulator;

import android.content.Intent;
import android.content.res.Configuration;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.io.File;
import java.lang.reflect.Method;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.event.CanvasEvent;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.keyboard.KeyMapper;
import javax.microedition.shell.MicroActivity;

import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.config.ProfileModel;
import ru.playsoftware.j2meloader.config.ProfilesManager;
import ru.playsoftware.j2meloader.util.Constants;

/**
 * J2ME game screen with the same controls as the MRPBox MRP screen:
 * the top-right menu/keypad buttons, the shared virtual keypad and the same
 * game-menu entries.  J2ME-specific options live under the "更多" entry.
 */
public class J2meGameActivity extends MicroActivity implements KeypadView.OnKeyEventListener {
    static {
        Config.setGameActivityClass(J2meGameActivity.class.getName());
        Config.setOwnKeyboard(true);
    }

    private FrameLayout rootOverlay;
    private KeypadView keypadView;
    private AppTheme.Palette uiTheme;
    private TextView menuButton;
    private TextView keypadButton;
    private OverlayButtonAutoHide overlayAutoHide;
    private LinearLayout keypadEditBar;
    private View keypadDeleteZone;
    private boolean keypadEditing;
    private FrameLayout menuOverlay;
    private ScrollView menuScroll;
    private LinearLayout menuPanel;
    private FrameLayout moreOverlay;
    private ScrollView moreScroll;
    private LinearLayout morePanel;
    private String appName = "";
    private String appPath = "";
    private File profileDir;
    private ProfileModel profile;
    private boolean soundOn = true;
    private boolean showFps;
    private Runnable pendingApply;
    /** True once the J2ME runtime has been told to stop, for any reason. */
    private boolean runtimeClosing;

    private interface Choice {
        void onChoice(int index);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        uiTheme = AppTheme.palette(this);

        if (binding != null && binding.toolbar != null) {
            binding.toolbar.setVisibility(View.GONE);
        }
        requestImmersive();

        Intent intent = getIntent();
        Uri data = intent == null ? null : intent.getData();
        if (data != null) {
            appPath = "file".equals(data.getScheme()) ? data.getPath() : data.toString();
        }
        if (intent != null) {
            String name = intent.getStringExtra(Constants.KEY_MIDLET_NAME);
            if (name != null && name.length() > 0) {
                appName = name;
            }
        } else {
            appName = getTitle() == null ? "" : getTitle().toString();
        }
        profileDir = new File(Config.getConfigsDir(), new File(appPath).getName());
        profile = ProfilesManager.loadConfig(profileDir);
        if (profile == null) {
            profile = new ProfileModel(profileDir);
        }
        if (profile.screenScaleType <= 0) {
            profile.screenScaleType = 1;
        }
        if (profile.screenGravity < 1 || profile.screenGravity > 4) {
            profile.screenGravity = 1;
        }
        showFps = profile.showFps;
        KeyMapSettings.applyToJ2me(this, profile);
        KeyMapper.setKeyMapping(profile);

        View content = findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup)) {
            return;
        }
        buildOverlay((ViewGroup) content);
        overlayAutoHide = new OverlayButtonAutoHide(menuButton, keypadButton);
        overlayAutoHide.setDelayMillis(AppSettings.getOverlayHideSeconds(this) * 1000);
        overlayAutoHide.show();
    }

    @Override
    protected void onDestroy() {
        if (overlayAutoHide != null) {
            overlayAutoHide.release();
        }
        // Closing the game window (menu "exit", task removal, system destroy)
        // must also stop the MIDlet thread; otherwise the game keeps running in
        // the :midlet process after we return to the library.
        if (!isChangingConfigurations() && !runtimeClosing) {
            runtimeClosing = true;
            shutdownRuntime();
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (moreOverlay != null && moreOverlay.getVisibility() == View.VISIBLE) {
            hideMore();
            return;
        }
        if (menuOverlay != null && menuOverlay.getVisibility() == View.VISIBLE) {
            hideMenu();
            return;
        }
        if (keypadEditing) {
            finishKeypadEdit();
            return;
        }
        if (overlayAutoHide != null && overlayAutoHide.isHidden()) {
            overlayAutoHide.show();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                onBackPressed();
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private void requestImmersive() {
        try {
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                    getWindow(), getWindow().getDecorView());
            if (controller != null) {
                controller.hide(WindowInsetsCompat.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } catch (Throwable ignored) {
        }
    }

    private void buildOverlay(ViewGroup content) {
        rootOverlay = new FrameLayout(this);
        rootOverlay.setBackgroundColor(Color.TRANSPARENT);
        content.addView(rootOverlay, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        keypadView = new KeypadView(this, this);
        keypadView.setOnLayoutChangedListener(new KeypadView.OnLayoutChangedListener() {
            @Override
            public void onKeypadLayoutChanged(int reservedHeight) {
                applyGameBottomInset(reservedHeight);
            }
        });
        keypadView.setOnKeySelectedListener(new KeypadView.OnKeySelectedListener() {
            @Override
            public void onKeySelected(int code, String label, int scalePercent) {
                showSingleKeyScaleDialog(code, label, scalePercent);
            }
        });
        rootOverlay.addView(keypadView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        menuButton = makeTopButton("≡", AppText.GAME_MENU, 23);
        menuButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (overlayAutoHide != null) {
                    overlayAutoHide.reset();
                }
                showMenu();
            }
        });
        FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(dp(46), dp(46));
        menuLp.gravity = Gravity.TOP | Gravity.END;
        menuLp.topMargin = dp(8);
        menuLp.rightMargin = dp(8);
        rootOverlay.addView(menuButton, menuLp);

        keypadButton = makeTopButton(AppText.Keypad.KEY, AppText.Keypad.CHOOSE_LAYOUT_TITLE, 15);
        keypadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (overlayAutoHide != null) {
                    overlayAutoHide.reset();
                }
                showKeypadSettingsDialog();
            }
        });
        FrameLayout.LayoutParams keyLp = new FrameLayout.LayoutParams(dp(46), dp(46));
        keyLp.gravity = Gravity.TOP | Gravity.END;
        keyLp.topMargin = dp(8 + 46 + 7);
        keyLp.rightMargin = dp(8);
        rootOverlay.addView(keypadButton, keyLp);

        keypadDeleteZone = createKeypadDeleteZone();
        FrameLayout.LayoutParams zoneLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        zoneLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        zoneLp.topMargin = dp(56);
        rootOverlay.addView(keypadDeleteZone, zoneLp);
        keypadView.setDeleteZone(keypadDeleteZone);

        keypadEditBar = createKeypadEditBar();
        FrameLayout.LayoutParams editLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        editLp.gravity = Gravity.TOP;
        rootOverlay.addView(keypadEditBar, editLp);

        buildMenuOverlay();
        buildMoreOverlay();
        Displayable.setVirtualSize(profile.screenWidth, profile.screenHeight);
        applyScale();
        javax.microedition.lcdui.Canvas.setBackgroundColor(profile.screenBackgroundColor);
        javax.microedition.lcdui.Canvas.setLimitFps(profile.fpsLimit);
        javax.microedition.lcdui.Canvas.setHasTouchInput(profile.touchInput);
        javax.microedition.lcdui.Canvas.setShowFps(showFps);
        applyLive();
        focusGame();
        scheduleFocus();
    }

    /** Keeps the Java game area above the virtual keypad. */
    private void applyGameBottomInset(int reservedHeight) {
        if (binding == null || binding.displayableContainer == null) {
            return;
        }
        ViewGroup.LayoutParams params = binding.displayableContainer.getLayoutParams();
        if (!(params instanceof LinearLayout.LayoutParams)) {
            return;
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) params;
        if (lp.bottomMargin != reservedHeight) {
            lp.bottomMargin = reservedHeight;
            binding.displayableContainer.setLayoutParams(lp);
        }
    }

    /** Small red drop target used while editing the custom keypad. */
    private View createKeypadDeleteZone() {
        TextView zone = new TextView(this);
        zone.setText(AppText.Keypad.HIDE_HINT);
        zone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        zone.setTextColor(Color.WHITE);
        zone.setGravity(Gravity.CENTER);
        zone.setPadding(dp(18), dp(10), dp(18), dp(10));
        zone.setBackground(UiKit.roundedStroke(this, 0xE6B91C1C,
                AppDimens.RADIUS_M, 0x88FFFFFF));
        zone.setVisibility(View.GONE);
        return zone;
    }

    private LinearLayout createKeypadEditBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(7), dp(8), dp(7));
        bar.setBackgroundColor(0xF21B1D22);

        TextView hint = new TextView(this);
        hint.setText(AppText.Keypad.DRAG_HINT2);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setTextColor(0xFFE5E7EB);
        bar.addView(hint, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView reset = makeEditButton(AppText.RESET);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keypadView.resetEditLayout();
                Toast.makeText(J2meGameActivity.this, AppText.Keypad.RESET_HINT,
                        Toast.LENGTH_SHORT).show();
            }
        });
        bar.addView(reset);

        TextView undo = makeEditButton(AppText.Keypad.UNDO);
        undo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!keypadView.undoEdit()) {
                    Toast.makeText(J2meGameActivity.this, AppText.Keypad.NOTHING_TO_UNDO,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        bar.addView(undo);

        TextView done = makeEditButton(AppText.APPLY);
        done.setTextColor(0xFF93C5FD);
        done.setTypeface(Typeface.DEFAULT_BOLD);
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishKeypadEdit();
            }
        });
        bar.addView(done);
        bar.setVisibility(View.GONE);
        return bar;
    }

    private TextView makeEditButton(String text) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        button.setTextColor(0xFFE5E7EB);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(9), dp(6), dp(9), dp(6));
        return button;
    }

    private TextView makeTopButton(String text, String description, int textSize) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setContentDescription(description);
        button.setBackground(UiKit.roundedStroke(this, 0x99000000,
                13, 0x55FFFFFF));
        button.setAlpha(0.88f);
        button.setElevation(dp(4));
        return button;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        uiTheme = AppTheme.palette(AppTheme.isDark(this, newConfig));
        refreshMenuTheme();
        if (menuPanel != null) {
            rebuildMenuPanel();
        }
        if (morePanel != null) {
            rebuildMorePanel();
        }
    }

    /** Applies a new palette to the already created menu overlays. */
    private void refreshMenuTheme() {
        if (menuOverlay != null) {
            menuOverlay.setBackgroundColor(uiTheme.scrim);
        }
        if (moreOverlay != null) {
            moreOverlay.setBackgroundColor(uiTheme.scrim);
        }
        if (menuScroll != null) {
            menuScroll.setBackground(UiKit.roundedStroke(this, uiTheme.card,
                    AppDimens.RADIUS_XL, uiTheme.cardStroke));
        }
        if (moreScroll != null) {
            moreScroll.setBackground(UiKit.roundedStroke(this, uiTheme.card,
                    AppDimens.RADIUS_XL, uiTheme.cardStroke));
        }
    }

    private void buildMenuOverlay() {
        menuOverlay = new FrameLayout(this);
        menuOverlay.setBackgroundColor(uiTheme.scrim);
        menuOverlay.setVisibility(View.GONE);
        menuOverlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu();
            }
        });

        ScrollView scroll = new ScrollView(this);
        menuScroll = scroll;
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(UiKit.roundedStroke(this, uiTheme.card,
                AppDimens.RADIUS_XL, uiTheme.cardStroke));
        scroll.setElevation(dp(8));

        menuPanel = new LinearLayout(this);
        menuPanel.setOrientation(LinearLayout.VERTICAL);
        menuPanel.setPadding(dp(6), dp(6), dp(6), dp(8));
        scroll.addView(menuPanel, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int panelWidth = Math.min(dp(286), screenWidth - dp(20));
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                panelWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        panelLp.gravity = Gravity.TOP | Gravity.END;
        panelLp.topMargin = dp(8);
        panelLp.rightMargin = dp(8);
        menuOverlay.addView(scroll, panelLp);

        rootOverlay.addView(menuOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void buildMoreOverlay() {
        moreOverlay = new FrameLayout(this);
        moreOverlay.setBackgroundColor(uiTheme.scrim);
        moreOverlay.setVisibility(View.GONE);
        moreOverlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMore();
            }
        });

        ScrollView scroll = new ScrollView(this);
        moreScroll = scroll;
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(UiKit.roundedStroke(this, uiTheme.card,
                AppDimens.RADIUS_XL, uiTheme.cardStroke));
        scroll.setElevation(dp(8));

        morePanel = new LinearLayout(this);
        morePanel.setOrientation(LinearLayout.VERTICAL);
        morePanel.setPadding(dp(6), dp(6), dp(6), dp(8));
        scroll.addView(morePanel, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int panelWidth = Math.min(dp(300), screenWidth - dp(20));
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                panelWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        panelLp.gravity = Gravity.TOP | Gravity.END;
        panelLp.topMargin = dp(8);
        panelLp.rightMargin = dp(8);
        moreOverlay.addView(scroll, panelLp);

        rootOverlay.addView(moreOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showMenu() {
        if (menuOverlay == null) {
            return;
        }
        rebuildMenuPanel();
        if (menuScroll != null) {
            FrameLayout.LayoutParams lp =
                    (FrameLayout.LayoutParams) menuScroll.getLayoutParams();
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            menuScroll.setLayoutParams(lp);
        }
        menuOverlay.setVisibility(View.VISIBLE);
        menuOverlay.bringToFront();
        menuButton.setVisibility(View.GONE);
        keypadButton.setVisibility(View.GONE);
        if (overlayAutoHide != null) {
            overlayAutoHide.cancel();
        }
        if (menuScroll != null) {
            menuScroll.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (menuScroll == null || menuOverlay == null
                            || menuOverlay.getVisibility() != View.VISIBLE) {
                        return;
                    }
                    int max = menuOverlay.getHeight() - dp(16);
                    if (max > 0 && menuScroll.getHeight() > max) {
                        FrameLayout.LayoutParams lp =
                                (FrameLayout.LayoutParams) menuScroll.getLayoutParams();
                        lp.height = max;
                        menuScroll.setLayoutParams(lp);
                    }
                }
            }, 60);
        }
    }

    private void hideMenu() {
        if (menuOverlay != null) {
            menuOverlay.setVisibility(View.GONE);
        }
        if (menuButton != null) {
            menuButton.setVisibility(View.VISIBLE);
        }
        if (keypadButton != null) {
            keypadButton.setVisibility(View.VISIBLE);
        }
        if (overlayAutoHide != null) {
            overlayAutoHide.show();
        }
        focusGame();
    }

    private void showMore() {
        if (moreOverlay == null) {
            return;
        }
        hideMenu();
        rebuildMorePanel();
        moreOverlay.setVisibility(View.VISIBLE);
        moreOverlay.bringToFront();
        menuButton.setVisibility(View.GONE);
        keypadButton.setVisibility(View.GONE);
        if (overlayAutoHide != null) {
            overlayAutoHide.cancel();
        }
    }

    private void hideMore() {
        if (moreOverlay != null) {
            moreOverlay.setVisibility(View.GONE);
        }
        menuButton.setVisibility(View.VISIBLE);
        keypadButton.setVisibility(View.VISIBLE);
        if (overlayAutoHide != null) {
            overlayAutoHide.show();
        }
        focusGame();
    }

    private void rebuildMenuPanel() {
        menuPanel.removeAllViews();
        addMenuHeader(AppText.GAME_MENU, appName.length() > 0 ? appName : AppText.Main.J2ME_GAME, menuPanel);

        addMenuItem(menuPanel, AppText.GameMenu.CONTINUE, AppText.GameMenu.BACK_TO_GAME, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu();
            }
        });
        addMenuDivider(menuPanel);
        addMenuItem(menuPanel, AppText.SCREENSHOT, AppText.GameMenu.SAVE_PNG, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                takeScreenshot();
            }
        });
        addMenuItem(menuPanel, AppText.GameMenu.DISPLAY_SETTINGS, displayModeName(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseDisplayMode();
            }
        });
        addMenuItem(menuPanel, AppText.Config.RESOLUTION, profile.screenWidth + " × " + profile.screenHeight,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        chooseResolution();
                    }
                });
        addMenuItem(menuPanel, AppText.Config.SCREEN_ORIENTATION, orientationName(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseOrientation();
            }
        });
        addMenuItem(menuPanel, AppText.KEYPAD_SETTINGS, KeypadView.modeLabel(this, keypadView.getMode()),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showKeypadSettingsDialog();
                    }
                });
        addMenuItem(menuPanel, AppText.GameMenu.SOUND, soundOn ? AppText.ON : AppText.OFF, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleSound();
            }
        });
        addMenuItem(menuPanel, AppText.GameMenu.FPS, showFps ? AppText.ON : AppText.OFF,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        setLocalFps(!showFps);
                        hideMenu();
                        rebuildMenuPanel();
                    }
                });
        addMenuItem(menuPanel, AppText.MORE, AppText.Config.J2ME_SETTINGS, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMore();
            }
        });
        addMenuDivider(menuPanel);
        addMenuItem(menuPanel, AppText.GameMenu.RESTART, AppText.GameMenu.RESTART_DESC, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                restartGame();
            }
        });
        addMenuItem(menuPanel, AppText.GameMenu.EXIT, AppText.GameMenu.BACK_TO_LIBRARY, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exitGame();
            }
        });
    }

    private void rebuildMorePanel() {
        morePanel.removeAllViews();
        addMenuHeader(AppText.Config.MORE_SETTINGS, AppText.Config.J2ME_PARAMS, morePanel);

        addMenuItem(morePanel, AppText.Config.BACKGROUND_COLOR, backgroundName(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseBackground();
            }
        });
        addMenuItem(morePanel, AppText.Config.FONT_SIZE, fontSizeName(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseFontSize();
            }
        });
        addMenuItem(morePanel, AppText.Config.ANTIALIAS, profile.fontAA ? AppText.ON : AppText.OFF,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        profile.fontAA = !profile.fontAA;
                        Font.applySettings(profile);
                        saveAndApply();
                    }
                });
        addMenuItem(morePanel, AppText.Config.TOUCH_INPUT, profile.touchInput ? AppText.ON : AppText.OFF,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        profile.touchInput = !profile.touchInput;
                        javax.microedition.lcdui.Canvas.setHasTouchInput(profile.touchInput);
                        saveAndApply();
                    }
                });
        addMenuItem(morePanel, AppText.Config.FPS_LIMIT, fpsLimitName(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseFpsLimit();
            }
        });
        addMenuItem(morePanel, AppText.Config.KEY_MAPPING, keyLayoutName(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseKeyLayout();
            }
        });
        addMenuDivider(morePanel);
        addMenuItem(morePanel, AppText.Config.RESET_DEFAULTS, AppText.Config.RESET_J2ME, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                AppDialog.showConfirm(J2meGameActivity.this, AppText.Config.RESET_DEFAULTS,
                        AppText.Config.RESET_J2ME_CONFIRM, AppText.RESET,
                        new Runnable() {
                            @Override
                            public void run() {
                                profile = new ProfileModel(profileDir);
                                Displayable.setVirtualSize(profile.screenWidth, profile.screenHeight);
                                applyScale();
                                javax.microedition.lcdui.Canvas.setLimitFps(profile.fpsLimit);
                                javax.microedition.lcdui.Canvas.setHasTouchInput(profile.touchInput);
                                Font.applySettings(profile);
                                saveAndApply();
                            }
                        });
            }
        });
    }

    private void addMenuHeader(String titleText, String subtitleText, LinearLayout panel) {
        GameMenuUi.addHeader(this, panel, titleText, subtitleText, uiTheme,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        hideMore();
                        hideMenu();
                    }
                });
    }

    private void addMenuItem(LinearLayout panel, String title, String value,
                             View.OnClickListener listener) {
        GameMenuUi.addItem(this, panel, title, value, uiTheme, listener);
    }

    private void addMenuDivider(LinearLayout panel) {
        GameMenuUi.addDivider(this, panel, uiTheme);
    }

    private void choose(String title, String[] items, int checked, final Choice callback) {
        AppDialog.showChoice(this, title, items, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                callback.onChoice(which);
            }
        });
    }

    private void chooseDisplayMode() {
        String[] items = {AppText.Options.FIT_TOP, AppText.Options.FIT_CENTER,
                AppText.Options.STRETCH, AppText.Config.CROP_FILL_J2ME};
        int checked = displayModeIndex();
        choose(AppText.GameMenu.DISPLAY_SETTINGS, items, checked, new Choice() {
            @Override
            public void onChoice(int index) {
                applyDisplayMode(index);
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

    private void applyDisplayMode(int index) {
        if (index == 2 || index == 3) {
            profile.screenScaleType = 2;
            profile.screenGravity = 2;
            profile.screenKeepAspectRatio = false;
        } else {
            profile.screenScaleType = 1;
            profile.screenGravity = index == 1 ? 2 : 1;
            profile.screenKeepAspectRatio = true;
        }
        profile.screenScaleToFit = true;
        profile.screenScaleRatio = 100;
        applyScale();
        saveAndApply();
    }

    private void chooseResolution() {
        ResolutionDialog.show(this, profile.screenWidth, profile.screenHeight,
                new ResolutionDialog.Listener() {
                    @Override
                    public void onResolutionSelected(int width, int height) {
                        profile.screenWidth = width;
                        profile.screenHeight = height;
                        applyVirtualSize(width, height);
                        saveAndApply();
                    }
                });
    }

    private void chooseOrientation() {
        String[] items = {AppText.Options.PORTRAIT, AppText.Options.LANDSCAPE, AppText.THEME_SYSTEM};
        int checked = profile.orientation == 3 ? 1 : profile.orientation == 1 ? 2 : 0;
        choose(AppText.Config.SCREEN_ORIENTATION, items, checked, new Choice() {
            @Override
            public void onChoice(int index) {
                profile.orientation = index == 1 ? 3 : index == 2 ? 1 : 2;
                applyOrientation();
                saveAndApply();
            }
        });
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

    private void showKeypadSettingsDialog() {
        KeypadSettingsDialog.show(this, new KeypadSettingsDialog.Listener() {
            @Override
            public String modeLabel() {
                return KeypadView.modeLabel(J2meGameActivity.this, keypadView.getMode());
            }

            @Override
            public String scaleLabel() {
                return keypadView.getCustomScale() + "%";
            }

            @Override
            public String opacityLabel() {
                return AppSettings.opacityPercent(keypadView.getOpacity());
            }

            @Override
            public void chooseLayout() {
                chooseKeypadMode();
            }

            @Override
            public void editLayout() {
                startKeypadEdit();
            }

            @Override
            public void chooseScale() {
                chooseKeypadScale();
            }

            @Override
            public void chooseOpacity() {
                chooseKeypadOpacity();
            }

            @Override
            public void saveLayout() {
                keypadView.saveLayout();
                Toast.makeText(J2meGameActivity.this,
                        AppText.Keypad.SAVE_SUCCESS, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void resetLayout() {
                keypadView.resetModeLayout();
                Toast.makeText(J2meGameActivity.this,
                        AppText.Keypad.RESET_SUCCESS, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void chooseKeypadMode() {
        KeypadLayoutDialog.show(this, new KeypadLayoutDialog.Listener() {
            @Override
            public void onLayoutChanged(int mode) {
                if (keypadEditing) {
                    finishKeypadEdit();
                }
                KeypadView.setSavedMode(J2meGameActivity.this, mode);
                keypadView.setMode(mode);
                if (mode == KeypadView.MODE_CUSTOM) {
                    keypadView.refreshCustomProfile();
                }
                rebuildMenuPanel();
            }
        }, keypadView.getMode());
    }

    private void chooseKeypadScale() {
        SliderDialog.show(this, AppText.Keypad.SCALE_TITLE, 50, 180, 5,
                keypadView.getCustomScale(), "%", false,
                AppText.Config.CUSTOM_ONLY_NOTE,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        if (keypadView.getMode() != KeypadView.MODE_CUSTOM) {
                            KeypadView.setSavedMode(J2meGameActivity.this,
                                    KeypadView.MODE_CUSTOM);
                            keypadView.setMode(KeypadView.MODE_CUSTOM);
                        }
                        keypadView.setCustomScale(value);
                        rebuildMenuPanel();
                    }
                });
    }

    private void chooseKeypadOpacity() {
        SliderDialog.show(this, AppText.KEYPAD_OPACITY, 20, 255, 5,
                keypadView.getOpacity(), "%", true,
                AppText.GameMenu.TRANSPARENCY_HINT,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        keypadView.setOpacity(value);
                    }
                });
    }

    private void startKeypadEdit() {
        if (keypadView.getMode() != KeypadView.MODE_CUSTOM) {
            KeypadView.setSavedMode(this, KeypadView.MODE_CUSTOM);
            keypadView.setMode(KeypadView.MODE_CUSTOM);
        }
        hideMenu();
        hideMore();
        keypadEditing = true;
        keypadView.setEditMode(true);
        keypadView.beginEditSession();
        if (keypadDeleteZone != null) {
            keypadDeleteZone.setVisibility(View.VISIBLE);
        }
        if (keypadEditBar != null) {
            keypadEditBar.setVisibility(View.VISIBLE);
        }
        if (menuButton != null) {
            menuButton.setVisibility(View.GONE);
        }
        if (keypadButton != null) {
            keypadButton.setVisibility(View.GONE);
        }
        if (overlayAutoHide != null) {
            overlayAutoHide.cancel();
        }
        Toast.makeText(this, AppText.Keypad.DRAG_HINT,
                Toast.LENGTH_LONG).show();
    }

    private void showSingleKeyScaleDialog(final int code, String label, int scalePercent) {
        KeypadSettingsDialog.showSingleKey(this, keypadView, code, label, scalePercent);
    }

    private void finishKeypadEdit() {
        if (!keypadEditing) {
            return;
        }
        keypadEditing = false;
        keypadView.setEditMode(false);
        keypadView.applyEditSession();
        if (keypadDeleteZone != null) {
            keypadDeleteZone.setVisibility(View.GONE);
        }
        if (keypadEditBar != null) {
            keypadEditBar.setVisibility(View.GONE);
        }
        if (menuButton != null) {
            menuButton.setVisibility(View.VISIBLE);
        }
        if (keypadButton != null) {
            keypadButton.setVisibility(View.VISIBLE);
        }
        if (overlayAutoHide != null) {
            overlayAutoHide.show();
        }
        rebuildMenuPanel();
        Toast.makeText(this, AppText.Keypad.SAVE_SUCCESS2, Toast.LENGTH_SHORT).show();
    }

    private void chooseBackground() {
        final String[] items = {AppText.Config.LIGHT_GRAY_D0, AppText.Config.BLACK, AppText.Config.WHITE, AppText.Config.LIGHT_BLUE};
        final int[] colors = {0xFFD0D0D0, 0xFF000000, 0xFFFFFFFF, 0xFF87CEEB};
        choose(AppText.Config.BACKGROUND_COLOR, items, 0, new Choice() {
            @Override
            public void onChoice(int index) {
                profile.screenBackgroundColor = colors[index];
                javax.microedition.lcdui.Canvas.setBackgroundColor(profile.screenBackgroundColor);
                saveAndApply();
            }
        });
    }

    private String backgroundName() {
        int c = profile.screenBackgroundColor;
        if (c == 0xFF000000) return AppText.Config.BLACK;
        if (c == 0xFFFFFFFF) return AppText.Config.WHITE;
        if (c == 0xFF87CEEB) return AppText.Config.LIGHT_BLUE;
        return AppText.Config.LIGHT_GRAY;
    }

    private void chooseFontSize() {
        String[] items = {AppText.Options.SMALL, AppText.Config.NORMAL, AppText.Options.LARGE};
        choose(AppText.Config.FONT_SIZE, items, 1, new Choice() {
            @Override
            public void onChoice(int index) {
                if (index == 0) {
                    profile.fontSizeSmall = 16;
                    profile.fontSizeMedium = 19;
                    profile.fontSizeLarge = 22;
                } else if (index == 2) {
                    profile.fontSizeSmall = 21;
                    profile.fontSizeMedium = 25;
                    profile.fontSizeLarge = 29;
                } else {
                    profile.fontSizeSmall = 18;
                    profile.fontSizeMedium = 22;
                    profile.fontSizeLarge = 26;
                }
                Font.applySettings(profile);
                saveAndApply();
            }
        });
    }

    private String fontSizeName() {
        return profile.fontSizeMedium <= 19 ? AppText.Options.SMALL : profile.fontSizeMedium >= 25 ? AppText.Options.LARGE : AppText.Config.NORMAL;
    }

    private void chooseFpsLimit() {
        String[] items = {AppText.Options.UNLIMITED, "30 FPS", "60 FPS"};
        final int[] values = {0, 30, 60};
        int checked = profile.fpsLimit == 30 ? 1 : profile.fpsLimit == 60 ? 2 : 0;
        choose(AppText.Config.FPS_LIMIT, items, checked, new Choice() {
            @Override
            public void onChoice(int index) {
                profile.fpsLimit = values[index];
                javax.microedition.lcdui.Canvas.setLimitFps(profile.fpsLimit);
                saveAndApply();
            }
        });
    }

    private String fpsLimitName() {
        if (profile.fpsLimit == 30) return "30 FPS";
        if (profile.fpsLimit == 60) return "60 FPS";
        return AppText.Options.UNLIMITED;
    }

    private void chooseKeyLayout() {
        String[] items = {AppText.Config.DEFAULT, AppText.Options.DEVICE_NOKIA_E62, AppText.Options.DEVICE_SIEMENS, AppText.Options.DEVICE_MOTOROLA};
        final int[] values = {0, 4, 1, 2};
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == profile.keyCodesLayout) {
                checked = i;
                break;
            }
        }
        choose(AppText.Keypad.LAYOUT, items, checked, new Choice() {
            @Override
            public void onChoice(int index) {
                profile.keyCodesLayout = values[index];
                KeyMapper.setKeyMapping(profile);
                saveAndApply();
            }
        });
    }

    private String keyLayoutName() {
        switch (profile.keyCodesLayout) {
            case 4: return AppText.Options.DEVICE_NOKIA_E62;
            case 1: return AppText.Options.DEVICE_SIEMENS;
            case 2: return AppText.Options.DEVICE_MOTOROLA;
            default: return AppText.Config.DEFAULT;
        }
    }

    private void saveProfile() {
        try {
            ProfilesManager.saveConfig(profile);
        } catch (Throwable ignored) {
        }
    }

    private void saveAndApply() {
        saveProfile();
        hideMenu();
        hideMore();
        applyLive();
    }

    private void applyLive() {
        if (isFinishing()) {
            return;
        }
        if (rootOverlay == null) {
            doApplyLive();
            return;
        }
        if (pendingApply != null) {
            rootOverlay.removeCallbacks(pendingApply);
        }
        pendingApply = new Runnable() {
            @Override
            public void run() {
                pendingApply = null;
                doApplyLive();
            }
        };
        // Coalesce rapid resolution/display changes; applying every tap can
        // allocate a new offscreen bitmap faster than the game can release it.
        rootOverlay.postDelayed(pendingApply, 350);
    }

    private void doApplyLive() {
        if (isFinishing()) {
            return;
        }
        Displayable current = getCurrent();
        if (current == null) {
            return;
        }
        if (current instanceof javax.microedition.lcdui.Canvas) {
            final javax.microedition.lcdui.Canvas canvas =
                    (javax.microedition.lcdui.Canvas) current;
            canvas.updateSize();
            canvas.repaint();
            android.view.View view = canvas.getDisplayableView();
            if (view == null) return;
            view.post(new Runnable() {
                @Override
                public void run() {
                    if (isFinishing()) {
                        return;
                    }
                    Display.postEvent(CanvasEvent.getInstance(canvas,
                            CanvasEvent.SIZE_CHANGED,
                            canvas.getWidth(), canvas.getHeight()));
                }
            });
        } else {
            setCurrent(current);
        }
    }

    private void applyScale() {
        javax.microedition.lcdui.Canvas.setScale(
                profile.screenGravity, profile.screenScaleType, profile.screenScaleRatio);
    }

    /** Applies a new virtual size to the running canvas without recreating it. */
    private void applyVirtualSize(int width, int height) {
        Displayable.setVirtualSize(width, height);
        applyScale();
        Displayable current = getCurrent();
        if (current == null) {
            return;
        }
        try {
            java.lang.reflect.Method update = current.getClass().getMethod("updateSize");
            update.invoke(current);
        } catch (Throwable ignored) {
        }
        try {
            current.getDisplayableView().invalidate();
        } catch (Throwable ignored) {
        }
    }

    private void applyOrientation() {
        int orientation;
        if (profile.orientation == 3) {
            orientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
        } else if (profile.orientation == 1) {
            orientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR;
        } else {
            orientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT;
        }
        try {
            setRequestedOrientation(orientation);
        } catch (Throwable ignored) {
        }
    }

    private void toggleSound() {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (am == null) {
            return;
        }
        soundOn = !soundOn;
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                soundOn ? AudioManager.ADJUST_UNMUTE : AudioManager.ADJUST_MUTE, 0);
        Toast.makeText(this, soundOn ? AppText.GameMenu.SOUND_ON : AppText.GameMenu.SOUND_OFF,
                Toast.LENGTH_SHORT).show();
        rebuildMenuPanel();
    }

    private void restartGame() {
        if (runtimeClosing) {
            return;
        }
        runtimeClosing = true;
        try {
            restartRuntime();
        } catch (Throwable t) {
            AppErrors.report(this, AppText.Keypad.CANNOT_RERUN, t);
        }
    }

    private void exitGame() {
        try {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        } catch (Throwable ignored) {
        }
        finish();
    }

    private void takeScreenshot() {
        View view = getWindow().getDecorView();
        if (view.getWidth() <= 0 || view.getHeight() <= 0) {
            return;
        }
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(),
                Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        File dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (dir == null) {
            dir = new File(getFilesDir(), "screenshots");
        }
        if (!dir.exists() && !dir.mkdirs()) {
            Toast.makeText(this, AppText.GameMenu.SCREENSHOT_DIR_FAILED, Toast.LENGTH_SHORT).show();
            return;
        }
        String name = "j2me_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                .format(new Date()) + ".png";
        File file = new File(dir, name);
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            Toast.makeText(this, AppText.GameMenu.SCREENSHOT_SAVED2 + file.getAbsolutePath(),
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            AppErrors.report(this, AppText.GameMenu.SCREENSHOT_FAILED, e);
        } finally {
            bitmap.recycle();
        }
        hideMenu();
    }

    @Override
    public void onKeyDown(int key) {
        dispatchBoxKey(key, true);
    }

    @Override
    public void onKeyUp(int key) {
        dispatchBoxKey(key, false);
    }

    private void dispatchBoxKey(int key, boolean down) {
        Displayable current = getCurrent();
        if (current != null) {
            int code = midpKeyCode(key);
            if (code != Integer.MIN_VALUE) {
                try {
                    Method method = current.getClass().getMethod(
                            down ? "postKeyPressed" : "postKeyReleased", int.class);
                    method.invoke(current, code);
                    return;
                } catch (Throwable ignored) {
                }
            }
        }
        int code = androidKeyCode(key);
        if (code == 0) {
            return;
        }
        KeyEvent event = new KeyEvent(down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP, code);
        View target = findGameSurface(getWindow().getDecorView());
        if (target != null) {
            target.requestFocus();
            target.dispatchKeyEvent(event);
        } else {
            getWindow().getDecorView().dispatchKeyEvent(event);
        }
    }

    /** Maps the MRPBox keypad code to the MIDP key code used by Canvas. */
    private static int midpKeyCode(int key) {
        switch (key) {
            case 0: return javax.microedition.lcdui.Canvas.KEY_NUM0;
            case 1: return javax.microedition.lcdui.Canvas.KEY_NUM1;
            case 2: return javax.microedition.lcdui.Canvas.KEY_NUM2;
            case 3: return javax.microedition.lcdui.Canvas.KEY_NUM3;
            case 4: return javax.microedition.lcdui.Canvas.KEY_NUM4;
            case 5: return javax.microedition.lcdui.Canvas.KEY_NUM5;
            case 6: return javax.microedition.lcdui.Canvas.KEY_NUM6;
            case 7: return javax.microedition.lcdui.Canvas.KEY_NUM7;
            case 8: return javax.microedition.lcdui.Canvas.KEY_NUM8;
            case 9: return javax.microedition.lcdui.Canvas.KEY_NUM9;
            case 10: return javax.microedition.lcdui.Canvas.KEY_STAR;
            case 11: return javax.microedition.lcdui.Canvas.KEY_POUND;
            case 12: return javax.microedition.lcdui.Canvas.KEY_UP;
            case 13: return javax.microedition.lcdui.Canvas.KEY_DOWN;
            case 14: return javax.microedition.lcdui.Canvas.KEY_LEFT;
            case 15: return javax.microedition.lcdui.Canvas.KEY_RIGHT;
            // J2ME Loader's virtual "F" key sends Canvas.KEY_FIRE; the number 5
            // is a separate key and must not be used for select/confirm.
            case 20: return javax.microedition.lcdui.Canvas.KEY_FIRE;
            case 17: return javax.microedition.lcdui.Canvas.KEY_SOFT_LEFT;
            case 18: return javax.microedition.lcdui.Canvas.KEY_SOFT_RIGHT;
            case 19: return javax.microedition.lcdui.Canvas.KEY_SEND;
            case 16: return javax.microedition.lcdui.Canvas.KEY_END;
            default: return Integer.MIN_VALUE;
        }
    }

    private static View findGameSurface(View view) {
        if (view instanceof SurfaceView) {
            return view;
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                View found = findGameSurface(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static int androidKeyCode(int key) {
        switch (key) {
            case 0: return KeyEvent.KEYCODE_0;
            case 1: return KeyEvent.KEYCODE_1;
            case 2: return KeyEvent.KEYCODE_2;
            case 3: return KeyEvent.KEYCODE_3;
            case 4: return KeyEvent.KEYCODE_4;
            case 5: return KeyEvent.KEYCODE_5;
            case 6: return KeyEvent.KEYCODE_6;
            case 7: return KeyEvent.KEYCODE_7;
            case 8: return KeyEvent.KEYCODE_8;
            case 9: return KeyEvent.KEYCODE_9;
            case 10: return KeyEvent.KEYCODE_STAR;
            case 11: return KeyEvent.KEYCODE_POUND;
            case 12: return KeyEvent.KEYCODE_DPAD_UP;
            case 13: return KeyEvent.KEYCODE_DPAD_DOWN;
            case 14: return KeyEvent.KEYCODE_DPAD_LEFT;
            case 15: return KeyEvent.KEYCODE_DPAD_RIGHT;
            case 20: return KeyEvent.KEYCODE_ENTER;
            case 17: return KeyEvent.KEYCODE_SOFT_LEFT;
            case 18: return KeyEvent.KEYCODE_SOFT_RIGHT;
            case 19: return KeyEvent.KEYCODE_CALL;
            case 16: return KeyEvent.KEYCODE_ENDCALL;
            default: return 0;
        }
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private void setLocalFps(boolean enabled) {
        showFps = enabled;
        profile.showFps = enabled;
        saveProfile();
        javax.microedition.lcdui.Canvas.setShowFps(enabled);
        syncFpsCounter(getCurrent());
    }

    /**
     * The running MIDlet's Canvas is loaded from the game DEX and can have a
     * different runtime class identity, so invoke the public method through
     * reflection instead of relying on instanceof.
     */
    private void syncFpsCounter(Displayable current) {
        if (current == null) {
            return;
        }
        try {
            java.lang.reflect.Method method =
                    current.getClass().getMethod("syncFpsCounter");
            method.invoke(current);
        } catch (Throwable ignored) {
        }
    }

    private void scheduleFocus() {
        if (rootOverlay == null) {
            return;
        }
        rootOverlay.postDelayed(new Runnable() {
            @Override
            public void run() {
                focusGame();
            }
        }, 300);
        rootOverlay.postDelayed(new Runnable() {
            @Override
            public void run() {
                focusGame();
            }
        }, 1200);
    }

    private void focusGame() {
        View surface = findGameSurface(getWindow().getDecorView());
        if (surface != null) {
            surface.setFocusableInTouchMode(true);
            surface.requestFocus();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (profile != null) {
            KeyMapSettings.applyToJ2me(this, profile);
            KeyMapper.setKeyMapping(profile);
        }
        if (overlayAutoHide != null) {
            overlayAutoHide.setDelayMillis(
                    AppSettings.getOverlayHideSeconds(this) * 1000);
            overlayAutoHide.show();
        }
        hideStockChrome();
        if (rootOverlay != null) {
            rootOverlay.bringToFront();
        }
        requestImmersive();
        focusGame();
        scheduleFocus();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideStockChrome();
            focusGame();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        return false;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        return false;
    }

    /** Hide the J2ME-Loader toolbar/action bar; this screen uses its own menu. */
    private void hideStockChrome() {
        try {
            if (getSupportActionBar() != null) {
                getSupportActionBar().hide();
            }
        } catch (Throwable ignored) {
        }
        if (binding != null && binding.toolbar != null) {
            binding.toolbar.setVisibility(View.GONE);
        }
    }
}
