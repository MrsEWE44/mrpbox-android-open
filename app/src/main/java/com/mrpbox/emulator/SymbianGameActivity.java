package com.mrpbox.emulator;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.github.eka2l1.emu.Emulator;
import com.github.eka2l1.emu.Keycode;
import com.github.eka2l1.emu.PermissionRequester;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Symbian (EKA2L1) game screen with the same look and controls as the MRP and
 * J2ME runtimes: floating menu / keypad buttons, the shared virtual keypad,
 * a slide-in settings panel and the same screenshot / restart / exit flow.
 */
public class SymbianGameActivity extends Activity implements PermissionRequester {
    public static final String EXTRA_APP_UID = SymbianManager.EXTRA_APP_UID;
    public static final String EXTRA_APP_NAME = SymbianManager.EXTRA_APP_NAME;

    private static final int REQ_RUNTIME_PERMISSIONS = 91;
    /** Guest apps may record audio or use the camera, ask once when starting. */
    private static final String[] STARTUP_PERMISSIONS = {
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.RECORD_AUDIO
    };
    private final Semaphore permissionLock = new Semaphore(0);

    private static final int ORIENTATION_DEFAULT = 0;
    private static final int ORIENTATION_AUTO = 1;
    private static final int ORIENTATION_PORTRAIT = 2;
    private static final int ORIENTATION_LANDSCAPE = 3;

    private FrameLayout rootLayout;
    private SurfaceView surfaceView;
    private KeypadView keypadView;
    private TextView menuButton;
    private TextView keypadButton;
    private OverlayButtonAutoHide overlayAutoHide;
    private FrameLayout menuOverlay;
    private ScrollView menuScroll;
    private LinearLayout menuPanel;

    private AppTheme.Palette uiTheme;
    private long uid;
    private String appName;
    private boolean launched;
    private final SparseIntArray heldKeys = new SparseIntArray();
    private SparseIntArray hardwareKeys;
    private SparseIntArray defaultKeyMap;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private boolean blankDialogShown;
    private final Runnable blankCheckTask = new Runnable() {
        @Override
        public void run() {
            checkBlankFrame(0);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        uid = intent.getLongExtra(EXTRA_APP_UID, 0L);
        appName = intent.getStringExtra(EXTRA_APP_NAME);
        if (uid == 0L) {
            Toast.makeText(this, AppText.Symbian.INVALID_APP, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        if (!SymbianManager.isSupported() || !SymbianManager.prepare(this)) {
            Toast.makeText(this, AppText.Symbian.UNSUPPORTED_CPU, Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        SymbianManager.applyDeviceSelection(this);
        if (!SymbianManager.isKnownApp(this, uid)) {
            Toast.makeText(this, AppText.Symbian.APP_MISSING, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        uiTheme = AppTheme.palette(this);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        if (AppSettings.isKeepScreenOn(this)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        Emulator.setContext(this);
        Emulator.setVibration(SymbianSettings.isVibration(this));
        hardwareKeys = KeyMapSettings.load(this);
        defaultKeyMap = com.github.eka2l1.settings.KeyMapper.getDefaultKeyMap();

        setContentView(buildLayout());
        hideSystemUi();
        applyOrientation();
        applyScreenParams();

        overlayAutoHide = new OverlayButtonAutoHide(menuButton, keypadButton);
        overlayAutoHide.setDelayMillis(AppSettings.getOverlayHideSeconds(this) * 1000);
        overlayAutoHide.show();
    }

    // ------------------------------------------------------------------
    // Runtime permissions (camera / microphone / location)
    // ------------------------------------------------------------------

    @Override
    protected void onStart() {
        super.onStart();
        requestStartupPermissions();
    }

    private void requestStartupPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return;
        }
        final java.util.List<String> missing = new java.util.ArrayList<String>();
        for (String permission : STARTUP_PERMISSIONS) {
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission);
            }
        }
        if (missing.isEmpty()) {
            return;
        }
        try {
            requestPermissions(missing.toArray(new String[0]), REQ_RUNTIME_PERMISSIONS);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RUNTIME_PERMISSIONS) {
            permissionLock.release();
        }
    }

    /**
     * Called by the native core (camera / audio record / location) from a
     * background thread; blocks until the user answers.
     */
    @Override
    public void requestPermissionsAndWait(String[] permissions) throws InterruptedException {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                || permissions == null || permissions.length == 0) {
            return;
        }
        boolean missing = false;
        for (String permission : permissions) {
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                missing = true;
                break;
            }
        }
        if (!missing) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            // Never block the UI thread, just ask and let the guest retry.
            try {
                requestPermissions(permissions, REQ_RUNTIME_PERMISSIONS);
            } catch (Throwable ignored) {
            }
            return;
        }
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    requestPermissions(permissions, REQ_RUNTIME_PERMISSIONS);
                } catch (Throwable t) {
                    permissionLock.release();
                }
            }
        });
        permissionLock.tryAcquire(60, TimeUnit.SECONDS);
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    private View buildLayout() {
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.BLACK);

        surfaceView = new SurfaceView(this);
        surfaceView.setWillNotDraw(true);
        surfaceView.setFocusableInTouchMode(true);
        surfaceView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return handleTouch(event);
            }
        });
        surfaceView.getHolder().addCallback(new SurfaceHolder.Callback2() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
                Emulator.surfaceChanged(holder.getSurface(), width, height);
                if (!launched) {
                    launched = true;
                    if (!Emulator.launchApp((int) uid)) {
                        uiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                showLaunchFailedDialog();
                            }
                        });
                        return;
                    }
                    uiHandler.postDelayed(blankCheckTask, 12000);
                }
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                releaseKeys();
                Emulator.surfaceDestroyed();
            }

            @Override
            public void surfaceRedrawNeeded(SurfaceHolder holder) {
                Emulator.surfaceRedrawNeeded();
            }
        });
        rootLayout.addView(surfaceView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        keypadView = new KeypadView(this, new KeypadView.OnKeyEventListener() {
            @Override
            public void onKeyDown(int key) {
                pressSymbianKey(toScanCode(key), 0);
            }

            @Override
            public void onKeyUp(int key) {
                pressSymbianKey(toScanCode(key), 1);
            }
        });
        keypadView.setMode(KeypadView.getSavedMode(this));
        keypadView.setOnLayoutChangedListener(new KeypadView.OnLayoutChangedListener() {
            @Override
            public void onKeypadLayoutChanged(int reservedHeight) {
                applySurfaceBottomInset(reservedHeight);
            }
        });
        rootLayout.addView(keypadView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        menuButton = createTopButton("≡", AppText.GAME_MENU, 23);
        menuButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (overlayAutoHide != null) {
                    overlayAutoHide.reset();
                }
                showMenuPanel();
            }
        });
        FrameLayout.LayoutParams menuLp = new FrameLayout.LayoutParams(dp(46), dp(46));
        menuLp.gravity = Gravity.TOP | Gravity.END;
        menuLp.topMargin = dp(8);
        menuLp.rightMargin = dp(8);
        rootLayout.addView(menuButton, menuLp);

        keypadButton = createTopButton(AppText.Keypad.KEY, AppText.Keypad.CHOOSE_LAYOUT_TITLE, 15);
        keypadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (overlayAutoHide != null) {
                    overlayAutoHide.reset();
                }
                showKeypadDialog();
            }
        });
        FrameLayout.LayoutParams keyLp = new FrameLayout.LayoutParams(dp(46), dp(46));
        keyLp.gravity = Gravity.TOP | Gravity.END;
        keyLp.topMargin = dp(8 + 46 + 7);
        keyLp.rightMargin = dp(8);
        rootLayout.addView(keypadButton, keyLp);

        buildMenuOverlay();
        return rootLayout;
    }

    private TextView createTopButton(String text, String description, int textSize) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
        button.setTextColor(Color.WHITE);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setContentDescription(description);
        button.setBackground(UiKit.roundedStroke(this, 0x99000000, 13, 0x55FFFFFF));
        button.setAlpha(0.88f);
        button.setElevation(dp(4));
        return button;
    }

    private void applySurfaceBottomInset(int reservedHeight) {
        if (surfaceView == null) {
            return;
        }
        ViewGroup.LayoutParams params = surfaceView.getLayoutParams();
        if (!(params instanceof FrameLayout.LayoutParams)) {
            return;
        }
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) params;
        if (lp.bottomMargin != reservedHeight) {
            lp.bottomMargin = Math.max(0, reservedHeight);
            surfaceView.setLayoutParams(lp);
        }
    }

    private void buildMenuOverlay() {
        menuOverlay = new FrameLayout(this);
        menuOverlay.setBackgroundColor(uiTheme.scrim);
        menuOverlay.setVisibility(View.GONE);
        menuOverlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenuPanel();
            }
        });

        menuScroll = new ScrollView(this);
        menuScroll.setFillViewport(false);
        menuScroll.setVerticalScrollBarEnabled(false);
        menuScroll.setBackground(UiKit.roundedStroke(this, uiTheme.card,
                AppDimens.RADIUS_XL, uiTheme.cardStroke));
        menuScroll.setElevation(dp(8));

        menuPanel = new LinearLayout(this);
        menuPanel.setOrientation(LinearLayout.VERTICAL);
        menuPanel.setPadding(dp(6), dp(4), dp(6), dp(6));
        menuScroll.addView(menuPanel, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int panelWidth = Math.min(dp(286), screenWidth - dp(20));
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                panelWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        panelLp.gravity = Gravity.TOP | Gravity.END;
        panelLp.topMargin = dp(8);
        panelLp.rightMargin = dp(8);
        menuOverlay.addView(menuScroll, panelLp);

        menuOverlay.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                int available = bottom - top;
                if (available <= 0 || menuScroll == null) {
                    return;
                }
                int height = Math.min(dp(640), Math.max(dp(150), available - dp(16)));
                ViewGroup.LayoutParams lp = menuScroll.getLayoutParams();
                if (lp != null && lp.height != height) {
                    lp.height = height;
                    menuScroll.setLayoutParams(lp);
                }
            }
        });

        rootLayout.addView(menuOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void showMenuPanel() {
        if (isFinishing() || menuOverlay == null) {
            return;
        }
        rebuildMenuPanel();
        menuOverlay.setVisibility(View.VISIBLE);
        menuOverlay.bringToFront();
        if (overlayAutoHide != null) {
            overlayAutoHide.cancel();
        }
        setOverlayButtonsVisible(false);
    }

    private void hideMenuPanel() {
        if (menuOverlay != null) {
            menuOverlay.setVisibility(View.GONE);
        }
        setOverlayButtonsVisible(true);
        if (overlayAutoHide != null) {
            overlayAutoHide.show();
        }
    }

    private void setOverlayButtonsVisible(boolean visible) {
        int value = visible ? View.VISIBLE : View.GONE;
        if (menuButton != null) {
            menuButton.setVisibility(value);
        }
        if (keypadButton != null) {
            keypadButton.setVisibility(value);
        }
    }

    private void rebuildMenuPanel() {
        menuPanel.removeAllViews();
        GameMenuUi.addHeader(this, menuPanel, AppText.GAME_MENU,
                appName == null ? "" : appName, uiTheme, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        hideMenuPanel();
                    }
                });
        addMenuItem(AppText.GameMenu.CONTINUE, AppText.GameMenu.BACK_TO_GAME,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        hideMenuPanel();
                    }
                });
        GameMenuUi.addDivider(this, menuPanel, uiTheme);
        addMenuItem(AppText.SCREENSHOT, AppText.GameMenu.SAVE_PNG,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        takeScreenshot();
                    }
                });
        addMenuItem(AppText.GameMenu.DISPLAY_SETTINGS,
                SymbianSettings.scaleTypeName(SymbianSettings.getScaleType(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showScaleTypeDialog();
                    }
                });
        addMenuItem(AppText.Symbian.SCALE_RATIO,
                SymbianSettings.getScaleRatio(this) + "%",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showScaleRatioDialog();
                    }
                });
        addMenuItem(AppText.Config.SCREEN_ORIENTATION,
                AppSettings.orientationName(SymbianSettings.getOrientation(this)),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showOrientationDialog();
                    }
                });
        addMenuItem(AppText.KEYPAD_SETTINGS, KeypadView.modeLabel(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showKeypadDialog();
                    }
                });
        addMenuItem(AppText.Symbian.VIBRATION,
                SymbianSettings.isVibration(this) ? AppText.ON : AppText.OFF,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        boolean value = !SymbianSettings.isVibration(SymbianGameActivity.this);
                        SymbianSettings.setVibration(SymbianGameActivity.this, value);
                        Emulator.setVibration(value);
                        rebuildMenuPanel();
                    }
                });
        GameMenuUi.addDivider(this, menuPanel, uiTheme);
        addMenuItem(AppText.GameMenu.RESTART, AppText.GameMenu.RESTART_DESC,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmRestart();
                    }
                });
        addMenuItem(AppText.GameMenu.EXIT, AppText.GameMenu.BACK_TO_LIBRARY,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        confirmExit();
                    }
                });
    }

    private void addMenuItem(String title, String value, View.OnClickListener listener) {
        GameMenuUi.addItem(this, menuPanel, title, value, uiTheme, listener);
    }

    // ------------------------------------------------------------------
    // Screen parameters
    // ------------------------------------------------------------------

    private void applyScreenParams() {
        int background = SymbianSettings.getBackgroundColor(this);
        Emulator.setScreenParams(background, SymbianSettings.getScaleRatio(this),
                SymbianSettings.getScaleType(this), SymbianSettings.getGravity(this),
                "", 0.0f, false);
    }

    private void applyOrientation() {
        int orientation = SymbianSettings.getOrientation(this);
        switch (orientation) {
            case AppSettings.ORIENTATION_LANDSCAPE:
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                break;
            case AppSettings.ORIENTATION_AUTO:
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
                break;
            case AppSettings.ORIENTATION_PORTRAIT:
            default:
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
                break;
        }
    }

    private void showScaleTypeDialog() {
        final int current = SymbianSettings.getScaleType(this);
        String[] items = new String[]{
                SymbianSettings.scaleTypeName(SymbianSettings.SCALE_FILL),
                SymbianSettings.scaleTypeName(SymbianSettings.SCALE_FIT),
                SymbianSettings.scaleTypeName(SymbianSettings.SCALE_NONE)
        };
        new AlertDialog.Builder(this)
                .setTitle(AppText.GameMenu.DISPLAY_SETTINGS)
                .setItems(items, (dialog, which) -> {
                    SymbianSettings.setScaleType(this, which);
                    applyScreenParams();
                    rebuildMenuPanel();
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void showScaleRatioDialog() {
        SliderDialog.show(this, AppText.Symbian.SCALE_RATIO, 50, 200, 5,
                SymbianSettings.getScaleRatio(this), "%", false, null,
                new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        SymbianSettings.setScaleRatio(SymbianGameActivity.this, value);
                        applyScreenParams();
                        rebuildMenuPanel();
                    }
                });
    }

    private void showOrientationDialog() {
        String[] items = new String[]{
                AppText.Options.PORTRAIT,
                AppText.Options.LANDSCAPE,
                AppText.Options.AUTO_ROTATE
        };
        new AlertDialog.Builder(this)
                .setTitle(AppText.Config.SCREEN_ORIENTATION)
                .setItems(items, (dialog, which) -> {
                    SymbianSettings.setOrientation(this, which);
                    applyOrientation();
                    rebuildMenuPanel();
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void showKeypadDialog() {
        String[] items = new String[]{
                AppText.Keypad.LAYOUT + "：" + KeypadView.modeLabel(this),
                AppText.Symbian.KEYPAD_OPACITY,
                AppText.Symbian.KEYPAD_SCALE
        };
        new AlertDialog.Builder(this)
                .setTitle(AppText.KEYPAD_SETTINGS)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        showKeypadModeDialog();
                    } else if (which == 1) {
                        showKeypadOpacityDialog();
                    } else {
                        showKeypadScaleDialog();
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void showKeypadModeDialog() {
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
                    keypadView.setMode(modes[which]);
                    rebuildMenuPanel();
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void showKeypadOpacityDialog() {
        SliderDialog.show(this, AppText.Symbian.KEYPAD_OPACITY, 20, 255, 5,
                KeypadView.getSavedOpacity(this), "%", true,
                AppText.GameMenu.TRANSPARENCY_HINT, new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        KeypadView.setSavedOpacity(SymbianGameActivity.this, value);
                        keypadView.setOpacity(value);
                    }
                });
    }

    private void showKeypadScaleDialog() {
        final int current = Math.max(60, Math.min(160, KeypadView.getSavedCustomScale(this)));
        SliderDialog.show(this, AppText.Keypad.SCALE_CUSTOM, 60, 160, 5, current, "%",
                false, AppText.Keypad.SCALE_TITLE, new SliderDialog.Listener() {
                    @Override
                    public void onValue(int value) {
                        KeypadView.setSavedCustomScale(SymbianGameActivity.this, value);
                        keypadView.setCustomScale(value);
                        if (KeypadView.getSavedMode(SymbianGameActivity.this)
                                != KeypadView.MODE_CUSTOM) {
                            KeypadView.setSavedMode(SymbianGameActivity.this,
                                    KeypadView.MODE_CUSTOM);
                            keypadView.setMode(KeypadView.MODE_CUSTOM);
                        }
                        rebuildMenuPanel();
                    }
                });
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    private boolean handleTouch(MotionEvent event) {
        if (!SymbianSettings.isTouchInput(this)) {
            return false;
        }
        int action;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                action = 0;
                break;
            case MotionEvent.ACTION_MOVE:
                action = 1;
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:
                action = 2;
                break;
            default:
                return false;
        }
        for (int i = 0; i < event.getPointerCount(); i++) {
            int id = event.getPointerId(i);
            float x = event.getX(i);
            float y = event.getY(i);
            int pressure = (int) (event.getPressure(i) * 0x7FFFFFFF);
            Emulator.touchScreen((int) x, (int) y, pressure, action, id);
        }
        return true;
    }

    private void pressSymbianKey(int scan, int state) {
        if (scan == Integer.MAX_VALUE) {
            return;
        }
        if (state == 0) {
            heldKeys.put(scan, state);
        } else {
            heldKeys.delete(scan);
        }
        Emulator.pressKey(scan, state);
    }

    private void releaseKeys() {
        for (int i = 0; i < heldKeys.size(); i++) {
            Emulator.pressKey(heldKeys.keyAt(i), 1);
        }
        heldKeys.clear();
    }

    /** Maps the shared on-screen key codes to Symbian scan codes. */
    public static int toScanCode(int code) {
        switch (code) {
            case 17:
                return Keycode.KEY_SOFT_LEFT;
            case 18:
                return Keycode.KEY_SOFT_RIGHT;
            case 12:
                return Keycode.KEY_UP;
            case 13:
                return Keycode.KEY_DOWN;
            case 14:
                return Keycode.KEY_LEFT;
            case 15:
                return Keycode.KEY_RIGHT;
            case 20:
                return Keycode.KEY_FIRE;
            case 19:
                return Keycode.KEY_CALL;
            case 16:
                return Keycode.KEY_END;
            case 10:
                return Keycode.KEY_STAR;
            case 11:
                return Keycode.KEY_POUND;
            case 0:
                return Keycode.KEY_NUM0;
            case 1:
                return Keycode.KEY_NUM1;
            case 2:
                return Keycode.KEY_NUM2;
            case 3:
                return Keycode.KEY_NUM3;
            case 4:
                return Keycode.KEY_NUM4;
            case 5:
                return Keycode.KEY_NUM5;
            case 6:
                return Keycode.KEY_NUM6;
            case 7:
                return Keycode.KEY_NUM7;
            case 8:
                return Keycode.KEY_NUM8;
            case 9:
                return Keycode.KEY_NUM9;
            default:
                return Integer.MAX_VALUE;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (hardwareKeys != null && (menuOverlay == null
                || menuOverlay.getVisibility() != View.VISIBLE)) {
            int action = KeyMapSettings.actionForKey(hardwareKeys, event.getKeyCode());
            int scan = action >= 0 ? toScanCode(action) : Integer.MAX_VALUE;
            if (scan == Integer.MAX_VALUE && defaultKeyMap != null) {
                scan = defaultKeyMap.get(event.getKeyCode(), Integer.MAX_VALUE);
            }
            if (scan != Integer.MAX_VALUE) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    pressSymbianKey(scan, 0);
                } else if (event.getAction() == KeyEvent.ACTION_UP) {
                    pressSymbianKey(scan, 1);
                }
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onPause() {
        super.onPause();
        releaseKeys();
    }

    @Override
    public void onBackPressed() {
        if (menuOverlay != null && menuOverlay.getVisibility() == View.VISIBLE) {
            hideMenuPanel();
            return;
        }
        if (overlayAutoHide != null && overlayAutoHide.isHidden()) {
            overlayAutoHide.show();
            return;
        }
        showMenuPanel();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        } else {
            releaseKeys();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
    }

    @SuppressLint("NewApi")
    private void hideSystemUi() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                getWindow().setDecorFitsSystemWindows(false);
                android.view.WindowInsetsController controller = getWindow().getInsetsController();
                if (controller != null) {
                    controller.hide(android.view.WindowInsets.Type.systemBars());
                    controller.setSystemBarsBehavior(
                            android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }
        } catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------
    // Screenshot / restart / exit
    // ------------------------------------------------------------------

    // ------------------------------------------------------------------
    // Blank screen detection
    // ------------------------------------------------------------------

    /**
     * The SIS registry can list an executable that the package never actually
     * installed (channel / online-installer builds).  EKA2L1 then cannot spawn
     * the process, which used to leave a black screen forever.
     */
    private void showLaunchFailedDialog() {
        if (isFinishing()) {
            return;
        }
        blankDialogShown = true;
        new AlertDialog.Builder(this)
                .setTitle(AppText.Symbian.TITLE)
                .setMessage(AppText.Symbian.LAUNCH_NO_PROGRAM)
                .setCancelable(false)
                .setPositiveButton(AppText.Symbian.EXIT_GAME, (dialog, which) -> finish())
                .setNeutralButton(AppText.Symbian.RETRY, (dialog, which) -> {
                    finish();
                    startActivity(SymbianManager.launchIntent(this, uid, appName));
                })
                .show();
    }

    private void checkBlankFrame(final int attempt) {
        if (isFinishing() || blankDialogShown || !launched) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || surfaceView == null) {
            return;
        }
        final int width = surfaceView.getWidth();
        final int height = surfaceView.getHeight();
        if (width <= 0 || height <= 0) {
            if (attempt < 2) {
                uiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        checkBlankFrame(attempt + 1);
                    }
                }, 4000);
            }
            return;
        }
        final Bitmap bitmap;
        try {
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        } catch (Throwable t) {
            return;
        }
        try {
            PixelCopy.request(surfaceView, bitmap, new PixelCopy.OnPixelCopyFinishedListener() {
                @Override
                public void onPixelCopyFinished(int copyResult) {
                    boolean blank = copyResult == PixelCopy.SUCCESS && isBlankBitmap(bitmap);
                    bitmap.recycle();
                    if (isFinishing() || blankDialogShown) {
                        return;
                    }
                    if (blank) {
                        if (attempt < 2) {
                            uiHandler.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    checkBlankFrame(attempt + 1);
                                }
                            }, 5000);
                        } else {
                            showBlankNotice();
                        }
                    }
                }
            }, uiHandler);
        } catch (Throwable t) {
            bitmap.recycle();
        }
    }

    /** True when the frame is essentially one solid colour. */
    private static boolean isBlankBitmap(Bitmap bitmap) {
        int min = 255;
        int max = 0;
        int stepX = Math.max(1, bitmap.getWidth() / 48);
        int stepY = Math.max(1, bitmap.getHeight() / 48);
        for (int y = 0; y < bitmap.getHeight(); y += stepY) {
            for (int x = 0; x < bitmap.getWidth(); x += stepX) {
                int color = bitmap.getPixel(x, y);
                int luminance = (((color >> 16) & 0xFF) * 3
                        + ((color >> 8) & 0xFF) * 6 + (color & 0xFF)) / 10;
                if (luminance < min) {
                    min = luminance;
                }
                if (luminance > max) {
                    max = luminance;
                }
            }
        }
        return max - min <= 8;
    }

    private void showBlankNotice() {
        if (isFinishing() || blankDialogShown) {
            return;
        }
        blankDialogShown = true;
        new AlertDialog.Builder(this)
                .setTitle(AppText.Symbian.NO_PICTURE_TITLE)
                .setMessage(AppText.Symbian.NO_PICTURE_MESSAGE)
                .setCancelable(false)
                .setPositiveButton(AppText.Symbian.RETRY, (dialog, which) -> restartSelf())
                .setNeutralButton(AppText.Symbian.KEEP_WAITING, (dialog, which) -> {
                    blankDialogShown = false;
                    uiHandler.postDelayed(blankCheckTask, 8000);
                })
                .setNegativeButton(AppText.GameMenu.EXIT, (dialog, which) -> backToLibrary())
                .show();
    }

    @Override
    protected void onDestroy() {
        uiHandler.removeCallbacks(blankCheckTask);
        super.onDestroy();
    }

    private void takeScreenshot() {
        hideMenuPanel();
        try {
            File base = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (base == null) {
                base = getFilesDir();
            }
            File dir = new File(base, "screenshots");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException(AppText.GameMenu.SCREENSHOT_DIR_FAILED);
            }
            String name = "mrpbox_symbian_"
                    + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date())
                    + ".png";
            File file = new File(dir, name);
            if (Emulator.saveScreenshotTo(file.getAbsolutePath())) {
                Toast.makeText(this, AppText.GameMenu.SCREENSHOT_SAVED
                        + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, AppText.Symbian.SCREENSHOT_FAILED, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            AppErrors.report(this, AppText.GameMenu.SCREENSHOT_FAILED, e);
        }
    }

    private void confirmRestart() {
        AppDialog.showConfirm(this, AppText.GameMenu.RESTART,
                AppText.Symbian.RESTART_CONFIRM, AppText.GameMenu.RESTART,
                new Runnable() {
                    @Override
                    public void run() {
                        restartSelf();
                    }
                });
    }

    private void confirmExit() {
        AppDialog.showConfirm(this, AppText.GameMenu.EXIT,
                AppText.Symbian.EXIT_CONFIRM, AppText.GameMenu.EXIT,
                new Runnable() {
                    @Override
                    public void run() {
                        backToLibrary();
                    }
                });
    }

    private void restartSelf() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setAction(MainActivity.ACTION_RUN_SYMBIAN);
        intent.putExtra(MainActivity.EXTRA_SYMBIAN_UID, uid);
        intent.putExtra(MainActivity.EXTRA_SYMBIAN_NAME, appName);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        Emulator.exitInstance();
    }

    private void backToLibrary() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        Emulator.exitInstance();
    }

    private int dp(int value) {
        return AppDimens.dp(this, value);
    }
}
