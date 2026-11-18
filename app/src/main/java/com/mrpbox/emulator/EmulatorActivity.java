package com.mrpbox.emulator;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputFilter;
import android.text.InputType;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EmulatorActivity extends Activity {
    public static final String EXTRA_MRP_PATH = "com.mrpbox.emulator.EXTRA_MRP_PATH";
    public static final String EXTRA_MRP_FILE = "com.mrpbox.emulator.EXTRA_MRP_FILE";
    public static final String ACTION_STOP = "com.mrpbox.emulator.action.STOP";

    static {
        System.loadLibrary("mrpbox");
    }

    private static EmulatorActivity sInstance;

    private FrameLayout rootLayout;
    private GameView gameView;
    private KeypadView keypadView;
    private AppTheme.Palette uiTheme;
    private TextView menuButton;
    private TextView keypadButton;
    private OverlayButtonAutoHide overlayAutoHide;
    private SparseIntArray hardwareKeys;
    private boolean draggingOverlay;
    private float overlayStartRawX;
    private float overlayStartRawY;
    private float overlayStartX;
    private float overlayStartY;
    private FrameLayout menuOverlay;
    private ScrollView menuScroll;
    private LinearLayout menuPanel;
    private LinearLayout editBar;
    private TextView deleteZone;
    private SeekBar editOpacityBar;
    private boolean keypadEditing;
    private AlertDialog dialog;
    private TextView dialogTextView;
    private volatile SoundPlayer soundPlayer;
    private volatile HandlerThread soundThread;
    private volatile Handler soundHandler;
    private boolean exiting;
    private long lastBackTime;
    private String currentMrpFile;
    private GameConfig gameConfig;
    private long sessionStart;
    private boolean sessionRecorded;

    private final Handler handler = new Handler(Looper.getMainLooper());

    // Native entry points -------------------------------------------------
    private static native void nativeConfigure(int memoryMb, int speedPercent,
                                               int screenWidth, int screenHeight);

    private static native void nativeStart(String filesDir, String mrpPath);

    private static native void nativeStop();

    private static native void nativeSetSpeed(int speedPercent);

    static native void nativeKey(int action, int key);

    static native void nativeMouse(int action, int x, int y);

    private static native void nativeDialogResult(int key, String text);

    private static native void nativePause();

    private static native void nativeResume();

    static native boolean nativeCopyFrame(Bitmap bitmap);

    static native int nativeGetFrameWidth();

    static native int nativeGetFrameHeight();

    // Called by native code (on the emulator thread) ----------------------
    public static void showDialogFromNative(final String title, final String text, final int type) {
        final EmulatorActivity a = sInstance;
        if (a == null || a.isFinishing()) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                a.showDialogInternal(title, text, type);
            }
        });
    }

    public static void showEditFromNative(final String title, final String text,
                                          final int type, final int maxSize) {
        final EmulatorActivity a = sInstance;
        if (a == null || a.isFinishing()) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                a.showEditInternal(title, text, type, maxSize);
            }
        });
    }

    public static void hideDialogFromNative() {
        final EmulatorActivity a = sInstance;
        if (a == null) {
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                a.hideDialogInternal();
            }
        });
    }

    private static final Object[] SOUND_TOKENS = new Object[8];
    private static final Object SOUND_TOKEN_LOCK = new Object();

    public static int playSoundFromNative(final int type, final byte[] data, final int loop) {
        final EmulatorActivity a = sInstance;
        if (a == null || a.isFinishing() || data == null || data.length == 0) {
            return -1;
        }
        final Handler h = a.soundHandler;
        if (h == null) {
            return -1;
        }
        /*
         * The sound thread can be busy decoding/preparing a previous sound.
         * A queue of every effect then plays several actions behind the game.
         * Keep only the newest pending request for each sound slot; music
         * (type 1) and effects (type 0) still have independent slots.
         */
        final int slot = (type >= 0 && type < 8) ? type : 0;
        final Object token = new Object();
        synchronized (SOUND_TOKEN_LOCK) {
            Object old = SOUND_TOKENS[slot];
            if (old != null) {
                h.removeCallbacksAndMessages(old);
            }
            SOUND_TOKENS[slot] = token;
        }
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                SoundPlayer player = a.soundPlayer;
                if (player != null && !a.isFinishing()) {
                    player.play(type, data, loop);
                }
            }
        };
        if (!h.postAtTime(runnable, token, SystemClock.uptimeMillis())) {
            return -1;
        }
        return 0;
    }

    public static int stopSoundFromNative(final int type) {
        final EmulatorActivity a = sInstance;
        if (a == null) {
            return -1;
        }
        final Handler h = a.soundHandler;
        if (h == null) {
            return -1;
        }
        if (!h.post(new Runnable() {
            @Override
            public void run() {
                SoundPlayer player = a.soundPlayer;
                if (player != null) {
                    player.stop(type);
                }
            }
        })) {
            return -1;
        }
        return 0;
    }

    public static void exitFromNative() {
        final EmulatorActivity a = sInstance;
        if (a == null) {
            android.os.Process.killProcess(android.os.Process.myPid());
            return;
        }
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                a.exitEmulator(false);
            }
        });
    }

    // Activity lifecycle ---------------------------------------------------
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        uiTheme = AppTheme.palette(this);
        sInstance = this;
        AssetInstaller.install(this);
        soundPlayer = new SoundPlayer(this);
        soundThread = new HandlerThread("mrpbox-sound",
                android.os.Process.THREAD_PRIORITY_AUDIO);
        soundThread.start();
        soundHandler = new Handler(soundThread.getLooper());

        String mrpPath = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_MRP_PATH);
        currentMrpFile = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_MRP_FILE);

        if (currentMrpFile != null && currentMrpFile.length() > 0
                && !new File(currentMrpFile).isFile()) {
            Toast.makeText(this, AppText.Options.MRP_MOVED,
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Load (or create) the parameter file before building the view: the
        // keypad layout and the initial orientation both come from it.
        gameConfig = currentMrpFile != null && currentMrpFile.length() > 0
                ? GameConfigStore.loadOrCreate(this, currentMrpFile)
                : GameConfig.createGlobalDefaults(this);

        // Apply the saved orientation before inflating the view hierarchy so
        // the first layout already uses the requested orientation.
        applyOrientation();

        setContentView(buildLayout());
        hardwareKeys = KeyMapSettings.load(this);
        overlayAutoHide = new OverlayButtonAutoHide(menuButton, keypadButton);
        overlayAutoHide.setDelayMillis(AppSettings.getOverlayHideSeconds(this) * 1000);
        overlayAutoHide.show();
        // The window's decor view must exist before asking for the insets
        // controller.  Android 16 throws an NPE from PhoneWindow otherwise.
        hideSystemUi();

        applySettings();
        nativeConfigure(gameConfig.memoryMb, gameConfig.speedPercent,
                gameConfig.screenWidth, gameConfig.screenHeight);
        nativeStart(DataPaths.getRoot(this).getAbsolutePath(), mrpPath);

        sessionStart = SystemClock.elapsedRealtime();
        sessionRecorded = false;
        recordLaunch();
        scheduleIconCapture(6000, 3);
    }

    /**
     * MRP packages usually have no standard icon.  Capture the first useful
     * rendered frame once and use it as the game's library icon.
     */
    private void scheduleIconCapture(final int delay, final int attempts) {
        if (currentMrpFile == null || currentMrpFile.length() == 0 || rootLayout == null) {
            return;
        }
        if (GameIconStore.hasScreenshotIcon(this, currentMrpFile)) {
            return;
        }
        rootLayout.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) {
                    return;
                }
                if (captureIconFrame()) {
                    return;
                }
                if (attempts > 1 && !isFinishing()) {
                    scheduleIconCapture(5000, attempts - 1);
                }
            }
        }, delay);
    }

    private boolean captureIconFrame() {
        if (gameView == null || currentMrpFile == null) {
            return false;
        }
        Bitmap shot = null;
        try {
            shot = gameView.captureView();
            return GameIconStore.saveScreenshotIcon(this, currentMrpFile, shot);
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (shot != null && !shot.isRecycled()) {
                shot.recycle();
            }
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            exitEmulator(false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        hardwareKeys = KeyMapSettings.load(this);
        if (overlayAutoHide != null) {
            overlayAutoHide.setDelayMillis(
                    AppSettings.getOverlayHideSeconds(this) * 1000);
            overlayAutoHide.show();
        }
        applySettings();
        nativeResume();
        final Handler h = soundHandler;
        if (h != null) {
            h.post(new Runnable() {
                @Override
                public void run() {
                    SoundPlayer player = soundPlayer;
                    if (player != null) {
                        player.resume();
                    }
                }
            });
        }
    }

    @Override
    protected void onPause() {
        hideMenuPanel();
        if (currentMrpFile != null) {
            captureIconFrame();
        }
        final Handler h = soundHandler;
        if (h != null) {
            h.post(new Runnable() {
                @Override
                public void run() {
                    SoundPlayer player = soundPlayer;
                    if (player != null) {
                        player.pause();
                    }
                }
            });
        }
        nativePause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (overlayAutoHide != null) {
            overlayAutoHide.release();
        }
        recordSession();
        nativeStop();
        shutdownSound();
        if (sInstance == this) {
            sInstance = null;
        }
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (hardwareKeys != null && !keypadEditing
                && (menuOverlay == null || menuOverlay.getVisibility() != View.VISIBLE)) {
            int action = KeyMapSettings.actionForKey(hardwareKeys, event.getKeyCode());
            if (action >= 0) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    nativeKey(0, action);
                    return true;
                }
                if (event.getAction() == KeyEvent.ACTION_UP) {
                    nativeKey(1, action);
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (menuOverlay != null && menuOverlay.getVisibility() == View.VISIBLE) {
            hideMenuPanel();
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
        long now = SystemClock.elapsedRealtime();
        if (now - lastBackTime < 2000) {
            exitEmulator(false);
            return;
        }
        lastBackTime = now;
        nativeKey(0, 16); // MR_KEY_POWER
        nativeKey(1, 16);
        Toast.makeText(this, AppText.Options.BACK_TWICE, Toast.LENGTH_SHORT).show();
    }

    private void recordLaunch() {
        if (currentMrpFile == null || currentMrpFile.length() == 0) {
            return;
        }
        try {
            File file = new File(currentMrpFile);
            if (file.isFile()) {
                HistoryStore.recordLaunch(this, MrpInfoReader.read(file));
            }
        } catch (Exception ignored) {
        }
    }

    private void recordSession() {
        if (sessionRecorded || currentMrpFile == null || sessionStart <= 0) {
            return;
        }
        sessionRecorded = true;
        long elapsed = SystemClock.elapsedRealtime() - sessionStart;
        if (elapsed >= 1500L) {
            HistoryStore.addPlayTime(this, currentMrpFile, elapsed);
        }
    }

    private void applyOrientation() {
        int mode = gameConfig != null
                ? gameConfig.orientation : AppSettings.getOrientation(this);
        int requested;
        switch (mode) {
            case AppSettings.ORIENTATION_LANDSCAPE:
                requested = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
                break;
            case AppSettings.ORIENTATION_AUTO:
                requested = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR;
                break;
            case AppSettings.ORIENTATION_PORTRAIT:
            default:
                requested = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
                break;
        }
        if (getRequestedOrientation() != requested) {
            setRequestedOrientation(requested);
        }
    }

    private void applySettings() {
        applyOrientation();
        int displayMode = gameConfig != null
                ? gameConfig.displayMode : AppSettings.getDisplayMode(this);
        boolean showFps = gameConfig != null
                ? gameConfig.showFps : AppSettings.isShowFps(this);
        boolean smooth = gameConfig != null
                ? gameConfig.smoothScaling : AppSettings.isSmoothScaling(this);
        boolean keepOn = gameConfig != null
                ? gameConfig.keepScreenOn : AppSettings.isKeepScreenOn(this);
        boolean sound = gameConfig != null
                ? gameConfig.soundEnabled : AppSettings.isSoundEnabled(this);
        if (gameView != null) {
            gameView.setDisplayMode(displayMode);
            gameView.setShowFps(showFps);
            gameView.setSmoothScaling(smooth);
        }
        if (keepOn) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        final SoundPlayer player = soundPlayer;
        if (player != null) {
            player.setMuted(!sound);
        }
        nativeSetSpeed(gameConfig != null
                ? gameConfig.speedPercent : AppSettings.getSpeedPercent(this));
        if (keypadView != null) {
            if (keypadEditing) {
                finishKeypadEdit();
            }
            keypadView.refreshSettings();
        }
    }

    private void exitEmulator(boolean relaunch) {
        if (exiting) {
            return;
        }
        exiting = true;
        recordSession();
        hideMenuPanel();
        shutdownSound();
        nativeStop();

        Intent listIntent = new Intent(this, MainActivity.class);
        listIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (relaunch && currentMrpFile != null) {
            listIntent.setAction(MainActivity.ACTION_RUN_MRP);
            listIntent.putExtra(MainActivity.EXTRA_RUN_PATH, currentMrpFile);
        }
        try {
            startActivity(listIntent);
        } catch (Exception ignored) {
        }
        finish();
        // The emulator activity runs in its own process (:emu).  Kill it so a
        // fresh Unicorn instance is created next time.  The list activity is in
        // the main process and survives this kill.
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                android.os.Process.killProcess(android.os.Process.myPid());
            }
        }, 600);
    }

    /**
     * Releases the sound player on its own thread, then stops that thread.
     * quitSafely() drains the already queued release message first, so
     * MediaPlayer/AudioTrack teardown never touches the UI thread.
     */
    private void shutdownSound() {
        final SoundPlayer player = soundPlayer;
        soundPlayer = null;
        final Handler h = soundHandler;
        soundHandler = null;
        boolean posted = false;
        if (h != null) {
            posted = h.post(new Runnable() {
                @Override
                public void run() {
                    if (player != null) {
                        player.release();
                    }
                }
            });
        }
        if (!posted && player != null) {
            player.release();
        }
        HandlerThread thread = soundThread;
        soundThread = null;
        if (thread != null) {
            thread.quitSafely();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // Re-apply immersive mode after dialogs, notifications or the
            // system bars temporarily taking focus.
            hideSystemUi();
        }
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        Window window = getWindow();
        View decorView = window.getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            // Do not use Window.getInsetsController() here: it crashes with an
            // NPE on Android 16 when called before the decor view is attached.
            WindowInsetsController controller = decorView.getWindowInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars()
                        | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            decorView.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
    }

    private int dp(int v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    /** Keeps the game area above the virtual keypad instead of under it. */
    private void applyGameBottomInset(int reservedHeight) {
        if (gameView == null) {
            return;
        }
        ViewGroup.LayoutParams params = gameView.getLayoutParams();
        if (!(params instanceof FrameLayout.LayoutParams)) {
            return;
        }
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) params;
        int inset = keypadEditing ? Math.max(reservedHeight, keypadView.getReservedHeight())
                : reservedHeight;
        if (lp.bottomMargin != inset) {
            lp.bottomMargin = inset;
            gameView.setLayoutParams(lp);
        }
    }

    // UI construction ------------------------------------------------------
    private View buildLayout() {
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.BLACK);

        gameView = new GameView(this);
        rootLayout.addView(gameView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        keypadView = new KeypadView(this, new KeypadView.OnKeyEventListener() {
            @Override
            public void onKeyDown(int key) {
                nativeKey(0, key);
            }

            @Override
            public void onKeyUp(int key) {
                nativeKey(1, key);
            }
        }, gameConfig);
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
        rootLayout.addView(keypadView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        deleteZone = createDeleteZone();
        deleteZone.setVisibility(View.GONE);
        FrameLayout.LayoutParams zoneLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        zoneLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        zoneLp.topMargin = dp(64);
        rootLayout.addView(deleteZone, zoneLp);
        keypadView.setDeleteZone(deleteZone);

        editBar = createEditBar();
        editBar.setVisibility(View.GONE);
        FrameLayout.LayoutParams editLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        editLp.gravity = Gravity.TOP;
        rootLayout.addView(editBar, editLp);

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
                showKeypadModeDialog();
            }
        });
        FrameLayout.LayoutParams keyLp = new FrameLayout.LayoutParams(dp(46), dp(46));
        keyLp.gravity = Gravity.TOP | Gravity.END;
        keyLp.topMargin = dp(8 + 46 + 7);
        keyLp.rightMargin = dp(8);
        rootLayout.addView(keypadButton, keyLp);

        makeDraggable(menuButton, "menu_x", "menu_y");
        makeDraggable(keypadButton, "keypad_x", "keypad_y");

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
        button.setBackground(UiKit.roundedStroke(this, 0x99000000,
                13, 0x55FFFFFF));
        button.setAlpha(0.88f);
        button.setElevation(dp(4));
        return button;
    }

    /**
     * Long-press a floating button to drag it.  The position is stored as a
     * fraction of the screen so it survives rotation and resolution changes.
     */
    private void makeDraggable(final View button, final String keyX, final String keyY) {
        final SharedPreferences sp = getSharedPreferences("mrpbox_overlay", MODE_PRIVATE);
        button.post(new Runnable() {
            @Override
            public void run() {
                int w = rootLayout.getWidth();
                int h = rootLayout.getHeight();
                if (w <= 0 || h <= 0) {
                    return;
                }
                if (sp.contains(keyX) && sp.contains(keyY)) {
                    float x = sp.getFloat(keyX, button.getX() / w) * w;
                    float y = sp.getFloat(keyY, button.getY() / h) * h;
                    button.setX(clampFloat(x, 0, w - button.getWidth()));
                    button.setY(clampFloat(y, 0, h - button.getHeight()));
                }
            }
        });
        button.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                draggingOverlay = true;
                v.setPressed(true);
                return true;
            }
        });
        button.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        overlayStartRawX = event.getRawX();
                        overlayStartRawY = event.getRawY();
                        overlayStartX = v.getX();
                        overlayStartY = v.getY();
                        draggingOverlay = false;
                        break;
                    case MotionEvent.ACTION_MOVE:
                        if (draggingOverlay) {
                            float nx = overlayStartX + event.getRawX() - overlayStartRawX;
                            float ny = overlayStartY + event.getRawY() - overlayStartRawY;
                            v.setX(clampFloat(nx, 0, rootLayout.getWidth() - v.getWidth()));
                            v.setY(clampFloat(ny, 0, rootLayout.getHeight() - v.getHeight()));
                            return true;
                        }
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (draggingOverlay) {
                            draggingOverlay = false;
                            int w = rootLayout.getWidth();
                            int h = rootLayout.getHeight();
                            if (w > 0 && h > 0) {
                                sp.edit().putFloat(keyX, v.getX() / w)
                                        .putFloat(keyY, v.getY() / h).apply();
                            }
                            return true;
                        }
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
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

    private static float clampFloat(float value, float min, float max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        uiTheme = AppTheme.palette(AppTheme.isDark(this, newConfig));
        refreshMenuTheme();
        if (menuPanel != null) {
            rebuildMenuPanel();
        }
    }

    /** Applies a new palette to the already created menu overlay. */
    private void refreshMenuTheme() {
        if (menuOverlay != null) {
            menuOverlay.setBackgroundColor(uiTheme.scrim);
        }
        if (menuScroll != null) {
            menuScroll.setBackground(UiKit.roundedStroke(this, uiTheme.card,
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

        /*
         * The visible height must follow the *current* window, not the
         * portrait metrics captured in onCreate.  In landscape the old fixed
         * height (min(640dp, portraitHeight-16dp)) was taller than the screen,
         * so the bottom entries were clipped and could not be scrolled into
         * view.  Adjust the ScrollView height whenever the overlay is laid out.
         */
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
        /* The floating buttons would cover the right-hand values. */
        setOverlayButtonsVisible(false);
    }

    private void hideMenuPanel() {
        if (menuOverlay != null) {
            menuOverlay.setVisibility(View.GONE);
        }
        if (!keypadEditing) {
            setOverlayButtonsVisible(true);
            if (overlayAutoHide != null) {
                overlayAutoHide.show();
            }
        }
    }

    private void rebuildMenuPanel() {
        menuPanel.removeAllViews();
        addMenuHeader();
        addMenuItem(AppText.GameMenu.CONTINUE, AppText.GameMenu.BACK_TO_GAME, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenuPanel();
            }
        });
        addMenuDivider();
        addMenuItem(AppText.SCREENSHOT, AppText.GameMenu.SAVE_PNG, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                takeScreenshot();
            }
        });
        addMenuItem(AppText.GameMenu.DISPLAY_SETTINGS, AppSettings.displayModeName(
                gameConfig.displayMode), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDisplayDialog();
            }
        });
        addMenuItem(AppText.Config.RESOLUTION, AppSettings.resolutionName(
                gameConfig.screenWidth, gameConfig.screenHeight),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showResolutionDialog();
                    }
                });
        addMenuItem(AppText.Config.SCREEN_ORIENTATION, AppSettings.orientationName(
                gameConfig.orientation), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showOrientationDialog();
            }
        });
        addMenuItem(AppText.KEYPAD_SETTINGS, KeypadView.modeLabel(this, keypadView.getMode()),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showKeypadDialog();
                    }
                });
        addMenuItem(AppText.GameMenu.SOUND, gameConfig.soundEnabled ? AppText.ON : AppText.OFF,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleSound();
                    }
                });
        addMenuItem(AppText.Speed.TITLE, AppSettings.speedLabel(gameConfig.speedPercent),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showSpeedDialog();
                    }
                });
        addMenuItem(AppText.GameMenu.FPS, gameConfig.showFps ? AppText.ON : AppText.OFF,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        toggleFps();
                    }
                });
        addMenuDivider();
        addMenuItem(AppText.GameMenu.RESTART, AppText.GameMenu.RESTART_DESC, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmRestart();
            }
        });
        addMenuItem(AppText.GameMenu.EXIT, AppText.GameMenu.BACK_TO_LIBRARY, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmExit();
            }
        });
    }

    private void addMenuHeader() {
        String gameName = null;
        if (currentMrpFile != null) {
            gameName = MrpInfo.stripExtension(new File(currentMrpFile).getName());
            try {
                MrpInfo info = MrpInfoReader.read(new File(currentMrpFile));
                if (info.displayName().length() > 0) {
                    gameName = info.displayName();
                }
            } catch (Exception ignored) {
            }
        }
        GameMenuUi.addHeader(this, menuPanel, AppText.GAME_MENU, gameName, uiTheme,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        hideMenuPanel();
                    }
                });
    }

    private void addMenuItem(String title, String value, View.OnClickListener listener) {
        GameMenuUi.addItem(this, menuPanel, title, value, uiTheme, listener);
    }

    private void addMenuDivider() {
        GameMenuUi.addDivider(this, menuPanel, uiTheme);
    }

    private LinearLayout createEditBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0xE6222222);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));

        TextView label = new TextView(this);
        label.setText(AppText.Config.TRANSPARENCY);
        label.setTextColor(Color.WHITE);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        bar.addView(label, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        editOpacityBar = new SeekBar(this);
        editOpacityBar.setMax(255);
        editOpacityBar.setProgress(keypadView.getOpacity());
        editOpacityBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    keypadView.setOpacity(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        seekLp.setMargins(dp(6), 0, dp(6), 0);
        bar.addView(editOpacityBar, seekLp);

        TextView reset = createSmallButton(AppText.RESET);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keypadView.resetEditLayout();
                if (editOpacityBar != null) {
                    editOpacityBar.setProgress(keypadView.getOpacity());
                }
                Toast.makeText(EmulatorActivity.this, AppText.Keypad.RESET_HINT,
                        Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
        btnLp.setMargins(dp(3), 0, dp(3), 0);
        bar.addView(reset, btnLp);

        TextView undo = createSmallButton(AppText.Keypad.UNDO);
        undo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!keypadView.undoEdit()) {
                    Toast.makeText(EmulatorActivity.this, AppText.Keypad.NOTHING_TO_UNDO,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        bar.addView(undo, btnLp);

        TextView done = createSmallButton(AppText.APPLY);
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishKeypadEdit();
            }
        });
        bar.addView(done, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)));

        return bar;
    }

    private TextView createSmallButton(String text) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setBackground(UiKit.roundedStroke(this, 0xFF3A3A3A,
                5, 0xFF666666));
        button.setClickable(true);
        return button;
    }

    private TextView createDeleteZone() {
        TextView zone = new TextView(this);
        zone.setText(AppText.Keypad.HIDE_ZONE);
        zone.setTextColor(Color.WHITE);
        zone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        zone.setGravity(Gravity.CENTER);
        zone.setPadding(dp(18), dp(10), dp(18), dp(10));
        zone.setBackground(UiKit.roundedStroke(this, 0xCC8B1A1A,
                8, 0xFFFF6666));
        return zone;
    }

    // In-emulator dialogs --------------------------------------------------
    private void showDisplayDialog() {
        final String[] names = {
                AppText.Options.FIT_TOP,
                AppText.Options.FIT_CENTER,
                AppText.Options.STRETCH,
                AppText.Options.CROP
        };
        AppDialog.showChoice(this, AppText.GameMenu.DISPLAY_SETTINGS, names, gameConfig.displayMode,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        gameConfig.displayMode = which;
                        gameConfig.save(EmulatorActivity.this);
                        gameView.setDisplayMode(which);
                        rebuildMenuPanel();
                        Toast.makeText(EmulatorActivity.this,
                                AppText.Glue.DISPLAY_PREFIX + names[which], Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void showResolutionDialog() {
        ResolutionDialog.show(this, gameConfig.screenWidth, gameConfig.screenHeight,
                new ResolutionDialog.Listener() {
                    @Override
                    public void onResolutionSelected(int width, int height) {
                        applyResolution(width, height);
                    }
                });
    }

    private void applyResolution(int width, int height) {
        if (width == gameConfig.screenWidth && height == gameConfig.screenHeight) {
            Toast.makeText(this, AppText.Config.CURRENT_RESOLUTION, Toast.LENGTH_SHORT).show();
            return;
        }
        gameConfig.screenWidth = width;
        gameConfig.screenHeight = height;
        gameConfig.save(this);
        rebuildMenuPanel();
        new AppDialog.Builder(this)
                .title(AppText.Config.RESOLUTION_SAVED2)
                .message(AppText.Config.CONFIG_UPDATED
                        + AppSettings.resolutionName(width, height)
                        + "。\n\nMRP 原生内核需要重新启动当前游戏才能完整生效，现在重启吗？")
                .negative(AppText.LATER, null)
                .positive(AppText.RESTART_NOW, new Runnable() {
                    @Override
                    public void run() {
                        exitEmulator(true);
                    }
                })
                .show();
    }

    private void showOrientationDialog() {
        final int[] values = {
                AppSettings.ORIENTATION_PORTRAIT,
                AppSettings.ORIENTATION_LANDSCAPE,
                AppSettings.ORIENTATION_AUTO
        };
        final String[] names = {AppText.Options.PORTRAIT, AppText.Options.LANDSCAPE, AppText.Options.AUTO_ROTATE};
        int checked = 0;
        int current = gameConfig.orientation;
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                checked = i;
            }
        }
        AppDialog.showChoice(this, AppText.Config.SCREEN_ORIENTATION, names, checked, new AppDialog.OnChoice() {
            @Override
            public void onChoice(int which) {
                gameConfig.orientation = values[which];
                gameConfig.save(EmulatorActivity.this);
                applyOrientation();
                rebuildMenuPanel();
                Toast.makeText(EmulatorActivity.this,
                        AppText.Glue.ORIENTATION_PREFIX + names[which], Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showKeypadDialog() {
        KeypadSettingsDialog.show(this, new KeypadSettingsDialog.Listener() {
            @Override
            public String modeLabel() {
                return KeypadView.modeLabel(EmulatorActivity.this, keypadView.getMode());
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
                showKeypadModeDialog();
            }

            @Override
            public void editLayout() {
                startKeypadEdit();
            }

            @Override
            public void chooseScale() {
                showKeypadScaleDialog();
            }

            @Override
            public void chooseOpacity() {
                showOpacityDialog();
            }

            @Override
            public void saveLayout() {
                keypadView.saveLayout();
                Toast.makeText(EmulatorActivity.this,
                        AppText.Keypad.SAVE_SUCCESS, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void resetLayout() {
                confirmResetLayout();
            }
        });
    }

    private void showKeypadModeDialog() {
        KeypadLayoutDialog.show(this, new KeypadLayoutDialog.Listener() {
            @Override
            public void onLayoutChanged(int mode) {
                if (keypadEditing) {
                    finishKeypadEdit();
                }
                keypadView.setMode(mode);
                if (mode == KeypadView.MODE_CUSTOM) {
                    keypadView.refreshCustomProfile();
                }
                gameConfig.keypadMode = mode;
                gameConfig.save(EmulatorActivity.this);
                rebuildMenuPanel();
            }
        }, keypadView.getMode());
    }

    private void showKeypadScaleDialog() {
        AppDialog.showSlider(this, AppText.Keypad.SCALE_TITLE,
                AppText.Options.SCALE_WHOLE_LAYOUT, 50, 180, 5,
                keypadView.getCustomScale(), "%", false,
                AppText.GameMenu.HINT, null,
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        if (keypadView.getMode() != KeypadView.MODE_CUSTOM) {
                            keypadView.setMode(KeypadView.MODE_CUSTOM);
                        }
                        keypadView.setCustomScale(value);
                    }
                },
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        gameConfig.keypadMode = keypadView.getMode();
                        gameConfig.keypadScaleCustom = keypadView.getCustomScale();
                        gameConfig.save(EmulatorActivity.this);
                        rebuildMenuPanel();
                    }
                }, null);
    }

    private void showOpacityDialog() {
        AppDialog.showSlider(this, AppText.KEYPAD_OPACITY, AppText.Config.TRANSPARENCY_HINT2,
                20, 255, 1, keypadView.getOpacity(), "%", true,
                AppText.Config.PREVIEW_HINT, null,
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        keypadView.setOpacity(value);
                        if (editOpacityBar != null) {
                            editOpacityBar.setProgress(keypadView.getOpacity());
                        }
                    }
                },
                new AppDialog.OnValue() {
                    @Override
                    public void onValue(int value) {
                        gameConfig.keypadOpacity = keypadView.getOpacity();
                        gameConfig.save(EmulatorActivity.this);
                    }
                }, null);
    }

    private void showSingleKeyScaleDialog(final int code, String label, int scalePercent) {
        KeypadSettingsDialog.showSingleKey(this, keypadView, code, label, scalePercent);
    }

    private void showSpeedDialog() {
        SpeedDialog.show(this, gameConfig.speedPercent, new SpeedDialog.Listener() {
            @Override
            public void onSpeedSelected(int percent) {
                gameConfig.speedPercent = percent;
                gameConfig.save(EmulatorActivity.this);
                nativeSetSpeed(percent);
                rebuildMenuPanel();
                Toast.makeText(EmulatorActivity.this,
                        AppText.Glue.SPEED_PREFIX + AppSettings.speedLabel(percent),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void toggleSound() {
        boolean enabled = !gameConfig.soundEnabled;
        gameConfig.soundEnabled = enabled;
        gameConfig.save(this);
        SoundPlayer player = soundPlayer;
        if (player != null) {
            player.setMuted(!enabled);
        }
        rebuildMenuPanel();
        Toast.makeText(this, enabled ? AppText.GameMenu.SOUND_ON : AppText.GameMenu.SOUND_OFF,
                Toast.LENGTH_SHORT).show();
    }

    private void toggleFps() {
        boolean enabled = !gameConfig.showFps;
        gameConfig.showFps = enabled;
        gameConfig.save(this);
        gameView.setShowFps(enabled);
        rebuildMenuPanel();
        Toast.makeText(this, enabled ? AppText.GameMenu.FPS_ON : AppText.GameMenu.FPS_OFF,
                Toast.LENGTH_SHORT).show();
    }

    private void startKeypadEdit() {
        if (keypadView.getMode() != KeypadView.MODE_CUSTOM) {
            keypadView.setMode(KeypadView.MODE_CUSTOM);
            gameConfig.keypadMode = KeypadView.MODE_CUSTOM;
            gameConfig.save(this);
        }
        // The menu overlay sits above the keypad, so it must be hidden before
        // the user can drag any key.
        hideMenuPanel();
        keypadEditing = true;
        keypadView.setEditMode(true);
        keypadView.beginEditSession();
        applyGameBottomInset(keypadView.getReservedHeight());
        setOverlayButtonsVisible(false);
        if (overlayAutoHide != null) {
            overlayAutoHide.cancel();
        }
        editBar.setVisibility(View.VISIBLE);
        deleteZone.setVisibility(View.VISIBLE);
        editOpacityBar.setProgress(keypadView.getOpacity());
        Toast.makeText(this, AppText.Keypad.DRAG_HINT,
                Toast.LENGTH_LONG).show();
    }

    private void finishKeypadEdit() {
        if (!keypadEditing) {
            return;
        }
        keypadEditing = false;
        keypadView.setEditMode(false);
        keypadView.applyEditSession();
        gameConfig.keypadMode = keypadView.getMode();
        gameConfig.keypadScaleCustom = keypadView.getCustomScale();
        gameConfig.save(this);
        applyGameBottomInset(keypadView.getReservedHeight());
        setOverlayButtonsVisible(true);
        if (overlayAutoHide != null) {
            overlayAutoHide.show();
        }
        editBar.setVisibility(View.GONE);
        deleteZone.setVisibility(View.GONE);
        Toast.makeText(this, AppText.Keypad.SAVE_SUCCESS2, Toast.LENGTH_SHORT).show();
    }

    private void confirmResetLayout() {
        AppDialog.showConfirm(this, AppText.Options.RESET_KEYPAD_LAYOUT,
                AppText.Keypad.RESET_CONFIRM, AppText.RESET,
                new Runnable() {
                    @Override
                    public void run() {
                        keypadView.resetModeLayout();
                        if (editOpacityBar != null) {
                            editOpacityBar.setProgress(keypadView.getOpacity());
                        }
                        Toast.makeText(EmulatorActivity.this, AppText.Keypad.RESET_SUCCESS,
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmRestart() {
        AppDialog.showConfirm(this, AppText.GameMenu.RESTART,
                AppText.Config.RESTART_GAME_CONFIRM, AppText.GameMenu.RESTART,
                new Runnable() {
                    @Override
                    public void run() {
                        exitEmulator(true);
                    }
                });
    }

    private void confirmExit() {
        if (!AppSettings.isConfirmExit(this)) {
            exitEmulator(false);
            return;
        }
        AppDialog.showConfirm(this, AppText.GameMenu.EXIT,
                AppText.Config.EXIT_GAME_CONFIRM, AppText.EXIT,
                new Runnable() {
                    @Override
                    public void run() {
                        exitEmulator(false);
                    }
                });
    }

    private void takeScreenshot() {
        hideMenuPanel();
        try {
            Bitmap bitmap = gameView.captureView();
            File base = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (base == null) {
                base = getFilesDir();
            }
            File dir = new File(base, "screenshots");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException(AppText.GameMenu.SCREENSHOT_DIR_FAILED);
            }
            String name = "mrpbox_"
                    + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date())
                    + ".png";
            File file = new File(dir, name);
            FileOutputStream out = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            bitmap.recycle();
            Toast.makeText(this, AppText.GameMenu.SCREENSHOT_SAVED + file.getAbsolutePath(),
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            AppErrors.report(this, AppText.GameMenu.SCREENSHOT_FAILED, e);
        }
    }

    // Dialog handling ------------------------------------------------------
    private void showDialogInternal(String title, String text, int type) {
        if (isFinishing()) {
            return;
        }
        if (AppText.GAME_RUNTIME_ERROR.equals(title)) {
            Dialog errorDialog = ErrorDialog.showText(this, title,
                    ErrorDialog.describe(this, null) + "\n\n" + text);
            if (errorDialog != null) {
                errorDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
                    @Override
                    public void onDismiss(DialogInterface d) {
                        nativeDialogResult(0, null);
                    }
                });
            }
            return;
        }
        if (dialog != null && type == -1 && dialogTextView != null) {
            dialog.setTitle(title);
            dialogTextView.setText(text);
            return;
        }
        hideDialogInternal();

        dialogTextView = new TextView(this);
        dialogTextView.setText(text);
        dialogTextView.setTextSize(16);
        dialogTextView.setTextColor(0xFF222222);
        dialogTextView.setPadding(dp(18), dp(8), dp(18), dp(8));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(dialogTextView);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(scroll)
                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                    @Override
                    public void onCancel(DialogInterface d) {
                        dialog = null;
                        dialogTextView = null;
                        nativeDialogResult(1, null);
                    }
                });

        if (type == 0 || type == 1 || type == -1) {
            builder.setPositiveButton(AppText.OK, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    dialog = null;
                    dialogTextView = null;
                    nativeDialogResult(0, null);
                }
            });
        }
        if (type == 1) {
            builder.setNegativeButton(AppText.CANCEL, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    dialog = null;
                    dialogTextView = null;
                    nativeDialogResult(1, null);
                }
            });
        } else if (type == 2) {
            builder.setNegativeButton(AppText.BACK, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    dialog = null;
                    dialogTextView = null;
                    nativeDialogResult(1, null);
                }
            });
        }

        dialog = builder.create();
        dialog.show();
    }

    private void showEditInternal(String title, String text, int type, int maxSize) {
        if (isFinishing()) {
            return;
        }
        hideDialogInternal();

        final EditText editText = new EditText(this);
        editText.setText(text);
        editText.setTextSize(16);
        editText.setSelection(editText.getText().length());
        if (maxSize > 0) {
            editText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxSize)});
        }
        if (type == 1) {
            editText.setInputType(InputType.TYPE_CLASS_NUMBER);
        } else if (type == 2) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            editText.setMinLines(3);
            editText.setGravity(Gravity.TOP | Gravity.START);
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(8), dp(20), 0);
        container.addView(editText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(container)
                .setPositiveButton(AppText.OK, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        String value = editText.getText().toString();
                        dialog = null;
                        dialogTextView = null;
                        nativeDialogResult(0, value);
                    }
                })
                .setNegativeButton(AppText.CANCEL, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        dialog = null;
                        dialogTextView = null;
                        nativeDialogResult(1, null);
                    }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                    @Override
                    public void onCancel(DialogInterface d) {
                        dialog = null;
                        dialogTextView = null;
                        nativeDialogResult(1, null);
                    }
                });

        dialog = builder.create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
        editText.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }

    private void hideDialogInternal() {
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
        }
        dialogTextView = null;
    }
}
