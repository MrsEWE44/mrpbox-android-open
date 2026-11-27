package com.mrpbox.emulator;

import android.Manifest;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.system.Os;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import ru.playsoftware.j2meloader.applist.AppListModel;
import ru.playsoftware.j2meloader.appsdb.AppRepository;
import ru.woesss.j2me.installer.JarImportBridge;
import ru.woesss.j2me.jar.Descriptor;

import java.io.File;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class MainActivity extends AppCompatActivity {
    public static final String ACTION_IMPORT_FILES = "com.mrpbox.emulator.action.IMPORT_FILES";
    public static final String ACTION_IMPORT_JAR = "com.mrpbox.emulator.action.IMPORT_JAR";
    public static final String ACTION_IMPORT_FOLDER = "com.mrpbox.emulator.action.IMPORT_FOLDER";
    public static final String ACTION_DIRECT_RUN = "com.mrpbox.emulator.action.DIRECT_RUN";
    public static final String ACTION_BACKUP = "com.mrpbox.emulator.action.BACKUP";
    public static final String ACTION_RESTORE = "com.mrpbox.emulator.action.RESTORE";
    public static final String ACTION_RUN_MRP = "com.mrpbox.emulator.action.RUN_MRP";
    public static final String ACTION_IMPORT_SIS = "com.mrpbox.emulator.action.IMPORT_SIS";
    public static final String ACTION_RUN_SYMBIAN = "com.mrpbox.emulator.action.RUN_SYMBIAN";
    public static final String EXTRA_SYMBIAN_UID = "com.mrpbox.emulator.EXTRA_SYMBIAN_UID";
    public static final String EXTRA_SYMBIAN_NAME = "com.mrpbox.emulator.EXTRA_SYMBIAN_NAME";
    public static final String EXTRA_RUN_PATH = "com.mrpbox.emulator.EXTRA_RUN_PATH";

    private static final int REQ_IMPORT_FILES = 100;
    private static final int REQ_IMPORT_TREE = 101;
    private static final int REQ_DIRECT_TREE = 102;
    private static final int REQ_BACKUP_CREATE = 103;
    private static final int REQ_RESTORE_OPEN = 104;
    private static final int REQ_STORAGE_PERMISSION = 105;
    private static final int REQ_ALL_FILES_SETTINGS = 106;
    private static final int REQ_DIRECT_FILE = 107;
    private static final int REQ_IMPORT_JAR_FILES = 108;
    private static final int REQ_DATA_ROOT_PERMISSION = 109;
    private static final int REQ_IMPORT_SIS_FILES = 110;
    private static final int REQ_FIRMWARE_TREE = 111;
    private boolean pendingFileManager;

    private int BG;
    private int CARD;
    private int TEXT;
    private int SUB;
    private int MUTED;
    private int ACCENT;
    private int ACCENT_SOFT;
    private int DIVIDER;
    private boolean builtDarkTheme;

    private final List<MrpInfo> libraryEntries = new ArrayList<MrpInfo>();
    private final List<MrpInfo> historyEntries = new ArrayList<MrpInfo>();
    private final List<MrpInfo> libraryVisible = new ArrayList<MrpInfo>();
    private final List<MrpInfo> historyVisible = new ArrayList<MrpInfo>();
    private final List<File> mrpFiles = new ArrayList<File>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private ListView libraryList;
    private ListView historyList;
    private GameAdapter libraryAdapter;
    private GameAdapter historyAdapter;
    private TextView libraryTab;
    private TextView historyTab;
    private View libraryIndicator;
    private View historyIndicator;
    private TextView summaryView;
    private View searchBar;
    private EditText searchInput;
    private ToolbarIconView searchButton;
    private View emptyView;
    private TextView emptyTitle;
    private TextView emptyHint;
    private TextView emptyButton;
    private int currentTab = 0;
    private int refreshGeneration = 0;
    private String searchQuery = "";
    private boolean firstResume = true;
    private ProgressDialog progress;
    private String lastMessage;
    /** SIS/SISX files waiting for the Symbian firmware to be installed. */
    private final List<File> pendingSisFiles = new ArrayList<File>();
    private final List<String> pendingSisNames = new ArrayList<String>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyThemeColors();
        AssetInstaller.install(this);
        ru.playsoftware.j2meloader.config.Config.setGameActivityClass(
                J2meGameActivity.class.getName());
        DataRoots.apply(this);
        setupBars();
        buildUi();
        currentTab = AppSettings.getLastTab(this);
        selectTab(currentTab);
        handleIntentAction();
        ensureDataRootAccess();
        refreshLibrary();
        resumePendingSis();
        syncSymbianIfNeeded();
        pruneSymbianIfInitialized();
        requestLegacyStoragePermission();
    }

    /**
     * Drops Symbian library entries whose package was uninstalled by a guest
     * program while the core was running.  Does nothing until the native core
     * has been started, so plain MRP / J2ME users never pay for it.
     */
    private void pruneSymbianIfInitialized() {
        if (!SymbianManager.isInitialized()) {
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                SymbianManager.pruneUninstalledApps(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!isFinishing()) {
                            refreshLibrary();
                        }
                    }
                });
            }
        }, "mrpbox-symbian-prune").start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (builtDarkTheme != AppTheme.isDark(this)) {
            recreate();
            return;
        }
        if (firstResume) {
            firstResume = false;
        } else {
            if (SymbianManager.isInitialized()) {
                pruneSymbianIfInitialized();
            } else {
                refreshLibrary();
            }
        }
    }

    @Override
    protected void onPause() {
        AppSettings.setLastTab(this, currentTab);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        refreshGeneration++;
        dismissProgress();
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntentAction();
        refreshLibrary();
    }

    private void applyThemeColors() {
        AppTheme.Palette palette = AppTheme.palette(this);
        builtDarkTheme = palette.dark;
        BG = palette.bg;
        CARD = palette.card;
        TEXT = palette.text;
        SUB = palette.sub;
        MUTED = palette.muted;
        ACCENT = palette.accent;
        ACCENT_SOFT = palette.accentSoft;
        DIVIDER = palette.divider;
    }

    private void setupBars() {
        AppTheme.applySystemBars(this);
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private boolean isSmallScreen() {
        return getResources().getConfiguration().screenWidthDp < 360;
    }

    // ------------------------------------------------------------------
    // UI construction
    // ------------------------------------------------------------------

    private void buildUi() {
        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        root.addView(buildHeader(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setBackgroundColor(BG);

        body.addView(buildSummaryRow(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
        searchBar = buildSearchBar();
        body.addView(searchBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(buildTabBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        FrameLayout listContainer = new FrameLayout(this);
        libraryList = buildList(false);
        historyList = buildList(true);
        listContainer.addView(libraryList, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        listContainer.addView(historyList, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        emptyView = buildEmptyView();
        listContainer.addView(emptyView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        body.addView(listContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(buildBottomBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    android.graphics.Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    v.setPadding(0, bars.top, 0, bars.bottom);
                    return insets;
                }
            });
        }
        setContentView(root);
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(CARD);
        header.setPadding(dp(16), 0, dp(10), 0);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_app);
        header.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(AppText.Main.APP_NAME);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        title.setTextColor(TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titles.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(AppText.Main.APP_TAGLINE);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        subtitle.setTextColor(SUB);
        titles.addView(subtitle);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMargins(dp(10), 0, dp(6), 0);
        header.addView(titles, titleLp);

        TextView menu = new TextView(this);
        menu.setText("⋮");
        menu.setTextSize(TypedValue.COMPLEX_UNIT_SP, 25);
        menu.setTextColor(ACCENT);
        menu.setGravity(Gravity.CENTER);
        menu.setContentDescription(AppText.Main.MENU);
        menu.setBackground(UiKit.rounded(this, ACCENT_SOFT, AppDimens.RADIUS_M));        menu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showOverflowMenu(v);
            }
        });
        header.addView(menu, new LinearLayout.LayoutParams(dp(44), dp(44)));

        View line = new View(this);
        line.setBackgroundColor(DIVIDER);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(CARD);
        wrapper.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        wrapper.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1));
        return wrapper;
    }

    private View buildSummaryRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), 0, dp(10), 0);
        row.setBackgroundColor(BG);

        summaryView = new TextView(this);
        summaryView.setText(AppText.Options.SCANNING_GAMES);
        summaryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        summaryView.setTextColor(SUB);
        summaryView.setSingleLine(true);
        summaryView.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(summaryView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        searchButton = new ToolbarIconView(this, ToolbarIconView.ICON_SEARCH);
        searchButton.setContentDescription(AppText.Main.SEARCH_GAME);
        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleSearch();
            }
        });
        row.addView(searchButton, iconButtonParams());

        ToolbarIconView sortButton =
                new ToolbarIconView(this, ToolbarIconView.ICON_SORT);
        sortButton.setContentDescription(AppText.Main.SORT_TITLE);
        sortButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chooseSortFromHome();
            }
        });
        row.addView(sortButton, iconButtonParams());

        ToolbarIconView refreshButton =
                new ToolbarIconView(this, ToolbarIconView.ICON_REFRESH);
        refreshButton.setContentDescription(AppText.Main.REFRESH_LIBRARY);
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshLibrary();
                Toast.makeText(MainActivity.this, AppText.Main.REFRESHING_LIBRARY,
                        Toast.LENGTH_SHORT).show();
            }
        });
        row.addView(refreshButton, iconButtonParams());
        return row;
    }

    private LinearLayout.LayoutParams iconButtonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
        lp.setMargins(dp(2), 0, dp(2), 0);
        return lp;
    }

    private View buildSearchBar() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        wrap.setGravity(Gravity.CENTER_VERTICAL);
        wrap.setPadding(dp(16), dp(3), dp(6), dp(5));
        wrap.setBackgroundColor(BG);
        wrap.setVisibility(View.GONE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(10), 0, dp(4), 0);
        box.setBackground(UiKit.roundedStroke(this, CARD,
                AppDimens.RADIUS_S, 0xFFE2E8F0));

        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        searchInput.setTextColor(TEXT);
        searchInput.setHintTextColor(MUTED);
        searchInput.setHint(AppText.Main.SEARCH_HINT);
        searchInput.setBackground(null);
        searchInput.setPadding(0, 0, 0, 0);
        searchInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        searchInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                rebuildVisibleEntries();
                notifyListsChanged();
                updateCounts();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
        box.addView(searchInput, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView clear = new TextView(this);
        clear.setText("×");
        clear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        clear.setTextColor(SUB);
        clear.setGravity(Gravity.CENTER);
        clear.setContentDescription(AppText.Main.CLEAR_SEARCH);
        clear.setPadding(dp(8), 0, dp(8), 0);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                searchInput.setText("");
            }
        });
        box.addView(clear, new LinearLayout.LayoutParams(dp(36), dp(36)));

        wrap.addView(box, new LinearLayout.LayoutParams(
                0, dp(38), 1f));
        return wrap;
    }

    private void toggleSearch() {
        if (searchBar == null) {
            return;
        }
        boolean show = searchBar.getVisibility() != View.VISIBLE;
        searchBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (searchButton != null) {
            searchButton.setActive(show);
        }
        if (show) {
            searchInput.requestFocus();
            searchInput.post(new Runnable() {
                @Override
                public void run() {
                    android.view.inputmethod.InputMethodManager imm =
                            (android.view.inputmethod.InputMethodManager)
                                    getSystemService(INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.showSoftInput(searchInput,
                                android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                    }
                }
            });
        } else {
            if (searchQuery.length() > 0) {
                searchInput.setText("");
            }
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager)
                            getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
            }
        }
    }

    private void chooseSortFromHome() {
        String[] names = {AppText.Main.GAME_NAME, AppText.Main.RECENT, AppText.Main.FILE_SIZE};
        AppDialog.showChoice(this, AppText.Main.SORT_TITLE, names, AppSettings.getSortMode(this),
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        AppSettings.setSortMode(MainActivity.this, which);
                        rebuildVisibleEntries();
                        notifyListsChanged();
                        updateCounts();
                        refreshLibrary();
                    }
                });
    }

    private View buildTabBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(CARD);
        bar.setPadding(dp(8), 0, dp(8), 0);

        libraryTab = new TextView(this);
        libraryTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        libraryTab.setGravity(Gravity.CENTER);
        libraryTab.setText(AppText.Main.GAME_LIBRARY);
        libraryTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(0);
            }
        });

        historyTab = new TextView(this);
        historyTab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        historyTab.setGravity(Gravity.CENTER);
        historyTab.setText(AppText.Main.HISTORY);
        historyTab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(1);
            }
        });

        libraryIndicator = makeIndicator();
        historyIndicator = makeIndicator();

        bar.addView(makeTab(libraryTab, libraryIndicator), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        bar.addView(makeTab(historyTab, historyIndicator), new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        View line = new View(this);
        line.setBackgroundColor(DIVIDER);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(CARD);
        wrapper.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        wrapper.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1));
        return wrapper;
    }

    private View makeTab(TextView tab, View indicator) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.addView(tab, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout.LayoutParams indicatorLp = new LinearLayout.LayoutParams(
                dp(28), dp(3));
        indicatorLp.gravity = Gravity.CENTER_HORIZONTAL;
        indicatorLp.bottomMargin = dp(6);
        box.addView(indicator, indicatorLp);
        return box;
    }

    private View makeIndicator() {
        View view = new View(this);
        view.setBackground(UiKit.rounded(this, ACCENT, 2));
        view.setVisibility(View.INVISIBLE);
        return view;
    }

    private ListView buildList(final boolean history) {
        ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(BG);
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setPadding(0, dp(4), 0, dp(10));
        list.setClipToPadding(false);
        GameAdapter adapter = new GameAdapter(history);
        list.setAdapter(adapter);
        if (history) {
            historyAdapter = adapter;
            list.setVisibility(View.GONE);
        } else {
            libraryAdapter = adapter;
        }
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                List<MrpInfo> data = history ? historyVisible : libraryVisible;
                if (position < 0 || position >= data.size()) {
                    return;
                }
                MrpInfo info = data.get(position);
                launchFromEntry(info);
            }
        });
        list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view,
                                           int position, long id) {
                List<MrpInfo> data = history ? historyVisible : libraryVisible;
                if (position < 0 || position >= data.size()) {
                    return true;
                }
                showItemActions(data.get(position), history);
                return true;
            }
        });
        return list;
    }

    private View buildEmptyView() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(32), 0, dp(32), dp(40));
        box.setBackgroundColor(BG);
        box.setVisibility(View.GONE);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_app);
        box.addView(icon, new LinearLayout.LayoutParams(dp(84), dp(84)));

        emptyTitle = new TextView(this);
        emptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        emptyTitle.setTextColor(TEXT);
        emptyTitle.setTypeface(Typeface.DEFAULT_BOLD);
        emptyTitle.setGravity(Gravity.CENTER);
        emptyTitle.setPadding(0, dp(14), 0, 0);
        box.addView(emptyTitle);

        emptyHint = new TextView(this);
        emptyHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        emptyHint.setTextColor(SUB);
        emptyHint.setGravity(Gravity.CENTER);
        emptyHint.setPadding(0, dp(6), 0, dp(16));
        emptyHint.setLineSpacing(dp(2), 1f);
        box.addView(emptyHint);

        emptyButton = new TextView(this);
        emptyButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        emptyButton.setTextColor(Color.WHITE);
        emptyButton.setTypeface(Typeface.DEFAULT_BOLD);
        emptyButton.setGravity(Gravity.CENTER);
        emptyButton.setPadding(dp(24), 0, dp(24), 0);
        emptyButton.setBackground(UiKit.rounded(this, ACCENT, 22));
        emptyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (searchQuery.trim().length() > 0) {
                    if (searchInput != null) {
                        searchInput.setText("");
                    }
                } else if (currentTab == 0) {
                    importMrpFiles();
                } else {
                    selectTab(0);
                }
            }
        });
        box.addView(emptyButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        return box;
    }

    private View buildBottomBar() {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(CARD);

        View line = new View(this);
        line.setBackgroundColor(DIVIDER);
        wrapper.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 1));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(8), dp(7), dp(8), dp(7));

        TextView importBtn = makeBottomButton(AppText.Options.IMPORT_GAME_ACTION, true);
        importBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showImportChooser();
            }
        });
        bar.addView(importBtn, bottomButtonParams());

        TextView directBtn = makeBottomButton(AppText.Options.DIRECT_RUN_ACTION, false);
        directBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                directRunFile();
            }
        });
        bar.addView(directBtn, bottomButtonParams());

        TextView filesBtn = makeBottomButton(AppText.IMPORT_RESOURCE, false);
        filesBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (hasDirectStorageAccess()) {
                    startActivity(new Intent(MainActivity.this, FileManagerActivity.class));
                } else {
                    pendingFileManager = true;
                    requestDirectStorageAccess();
                }
            }
        });
        bar.addView(filesBtn, bottomButtonParams());

        // Keep the label text-only: the gear glyph is missing on Android 5.1
        // and would render as a tofu box there.
        TextView settingsBtn = makeBottomButton(AppText.SETTINGS, false);
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        bar.addView(settingsBtn, bottomButtonParams());

        wrapper.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrapper;
    }

    private TextView makeBottomButton(String text, boolean primary) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, isSmallScreen() ? 12 : 13);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setClickable(true);
        button.setBackground(UiKit.rounded(this, primary ? ACCENT : ACCENT_SOFT,
                AppDimens.RADIUS_M));
        button.setTextColor(primary ? Color.WHITE : 0xFF1D4ED8);
        return button;
    }

    private LinearLayout.LayoutParams bottomButtonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, dp(46), 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        return lp;
    }

    // ------------------------------------------------------------------
    // Tabs / list state
    // ------------------------------------------------------------------

    private void selectTab(int tab) {
        currentTab = tab == 1 ? 1 : 0;
        if (libraryTab == null) {
            return;
        }
        libraryTab.setTextColor(currentTab == 0 ? ACCENT : SUB);
        historyTab.setTextColor(currentTab == 1 ? ACCENT : SUB);
        libraryTab.setTypeface(currentTab == 0 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        historyTab.setTypeface(currentTab == 1 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        libraryIndicator.setVisibility(currentTab == 0 ? View.VISIBLE : View.INVISIBLE);
        historyIndicator.setVisibility(currentTab == 1 ? View.VISIBLE : View.INVISIBLE);
        libraryList.setVisibility(currentTab == 0 ? View.VISIBLE : View.GONE);
        historyList.setVisibility(currentTab == 1 ? View.VISIBLE : View.GONE);
        updateEmptyState();
    }

    private void updateEmptyState() {
        if (emptyView == null) {
            return;
        }
        boolean empty = currentTab == 0 ? libraryVisible.isEmpty() : historyVisible.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (!empty) {
            return;
        }
        if (searchQuery.trim().length() > 0) {
            emptyTitle.setText(AppText.Main.NO_MATCH);
            emptyHint.setText(AppText.Main.NO_MATCH_HINT);
            emptyButton.setText(AppText.Main.CLEAR_SEARCH);
            return;
        }
        if (currentTab == 0) {
            emptyTitle.setText(AppText.Main.EMPTY_LIBRARY);
            emptyHint.setText(AppText.Main.EMPTY_LIBRARY_HINT);
            emptyButton.setText(AppText.IMPORT_GAME);
        } else {
            emptyTitle.setText(AppText.Main.NO_HISTORY);
            emptyHint.setText(AppText.Main.NO_HISTORY_HINT);
            emptyButton.setText(AppText.Main.GO_LIBRARY);
        }
    }

    private void updateCounts() {
        if (summaryView == null) {
            return;
        }
        if (searchQuery.trim().length() > 0) {
            summaryView.setText(AppText.Main.LIBRARY_RESULT_PREFIX + (libraryVisible.size() + historyVisible.size())
                    + AppText.Main.LIBRARY_RESULT_SUFFIX + AppSettings.sortName(AppSettings.getSortMode(this)) + AppText.SORT);
        } else {
            summaryView.setText(AppText.Main.LIBRARY_TOTAL_PREFIX + libraryEntries.size() + AppText.Main.LIBRARY_SORT_SUFFIX
                    + AppSettings.sortName(AppSettings.getSortMode(this)) + AppText.SORT);
        }
        if (libraryTab != null) {
            libraryTab.setText(AppText.Main.LIBRARY_TAB_SUFFIX + libraryVisible.size());
        }
        if (historyTab != null) {
            historyTab.setText(AppText.Main.HISTORY_TAB_SUFFIX + historyVisible.size());
        }
        updateEmptyState();
    }

    private void rebuildVisibleEntries() {
        String query = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.ROOT);
        libraryVisible.clear();
        for (MrpInfo info : libraryEntries) {
            if (matchesQuery(info, query)) {
                libraryVisible.add(info);
            }
        }
        historyVisible.clear();
        for (MrpInfo info : historyEntries) {
            if (matchesQuery(info, query)) {
                historyVisible.add(info);
            }
        }
    }

    private boolean matchesQuery(MrpInfo info, String query) {
        if (query == null || query.length() == 0) {
            return true;
        }
        return containsIgnoreCase(info.displayName(), query)
                || containsIgnoreCase(info.name, query)
                || containsIgnoreCase(info.fileName, query)
                || containsIgnoreCase(info.sourceName, query)
                || containsIgnoreCase(info.headerName, query);
    }

    private static boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private void notifyListsChanged() {
        if (libraryAdapter != null) {
            libraryAdapter.notifyDataSetChanged();
        }
        if (historyAdapter != null) {
            historyAdapter.notifyDataSetChanged();
        }
    }

    // ------------------------------------------------------------------
    // Loading / parsing
    // ------------------------------------------------------------------

    private void refreshLibrary() {
        final int generation = ++refreshGeneration;
        final int sortMode = AppSettings.getSortMode(this);
        if (summaryView != null && libraryEntries.isEmpty() && historyEntries.isEmpty()) {
            summaryView.setText(AppText.Options.SCANNING_GAMES);
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<File> files = new ArrayList<File>();
                addMrpsFrom(externalMrpDir(), files);
                addMrpsFrom(internalMrpDir(), files);

                final List<MrpInfo> parsed = new ArrayList<MrpInfo>();
                final Map<String, MrpInfo> byPath = new HashMap<String, MrpInfo>();
                for (File file : files) {
                    MrpInfo info = MrpInfoReader.read(file);
                    applyConfigSummary(info);
                    GameIconStore.resolveMrpIcon(MainActivity.this, info);
                    parsed.add(info);
                    byPath.put(info.path, info);
                }
                addJarApps(parsed, byPath);
                for (MrpInfo symbian : SymbianStore.load(MainActivity.this)) {
                    if (!byPath.containsKey(symbian.path)) {
                        parsed.add(symbian);
                        byPath.put(symbian.path, symbian);
                    }
                }

                final List<MrpInfo> history = HistoryStore.load(MainActivity.this);
                for (java.util.Iterator<MrpInfo> iterator = history.iterator();
                        iterator.hasNext(); ) {
                    MrpInfo item = iterator.next();
                    if (!isSupportedGamePath(item.path)
                            || !isValidHistoryEntry(item.path)) {
                        iterator.remove();
                        HistoryStore.remove(MainActivity.this, item.path);
                    }
                }
                for (MrpInfo item : history) {
                    MrpInfo current = byPath.get(item.path);
                    if (current == null && item.available) {
                        if (isJarPath(item.path)) {
                            item.available = false;
                        } else {
                            // A game started directly from another folder is not in
                            // the library, but its header can still be parsed so the
                            // history screen shows the same rich metadata.
                            current = MrpInfoReader.read(new File(item.path));
                            GameIconStore.resolveMrpIcon(MainActivity.this, current);
                        }
                    }
                    if (current != null) {
                        item.fileName = current.fileName;
                        item.sourceName = current.sourceName;
                        item.name = current.name;
                        item.headerName = current.headerName;
                        item.vendor = current.vendor;
                        item.author = current.author;
                        item.detail = current.detail;
                        item.appId = current.appId;
                        item.version = current.version;
                        item.screenWidth = current.screenWidth;
                        item.screenHeight = current.screenHeight;
                        item.size = current.size;
                        item.modified = current.modified;
                        item.valid = current.valid;
                        item.available = current.available;
                        item.j2me = current.j2me;
                        item.iconPath = current.iconPath;
                    } else {
                        item.available = false;
                    }
                    if (item.available) {
                        applyConfigSummary(item);
                    }
                }

                final Map<String, MrpInfo> historyByPath = new HashMap<String, MrpInfo>();
                for (MrpInfo item : history) {
                    historyByPath.put(item.path, item);
                }

                final Collator collator = Collator.getInstance(Locale.CHINA);
                Collections.sort(parsed, new Comparator<MrpInfo>() {
                    @Override
                    public int compare(MrpInfo a, MrpInfo b) {
                        if (sortMode == AppSettings.SORT_SIZE) {
                            if (a.size != b.size) {
                                return a.size > b.size ? -1 : 1;
                            }
                        } else if (sortMode == AppSettings.SORT_RECENT) {
                            MrpInfo ha = historyByPath.get(a.path);
                            MrpInfo hb = historyByPath.get(b.path);
                            long ta = ha == null ? 0L : ha.lastPlayed;
                            long tb = hb == null ? 0L : hb.lastPlayed;
                            if (ta != tb) {
                                return ta > tb ? -1 : 1;
                            }
                        }
                        int c = collator.compare(a.displayName(), b.displayName());
                        return c != 0 ? c : a.fileName.compareToIgnoreCase(b.fileName);
                    }
                });

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (generation != refreshGeneration || isFinishing()) {
                            return;
                        }
                        libraryEntries.clear();
                        libraryEntries.addAll(parsed);
                        historyEntries.clear();
                        historyEntries.addAll(history);
                        mrpFiles.clear();
                        mrpFiles.addAll(files);
                        rebuildVisibleEntries();
                        notifyListsChanged();
                        updateCounts();
                        selectTab(currentTab);
                    }
                });
            }
        }, "mrpbox-library-scan").start();
    }

    private void applyConfigSummary(MrpInfo info) {
        if (info == null || info.path == null || info.path.length() == 0 || info.j2me) {
            return;
        }
        GameConfig config = GameConfigStore.load(this, info.path);
        info.hasGameConfig = config.configExists;
        info.configWidth = config.screenWidth;
        info.configHeight = config.screenHeight;
        info.configOrientation = config.orientation;
        info.configSpeed = config.speedPercent;
        info.configKeypadMode = config.keypadMode;
    }

    private void addJarApps(List<MrpInfo> out, Map<String, MrpInfo> byPath) {
        File dir = new File(ru.playsoftware.j2meloader.config.Config.getAppDir());
        if (!dir.exists()) {
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File app : children) {
            if (!app.isDirectory()) {
                continue;
            }
            File manifestFile = new File(app,
                    ru.playsoftware.j2meloader.config.Config.MIDLET_MANIFEST_FILE);
            if (!manifestFile.isFile()) {
                continue;
            }
            try {
                ru.woesss.j2me.jar.Descriptor descriptor =
                        new ru.woesss.j2me.jar.Descriptor(manifestFile, false);
                MrpInfo info = new MrpInfo();
                info.j2me = true;
                info.valid = true;
                info.available = true;
                info.path = app.getAbsolutePath();
                info.fileName = app.getName() + ".jar";
                info.sourceName = readJarSourceName(app);
                info.name = descriptor.getName();
                info.vendor = descriptor.getVendor();
                info.version = 0;
                info.size = new File(app,
                        ru.playsoftware.j2meloader.config.Config.MIDLET_RES_FILE).length();
                info.modified = app.lastModified();
                GameIconStore.resolveJarIcon(info, app);
                out.add(info);
                byPath.put(info.path, info);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * History entries are validated by content as well as by extension, so a
     * JAR renamed to .mrp (or any other corrupt file) is hidden and removed.
     */
    private boolean isValidHistoryEntry(String path) {
        if (isJarPath(path)) {
            return true;
        }
        File file = new File(path);
        return file.isFile() && MrpInfoReader.read(file).valid;
    }

    /**
     * Only MRP files and converted J2ME app directories are valid history
     * entries. Anything else (a text file, an image, ...) is hidden.
     */
    private boolean isSupportedGamePath(String path) {
        if (path == null) {
            return false;
        }
        if (SymbianStore.isSymbianPath(path)) {
            return true;
        }
        if (isJarPath(path)) {
            return true;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.endsWith(".mrp");
    }

    private boolean isJarPath(String path) {
        if (path == null) {
            return false;
        }
        String root = new File(ru.playsoftware.j2meloader.config.Config.getAppDir())
                .getAbsolutePath();
        return path.startsWith(root + File.separator);
    }

    private void launchJarApp(MrpInfo info) {
        try {
            J2meDefaults.ensureConfig(new File(info.path));
            ru.playsoftware.j2meloader.config.Config.startApp(
                    this, info.displayName(), info.path, false);
        } catch (Throwable t) {
            Toast.makeText(this, AppText.Options.JAR_START_FAILED + t.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Starts an installed S60 app.  Booting the Symbian core and checking the
     * firmware can take a few seconds, so it happens off the UI thread.
     */
    private void launchSymbianApp(final MrpInfo info) {
        final long uid = info.symbianUid != 0L
                ? info.symbianUid : SymbianStore.uidFromPath(info.path);
        if (uid == 0L) {
            Toast.makeText(this, AppText.Symbian.INVALID_APP, Toast.LENGTH_LONG).show();
            return;
        }
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Symbian.STARTING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                if (!SymbianManager.isSupported()) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) {
                                return;
                            }
                            dialog.dismiss();
                            showSymbianError(AppText.Symbian.UNSUPPORTED_CPU);
                        }
                    });
                    return;
                }
                final int status = SymbianManager.ensureDevice(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        if (status == SymbianManager.DEVICE_FIRMWARE_INSTALLED) {
                            restartForSymbian(AppText.Symbian.FIRMWARE_RESTART);
                            return;
                        }
                        if (status != SymbianManager.DEVICE_READY) {
                            if (status == SymbianManager.DEVICE_NO_FIRMWARE) {
                                showFirmwareRequiredDialog();
                            } else {
                                showSymbianError(AppText.Symbian.ENGINE_FAILED
                                        + SymbianManager.lastError());
                            }
                            return;
                        }
                        if (!SymbianManager.isKnownApp(MainActivity.this, uid)) {
                            SymbianStore.remove(MainActivity.this, uid);
                            showSymbianError(AppText.Symbian.APP_MISSING);
                            refreshLibrary();
                            return;
                        }
                        try {
                            startActivity(SymbianManager.launchIntent(
                                    MainActivity.this, uid, info.displayName()));
                        } catch (Throwable t) {
                            showSymbianError(AppText.Symbian.LAUNCH_FAILED + t.getMessage());
                        }
                    }
                });
            }
        }, "mrpbox-symbian-launch").start();
    }

    private static boolean isValidJar(File file) {
        try (ZipFile zip = new ZipFile(file)) {
            ZipEntry entry = zip.getEntry("META-INF/MANIFEST.MF");
            if (entry == null) {
                return false;
            }
            // java.util.jar.Manifest rejects manifests that start with a UTF-8
            // byte order mark ("invalid header field name").  Several repacked
            // J2ME games ship such a manifest, so parse the text through the
            // same tolerant Descriptor implementation used by the installer.
            String text;
            try (InputStream in = zip.getInputStream(entry)) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
                text = out.toString("UTF-8");
            }
            Descriptor descriptor = new Descriptor(text, false);
            if (descriptor.getName() == null || descriptor.getName().trim().length() == 0) {
                return false;
            }
            String midlet = descriptor.getAttrs().get("MIDlet-1");
            return midlet != null && midlet.trim().length() > 0;
        } catch (Throwable e) {
            return false;
        }
    }

    private void addMrpsFrom(File dir, List<File> out) {
        if (dir == null) {
            return;
        }
        if (!dir.exists()) {
            dir.mkdirs();
        }
        for (File file : SafeFiles.list(dir).files) {
            if (file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".mrp")) {
                out.add(file);
            }
        }
    }

    private File externalMrpDir() {
        File ext = getExternalFilesDir(null);
        return new File(ext != null ? ext : getFilesDir(), "mrp");
    }

    private File internalMrpDir() {
        return new File(getFilesDir(), "mrp");
    }

    private String sourceLabel(File file) {
        if (file == null) {
            return "";
        }
        String path = file.getAbsolutePath();
        String ext = externalMrpDir().getAbsolutePath();
        return path.startsWith(ext) ? AppText.Main.EXTERNAL : AppText.Main.INTERNAL;
    }

    private String configSummary(MrpInfo info) {
        if (info == null || !info.hasGameConfig) {
            return AppText.Options.DEFAULT_PARAMS;
        }
        return AppText.Glue.PARAM_PREFIX + info.configWidth + "×" + info.configHeight
                + " · " + AppSettings.orientationName(info.configOrientation);
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return (bytes / 1024) + " KB";
        }
        return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
    }

    private static String formatDateTime(long millis) {
        if (millis <= 0) {
            return AppText.UNKNOWN;
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(new Date(millis));
    }

    private static String formatShortDate(long millis) {
        if (millis <= 0) {
            return AppText.UNKNOWN;
        }
        return new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                .format(new Date(millis));
    }

    private static String formatDuration(long millis) {
        if (millis < 60_000L) {
            return AppText.Main.LESS_THAN_MINUTE;
        }
        long minutes = millis / 60_000L;
        if (minutes < 60) {
            return minutes + AppText.Glue.MINUTE_SUFFIX;
        }
        long hours = minutes / 60;
        long rest = minutes % 60;
        return rest == 0 ? hours + AppText.Glue.HOUR_SUFFIX : hours + AppText.Glue.HOUR_SPACE_SUFFIX + rest + AppText.Glue.MINUTE_SUFFIX;
    }

    // ------------------------------------------------------------------
    // Adapter
    // ------------------------------------------------------------------

    private final class GameAdapter extends BaseAdapter {
        private final boolean history;

        GameAdapter(boolean history) {
            this.history = history;
        }

        private List<MrpInfo> data() {
            return history ? historyVisible : libraryVisible;
        }

        @Override
        public int getCount() {
            return data().size();
        }

        @Override
        public Object getItem(int position) {
            return data().get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            FrameLayout outer;
            ViewHolder holder;
            if (convertView == null) {
                outer = new FrameLayout(MainActivity.this);
                outer.setPadding(dp(10), dp(5), dp(10), dp(5));
                LinearLayout card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(dp(12), dp(10), dp(12), dp(10));
                card.setBackground(UiKit.roundedStroke(MainActivity.this, CARD,
                        AppDimens.RADIUS_L, 0xFFE9EDF2));
                card.setClipToOutline(true);
                outer.addView(card, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                holder = new ViewHolder();
                holder.card = card;
                holder.icon = new ImageView(MainActivity.this);
                card.addView(holder.icon, new LinearLayout.LayoutParams(dp(52), dp(52)));

                LinearLayout texts = new LinearLayout(MainActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                holder.name = new TextView(MainActivity.this);
                holder.name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                holder.name.setTextColor(TEXT);
                holder.name.setTypeface(Typeface.DEFAULT_BOLD);
                holder.name.setMaxLines(1);
                holder.name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout titleRow = new LinearLayout(MainActivity.this);
                titleRow.setOrientation(LinearLayout.HORIZONTAL);
                titleRow.setGravity(Gravity.CENTER_VERTICAL);
                titleRow.addView(holder.name, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                holder.badge = new TextView(MainActivity.this);
                holder.badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
                holder.badge.setTypeface(Typeface.DEFAULT_BOLD);
                holder.badge.setGravity(Gravity.CENTER);
                holder.badge.setPadding(dp(6), dp(1), dp(6), dp(1));
                LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                badgeLp.setMargins(dp(6), 0, 0, 0);
                titleRow.addView(holder.badge, badgeLp);
                texts.addView(titleRow);
                holder.meta = new TextView(MainActivity.this);
                holder.meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                holder.meta.setTextColor(SUB);
                holder.meta.setMaxLines(1);
                holder.meta.setEllipsize(android.text.TextUtils.TruncateAt.END);
                holder.meta.setPadding(0, dp(2), 0, 0);
                texts.addView(holder.meta);
                holder.extra = new TextView(MainActivity.this);
                holder.extra.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
                holder.extra.setTextColor(MUTED);
                holder.extra.setMaxLines(1);
                holder.extra.setEllipsize(android.text.TextUtils.TruncateAt.END);
                holder.extra.setPadding(0, dp(2), 0, 0);
                texts.addView(holder.extra);
                LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                textLp.setMargins(dp(12), 0, dp(8), 0);
                card.addView(texts, textLp);

                holder.action = new TextView(MainActivity.this);
                holder.action.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                holder.action.setGravity(Gravity.CENTER);
                holder.action.setTypeface(Typeface.DEFAULT_BOLD);
                card.addView(holder.action, new LinearLayout.LayoutParams(dp(34), dp(34)));

                outer.setTag(holder);
                convertView = outer;
            } else {
                holder = (ViewHolder) convertView.getTag();
            }

            MrpInfo info = data().get(position);
            AppTheme.Palette palette = AppTheme.palette(MainActivity.this);
            holder.name.setText(info.displayName());
            holder.name.setTextColor(info.available ? TEXT : palette.danger);

            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setCornerRadius(dp(4));
            if (info.symbian) {
                holder.badge.setText("S60");
                if (palette.dark) {
                    holder.badge.setTextColor(0xFF9BE7C4);
                    badgeBg.setColor(0xFF173F35);
                } else {
                    holder.badge.setTextColor(0xFF047857);
                    badgeBg.setColor(0xFFE7F7EF);
                }
            } else if (info.j2me) {
                holder.badge.setText("JAVA");
                if (palette.dark) {
                    holder.badge.setTextColor(0xFF9CC3FF);
                    badgeBg.setColor(0xFF1E3A5F);
                } else {
                    holder.badge.setTextColor(0xFF1D4ED8);
                    badgeBg.setColor(0xFFE8F0FE);
                }
            } else {
                holder.badge.setText(AppText.Options.MRP);
                if (palette.dark) {
                    holder.badge.setTextColor(0xFFFFB87A);
                    badgeBg.setColor(0xFF3A2A1A);
                } else {
                    holder.badge.setTextColor(0xFFC2410C);
                    badgeBg.setColor(0xFFFFF1E6);
                }
            }
            holder.badge.setBackground(badgeBg);

            StringBuilder meta = new StringBuilder();
            if (info.valid) {
                if (info.version > 0) {
                    meta.append("v").append(info.version);
                }
                if (info.vendor != null && info.vendor.length() > 0) {
                    if (meta.length() > 0) {
                        meta.append(" · ");
                    }
                    meta.append(info.vendor);
                }
                if (info.author != null && info.author.length() > 0) {
                    if (meta.length() > 0) {
                        meta.append(" · ");
                    }
                    meta.append(info.author);
                }
                if (meta.length() > 0) {
                    meta.append(" · ");
                }
                meta.append(info.symbian && info.size <= 0
                        ? AppText.Symbian.INSTALLED : formatSize(info.size));
            } else {
                meta.append(AppText.Glue.MRP_PARSE_FAILED_PREFIX).append(formatSize(info.size));
            }
            holder.meta.setText(meta.toString());

            if (history) {
                StringBuilder extra = new StringBuilder();
                extra.append(info.fileName);
                extra.append(AppText.Main.GAME_SAVED_PREFIX).append(formatShortDate(info.lastPlayed));
                extra.append(AppText.Main.GAME_TOTAL_PREFIX).append(Math.max(1, info.playCount)).append(AppText.Glue.TIMES_SUFFIX);
                if (info.totalPlayMs > 0) {
                    extra.append(" · ").append(formatDuration(info.totalPlayMs));
                }
                if (!info.available) {
                    extra.append(AppText.Main.GAME_LOST);
                }
                extra.append(" · ").append(configSummary(info));
                holder.extra.setText(extra.toString());
            } else {
                holder.extra.setText(info.fileName + " · "
                        + (info.symbian
                        ? AppText.Symbian.RUNTIME
                        : sourceLabel(new File(info.path))) + " · "
                        + (info.symbian ? AppText.Symbian.TYPE : configSummary(info)));
            }

            holder.icon.setImageBitmap(GameIconStore.loadIcon(
                    MainActivity.this, info, dp(52)));

            if (info.available) {
                holder.action.setText("▶");
                holder.action.setTextColor(ACCENT);
            } else {
                holder.action.setText("!");
                holder.action.setTextColor(AppTheme.palette(MainActivity.this).danger);
            }
            holder.action.setBackground(UiKit.rounded(MainActivity.this,
                    info.available ? ACCENT_SOFT
                            : AppTheme.palette(MainActivity.this).dangerBg, 17));
            return convertView;
        }
    }

    private static final class ViewHolder {
        LinearLayout card;
        ImageView icon;
        TextView name;
        TextView badge;
        TextView meta;
        TextView extra;
        TextView action;
    }

    // ------------------------------------------------------------------
    // Overflow menu / actions
    // ------------------------------------------------------------------

    private void showOverflowMenu(View anchor) {
        AppDialog.showActions(this, AppText.MORE, AppText.Main.LIBRARY_ACTIONS,
                new String[]{AppText.RUN_GAME, AppText.SETTINGS, AppText.Main.REFRESH_LIBRARY, AppText.EXIT},
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        if (which == 0) {
                            showRunChooser();
                        } else if (which == 1) {
                            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                        } else if (which == 2) {
                            refreshLibrary();
                            Toast.makeText(MainActivity.this, AppText.Main.REFRESHING,
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            confirmExitApp();
                        }
                    }
                });
    }

    private void showRunChooser() {
        final List<String> names = new ArrayList<String>();
        for (MrpInfo info : libraryEntries) {
            names.add(info.displayName());
        }
        names.add(AppText.Main.RUN_FROM_FILE);
        AppDialog.showActions(this, AppText.RUN_GAME, AppText.Main.CHOOSE_GAME,
                names.toArray(new String[0]), new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        if (which == libraryEntries.size()) {
                            directRunFile();
                        } else if (which >= 0 && which < libraryEntries.size()) {
                            launchFromEntry(libraryEntries.get(which));
                        }
                    }
                });
    }

    /**
     * A custom data root such as /sdcard/hhgj is outside the app sandbox and
     * needs "all files access". After a restore/reinstall Android resets the
     * permission, so ask for it before scanning the library or starting a game.
     */
    private void ensureDataRootAccess() {
        String path = DataPaths.getConfiguredRootPath(this);
        if (TextUtils.isEmpty(path)) {
            return;
        }
        File root = new File(path);
        if (!DataPaths.isCustomRoot(this, root)) {
            return;
        }
        if (StoragePermission.hasAccess(this)) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(AppText.Main.DATA_PERMISSION_TITLE)
                .setMessage("当前数据目录位于：\n" + path
                        + "\n\nAndroid 已重置“所有文件访问权限”。请重新授权，"
                        + AppText.Main.DATA_PERMISSION_MSG)
                .setPositiveButton(AppText.Options.GO_AUTH, (dialog, which) ->
                        StoragePermission.request(this, REQ_DATA_ROOT_PERMISSION))
                .setNegativeButton(AppText.Main.USE_INTERNAL_STORAGE, (dialog, which) -> {
                    DataPaths.resetRoot(this);
                    AssetInstaller.install(this);
                    refreshLibrary();
                })
                .setCancelable(false)
                .show();
    }

    private void showImportChooser() {
        String[] items = {AppText.IMPORT_MRP, AppText.IMPORT_JAR,
                AppText.Symbian.IMPORT_SIS, AppText.Import.FOLDER_RECURSIVE};
        new AlertDialog.Builder(this)
                .setTitle(AppText.IMPORT_GAME)
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        importMrpFiles();
                    } else if (which == 1) {
                        importJarFiles();
                    } else if (which == 2) {
                        importSisFiles();
                    } else {
                        importGameFolder();
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void showItemActions(final MrpInfo info, final boolean fromHistory) {
        final List<String> items = new ArrayList<String>();
        items.add(AppText.RUN);
        if (!info.symbian) {
            items.add(AppText.GAME_PARAMS);
        }
        items.add(AppText.Options.VIEW_DETAILS);
        if (fromHistory) {
            items.add(AppText.Options.REMOVE_FROM_HISTORY);
        }
        items.add(AppText.Files.DELETE_FILE);
        new AlertDialog.Builder(this)
                .setTitle(info.displayName())
                .setItems(items.toArray(new String[0]), (dialog, which) -> {
                    String action = items.get(which);
                    if (AppText.RUN.equals(action)) {
                        launchFromEntry(info);
                    } else if (AppText.GAME_PARAMS.equals(action)) {
                        openGameConfig(info);
                    } else if (AppText.Options.VIEW_DETAILS.equals(action)) {
                        showDetails(info);
                    } else if (AppText.Options.REMOVE_FROM_HISTORY.equals(action)) {
                        HistoryStore.remove(MainActivity.this, info.path);
                        refreshLibrary();
                        Toast.makeText(MainActivity.this, AppText.Main.REMOVED_FROM_HISTORY,
                                Toast.LENGTH_SHORT).show();
                    } else if (AppText.Files.DELETE_FILE.equals(action)) {
                        confirmDelete(info);
                    }
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void showDetails(MrpInfo info) {
        if (info.symbian) {
            showSymbianDetails(info);
            return;
        }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(6), dp(20), dp(4));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageBitmap(GameIconStore.loadIcon(this, info, dp(56)));
        head.addView(icon, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(info.displayName());
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        name.setTextColor(TEXT);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        titles.addView(name);
        TextView file = new TextView(this);
        file.setText(info.fileName);
        file.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        file.setTextColor(SUB);
        titles.addView(file);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMargins(dp(12), 0, 0, 0);
        head.addView(titles, titleLp);
        box.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addDetailRow(box, AppText.Main.GAME_NAME, info.displayName());
        addDetailRow(box, AppText.Files.FILE_NAME, info.fileName);
        addDetailRow(box, AppText.Main.VERSION, info.version > 0 ? String.valueOf(info.version) : AppText.UNKNOWN);
        addDetailRow(box, "AppID", info.appIdLabel());
        addDetailRow(box, AppText.Main.VENDOR, emptyTo(info.vendor, AppText.NOT_PROVIDED));
        addDetailRow(box, AppText.Main.AUTHOR, emptyTo(info.author, AppText.NOT_PROVIDED));
        addDetailRow(box, AppText.Options.DISPLAY, info.screenLabel());
        GameConfig gameConfig = GameConfigStore.load(this, info.path);
        addDetailRow(box, AppText.Main.PARAM_RESOLUTION, AppSettings.resolutionName(
                gameConfig.screenWidth, gameConfig.screenHeight));
        addDetailRow(box, AppText.Main.PARAM_ORIENTATION, AppSettings.orientationName(
                gameConfig.orientation));
        addDetailRow(box, AppText.Main.PARAM_KEYPAD, KeypadView.modeName(gameConfig.keypadMode)
                + " · " + AppSettings.speedLabel(gameConfig.speedPercent));
        addDetailRow(box, AppText.Files.PARAM_FILE, gameConfig.configExists
                ? gameConfig.configPath : AppText.Main.NOT_CREATED_YET);
        addDetailRow(box, AppText.Main.FILE_SIZE, formatSize(info.size));
        addDetailRow(box, AppText.Main.MODIFIED_TIME, formatDateTime(info.modified));
        addDetailRow(box, AppText.Main.FILE_PATH, info.path);
        if (info.playCount > 0 || info.lastPlayed > 0) {
            addDetailRow(box, AppText.Main.LAST_RUN, formatDateTime(info.lastPlayed));
            addDetailRow(box, AppText.Main.RUN_COUNT, Math.max(1, info.playCount) + AppText.Glue.TIMES_SUFFIX);
            addDetailRow(box, AppText.Main.TOTAL_TIME, info.totalPlayMs > 0
                    ? formatDuration(info.totalPlayMs) : AppText.UNKNOWN);
        }
        addDetailRow(box, AppText.Main.GAME_INTRO, emptyTo(info.detail, AppText.NONE));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);

        new AlertDialog.Builder(this)
                .setTitle(AppText.Main.GAME_DETAILS)
                .setView(scroll)
                .setPositiveButton(AppText.RUN, (dialog, which) -> {
                    launchFromEntry(info);
                })
                .setNeutralButton(AppText.GAME_PARAMS, (dialog, which) -> {
                    openGameConfig(info);
                })
                .setNegativeButton(AppText.CLOSE, null)
                .show();
    }

    private void showSymbianDetails(final MrpInfo info) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(6), dp(20), dp(4));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageBitmap(GameIconStore.loadIcon(this, info, dp(56)));
        head.addView(icon, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(info.displayName());
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        name.setTextColor(TEXT);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        titles.addView(name);
        TextView file = new TextView(this);
        file.setText(AppText.Symbian.TYPE);
        file.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        file.setTextColor(SUB);
        titles.addView(file);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMargins(dp(12), 0, 0, 0);
        head.addView(titles, titleLp);
        box.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        long uid = info.symbianUid != 0L ? info.symbianUid : SymbianStore.uidFromPath(info.path);
        addDetailRow(box, AppText.Main.GAME_NAME, info.displayName());
        addDetailRow(box, AppText.Files.FILE_NAME, info.fileName);
        addDetailRow(box, AppText.Main.VERSION, AppText.Symbian.TYPE);
        addDetailRow(box, "UID", String.format(Locale.US, "0x%08X", uid));
        addDetailRow(box, AppText.Main.FILE_SIZE, info.size > 0 ? formatSize(info.size) : AppText.UNKNOWN);
        addDetailRow(box, AppText.Main.MODIFIED_TIME, info.modified > 0
                ? formatDateTime(info.modified) : AppText.UNKNOWN);
        addDetailRow(box, AppText.Symbian.RUNTIME, "EKA2L1 (5320)");

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);

        new AlertDialog.Builder(this)
                .setTitle(AppText.Main.GAME_DETAILS)
                .setView(scroll)
                .setPositiveButton(AppText.RUN, (dialog, which) -> launchFromEntry(info))
                .setNegativeButton(AppText.CLOSE, null)
                .show();
    }

    private void addDetailRow(LinearLayout parent, String label, String value) {        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(5), 0, dp(5));
        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        labelView.setTextColor(SUB);
        row.addView(labelView, new LinearLayout.LayoutParams(dp(72),
                ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView valueView = new TextView(this);
        valueView.setText(value == null ? "" : value);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        valueView.setTextColor(TEXT);
        valueView.setTextIsSelectable(true);
        row.addView(valueView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private static String emptyTo(String value, String fallback) {
        return value == null || value.trim().length() == 0 ? fallback : value.trim();
    }

    private void promptMissing(final MrpInfo info) {
        info.available = false;
        new AlertDialog.Builder(this)
                .setTitle(AppText.Main.FILE_MISSING)
                .setMessage(AppText.Glue.NOT_FOUND_PREFIX + info.fileName + "”。\n"
                        + "它可能已被移动或删除。\n\n是否删除这条历史记录？")
                .setPositiveButton(AppText.Main.DELETE_RECORD, (dialog, which) -> {
                    HistoryStore.remove(MainActivity.this, info.path);
                    refreshLibrary();
                    Toast.makeText(MainActivity.this, AppText.Main.HISTORY_DELETED,
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void confirmDelete(final MrpInfo info) {
        if (info.symbian) {
            new AlertDialog.Builder(this)
                    .setTitle(AppText.Symbian.UNINSTALL_TITLE)
                    .setMessage(AppText.Glue.CONFIRM_DELETE_PREFIX + info.displayName()
                            + "” 吗？\n" + AppText.Symbian.UNINSTALL_MESSAGE)
                    .setPositiveButton(AppText.DELETE, (dialog, which) -> {
                        final long uid = info.symbianUid != 0L
                                ? info.symbianUid : SymbianStore.uidFromPath(info.path);
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                final boolean removed = SymbianManager.uninstall(
                                        MainActivity.this, uid);
                                SymbianStore.remove(MainActivity.this, uid);
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (isFinishing()) {
                                            return;
                                        }
                                        Toast.makeText(MainActivity.this,
                                                removed ? AppText.Symbian.UNINSTALLED
                                                        : AppText.Main.DELETE_FAILED,
                                                Toast.LENGTH_SHORT).show();
                                        refreshLibrary();
                                    }
                                });
                            }
                        }, "mrpbox-symbian-uninstall").start();
                    })
                    .setNegativeButton(AppText.CANCEL, null)
                    .show();
            return;
        }
        final boolean jarApp = info.j2me || isJarPath(info.path);
        final String shownName = jarApp && !TextUtils.isEmpty(info.sourceName)
                ? info.sourceName : info.fileName;
        new AlertDialog.Builder(this)
                .setTitle(jarApp ? AppText.Main.DELETE_GAME : AppText.Main.DELETE_MRP)
                .setMessage(AppText.Glue.CONFIRM_DELETE_PREFIX + shownName + "” 吗？\n"
                        + AppText.Main.SAVES_KEPT)
                .setPositiveButton(AppText.DELETE, (dialog, which) -> {
                    // A J2ME/JAR game is stored as an application directory,
                    // so File.delete() always fails on it. Delete the whole
                    // directory instead.
                    boolean deleted = jarApp
                            ? deleteJarApp(info)
                            : new File(info.path).delete();
                    if (deleted) {
                        HistoryStore.remove(this, info.path);
                        GameConfigStore.delete(this, info.path);
                        Toast.makeText(this, AppText.Files.DELETED, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, AppText.Main.DELETE_FAILED, Toast.LENGTH_SHORT).show();
                    }
                    refreshLibrary();
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    /**
     * Removes one converted JAR game. The application directory holds the
     * converted dex, the res.jar and the extracted icon; the database row is
     * removed as well so the entry cannot come back after a restart. Save data
     * and per-game settings are kept, matching the delete confirmation text.
     */
    private boolean deleteJarApp(MrpInfo info) {
        File appDir = new File(info.path);
        String dirName = appDir.getName();
        try {
            ru.playsoftware.j2meloader.util.FileUtils.deleteDirectory(appDir);
        } catch (Throwable ignored) {
        }
        if (appDir.exists()) {
            return false;
        }
        try {
            AppRepository repository = new ViewModelProvider(this)
                    .get(AppListModel.class).getAppRepository();
            repository.deleteByPath(dirName);
        } catch (Throwable ignored) {
        }
        return true;
    }

    private void confirmExitApp() {
        AppDialog.showConfirm(this, AppText.EXIT, AppText.Main.EXIT_APP_CONFIRM, AppText.EXIT,
                new Runnable() {
                    @Override
                    public void run() {
                        finishAffinity();
                    }
                });
    }

    // ------------------------------------------------------------------
    // Launching
    // ------------------------------------------------------------------

    private void launchMrp(File source) {
        if (source == null || !source.isFile()) {
            Toast.makeText(this, AppText.Main.MRP_NOT_FOUND, Toast.LENGTH_SHORT).show();
            return;
        }
        String startupName = prepareMrpForLaunch(source);
        if (startupName == null) {
            Toast.makeText(this, AppText.Main.PREPARE_MRP_FAILED, Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = new Intent(this, EmulatorActivity.class);
        intent.putExtra(EmulatorActivity.EXTRA_MRP_PATH, startupName);
        intent.putExtra(EmulatorActivity.EXTRA_MRP_FILE, source.getAbsolutePath());
        startActivity(intent);
    }

    /**
     * Every launch from the library or history re-checks the file on disk.
     * History entries whose file disappeared are removed on user confirmation.
     */
    private void launchFromEntry(MrpInfo info) {
        if (info == null || info.path == null || info.path.length() == 0) {
            return;
        }
        if (info.symbian || SymbianStore.isSymbianPath(info.path)) {
            launchSymbianApp(info);
            return;
        }
        if (info.j2me) {
            launchJarApp(info);
            return;
        }
        if (!info.path.toLowerCase(Locale.ROOT).endsWith(".mrp")) {
            HistoryStore.remove(this, info.path);
            refreshLibrary();
            Toast.makeText(this, AppText.Main.INVALID_HISTORY_RECORD,
                    Toast.LENGTH_LONG).show();
            return;
        }
        File file = new File(info.path);
        if (!file.isFile()) {
            info.available = false;
            promptMissing(info);
            return;
        }
        launchMrp(file);
    }

    /** Opens the per-MRP parameter editor without starting the game. */
    private void openGameConfig(MrpInfo info) {
        if (info == null || info.path == null || info.path.length() == 0) {
            return;
        }
        if (info.j2me) {
            J2meDefaults.ensureConfig(new File(info.path));
            Intent intent = new Intent(this, J2meConfigActivity.class);
            intent.putExtra(J2meConfigActivity.EXTRA_APP_PATH, info.path);
            startActivity(intent);
            return;
        }
        File file = new File(info.path);
        if (!file.isFile()) {
            info.available = false;
            promptMissing(info);
            return;
        }
        Intent intent = new Intent(this, GameConfigActivity.class);
        intent.putExtra(GameConfigActivity.EXTRA_MRP_PATH, info.path);
        startActivity(intent);
    }

    /**
     * The mythroad runtime only handles MRP paths relative to its own
     * "mythroad/" directory.  Put a link (preferred, no copy) or a copy of the
     * selected file there and pass the simple relative name to the runtime.
     */
    private String prepareMrpForLaunch(File source) {
        File mythroad = DataPaths.getMythroad(this);
        if (!mythroad.exists() && !mythroad.mkdirs()) {
            return null;
        }
        extractResourceZipFor(source, mythroad);
        ensurePackAliases(mythroad);
        cleanupDirectLinks(mythroad);
        File runSource = MrpCompat.prepareForRun(this, source);
        String name = "direct_" + shortHash(source.getAbsolutePath())
                + (runSource.equals(source) ? "" : "_compat") + ".mrp";
        File target = new File(mythroad, name);
        target.delete();
        /*
         * The emulator runs in the ":emu" process.  A symlink into shared
         * storage only works when the package holds all-files access; without
         * it the native open() fails with EACCES even though the launcher
         * could stat the file.  Only link files that already live in our
         * private directories, and copy everything else.
         */
        if (isPrivatePath(runSource)) {
            try {
                Os.symlink(runSource.getAbsolutePath(), target.getAbsolutePath());
                return name;
            } catch (Exception ignored) {
            }
        }
        try {
            copyFile(runSource, target);
            return name;
        } catch (IOException e) {
            target.delete();
            return null;
        }
    }

    /**
     * Find the resource ZIP next to the MRP.  Exact same-name match wins;
     * otherwise use the sibling ZIP whose name shares the longest prefix
     * (the user's files are "PvZ游戏本体.mrp" + "PvZ游戏资源包.zip").
     */
    private static File findResourceZip(File source, String base) {
        File parent = source.getParentFile();
        if (parent == null) {
            return null;
        }
        File exact = new File(parent, base + ".zip");
        if (exact.isFile()) {
            return exact;
        }
        File best = null;
        int bestLen = 2;
        File[] files = parent.listFiles();
        if (files != null) {
            for (File f : files) {
                String n = f.getName();
                if (!f.isFile() || !n.toLowerCase(Locale.US).endsWith(".zip")) {
                    continue;
                }
                String zipBase = n.substring(0, n.length() - 4);
                int len = commonPrefixLength(base, zipBase);
                if (len > bestLen) {
                    best = f;
                    bestLen = len;
                }
            }
        }
        return best;
    }

    private static int commonPrefixLength(String a, String b) {
        int n = Math.min(a.length(), b.length());
        int i = 0;
        while (i < n
                && Character.toLowerCase(a.charAt(i)) == Character.toLowerCase(b.charAt(i))) {
            i++;
        }
        return i;
    }

    /**
     * Some MRPs ship a same-named .zip next to the .mrp.  That ZIP is the
     * resource pack the game would otherwise download; the runtime looks for
     * it under {@code mythroad/pvz/...} relative to {@code files/}, so unpack
     * it into {@code files/mythroad/}.  Existing non-empty files are kept
     * (they may be saves or newer downloaded resources); only missing or
     * zero-length files are written.
     */
    private void extractResourceZipFor(File source, File mythroad) {
        if (source == null) {
            return;
        }
        String name = source.getName();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        File parent = source.getParentFile();
        if (parent == null) {
            return;
        }
        File zip = findResourceZip(source, base);
        if (zip == null || !zip.canRead()) {
            return;
        }

        final String root;
        try {
            root = mythroad.getCanonicalPath() + File.separator;
        } catch (IOException e) {
            return;
        }

        byte[] buffer = new byte[16384];
        try (ZipFile zipFile = new ZipFile(zip)) {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String entryName = entry.getName();
                if (entryName == null || entryName.length() == 0) {
                    continue;
                }
                File out = new File(mythroad, entryName);
                String outPath;
                try {
                    outPath = out.getCanonicalPath();
                } catch (IOException e) {
                    continue;
                }
                if (!outPath.startsWith(root)) {
                    continue;  // reject zip-slip
                }
                if (out.exists() && out.length() > 0) {
                    continue;
                }
                File dir = out.getParentFile();
                if (dir != null && !dir.exists() && !dir.mkdirs()) {
                    continue;
                }
                try (InputStream in = zipFile.getInputStream(entry);
                     OutputStream os = new FileOutputStream(out)) {
                    int n;
                    while ((n = in.read(buffer)) > 0) {
                        os.write(buffer, 0, n);
                    }
                } catch (IOException ignored) {
                    out.delete();
                }
            }
        } catch (IOException ignored) {
        }
    }

    /**
     * The bootloader hard-codes its local pack slots as 999453/999455/999456,
     * while the server/ZIP uses 999460/999461/999462.  The slot contents are:
     * 999453 = battle/plants (from 999460), 999455 = handbook/shop/levels
     * (from 999462), 999456 = menu/UI (from 999461).  Create the aliases so
     * the game finds its packs.
     */
    private void ensurePackAliases(File mythroad) {
        File pvz = new File(mythroad, "pvz");
        if (!pvz.isDirectory()) {
            return;
        }
        File s460 = new File(pvz, "999460.mrp");
        File s461 = new File(pvz, "999461.mrp");
        File s462 = new File(pvz, "999462.mrp");
        replaceOldAlias(new File(pvz, "999453.mrp"), s460, s461);
        copyIfMissing(new File(pvz, "999455.mrp"), s462);
        replaceOldAlias(new File(pvz, "999456.mrp"), s461, s460);
    }

    /**
     * Older builds created two of the aliases in the wrong order (453 from
     * 461 and 456 from 460), which left the main-menu buttons black.  Replace
     * an alias only when it still has the size of the wrong source; a pack the
     * game downloaded/updated itself is left untouched.
     */
    private static void replaceOldAlias(File target, File correctSource,
                                        File oldWrongSource) {
        if (!target.isFile() || target.length() == 0) {
            copyIfMissing(target, correctSource);
            return;
        }
        if (!correctSource.isFile() || !oldWrongSource.isFile()) {
            return;
        }
        if (target.length() == correctSource.length()) {
            return;
        }
        if (target.length() != oldWrongSource.length()) {
            return;
        }
        try {
            copyFile(correctSource, target);
        } catch (IOException ignored) {
        }
    }

    private static void copyIfMissing(File target, File source) {
        if (target.isFile() && target.length() > 0) {
            return;
        }
        if (!source.isFile()) {
            return;
        }
        try {
            copyFile(source, target);
        } catch (IOException ignored) {
            target.delete();
        }
    }

    private boolean isPrivatePath(File file) {
        String path = file.getAbsolutePath();
        return path.startsWith(getFilesDir().getAbsolutePath() + File.separator)
                || path.startsWith(getCacheDir().getAbsolutePath() + File.separator)
                || path.equals(getFilesDir().getAbsolutePath())
                || path.equals(getCacheDir().getAbsolutePath());
    }

    private void cleanupDirectLinks(File mythroad) {
        if (isEmulatorRunning()) {
            return;
        }
        for (File file : SafeFiles.list(mythroad).files) {
            String name = file.getName();
            if (name.startsWith("direct_") && name.endsWith(".mrp")) {
                file.delete();
            }
        }
    }

    private static String shortHash(String text) {
        try {
            java.security.MessageDigest digest =
                    java.security.MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(text.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, "%02x", bytes[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }

    private static void copyFile(File source, File target) throws IOException {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new FileInputStream(source);
            out = new FileOutputStream(target);
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Intent actions from SettingsActivity / restart
    // ------------------------------------------------------------------

    private void handleIntentAction() {
        Intent intent = getIntent();
        if (intent == null) {
            return;
        }
        final String action = intent.getAction();
        if (action == null) {
            return;
        }
        intent.setAction(null);
        if (Intent.ACTION_VIEW.equals(action)) {
            importSisFromUri(intent.getData());
        } else if (ACTION_IMPORT_FILES.equals(action)) {
            importMrpFiles();
        } else if (ACTION_IMPORT_JAR.equals(action)) {
            importJarFiles();
        } else if (ACTION_IMPORT_FOLDER.equals(action)) {
            importGameFolder();
        } else if (ACTION_IMPORT_SIS.equals(action)) {
            final String sisPath = intent.getStringExtra(EXTRA_RUN_PATH);
            if (sisPath != null && sisPath.length() > 0) {
                importSisFromPath(sisPath);
            }
        } else if (ACTION_RUN_SYMBIAN.equals(action)) {
            final long uid = intent.getLongExtra(EXTRA_SYMBIAN_UID, 0L);
            if (uid != 0L) {
                MrpInfo info = new MrpInfo();
                info.symbian = true;
                info.symbianUid = uid;
                info.valid = true;
                info.available = true;
                info.path = SymbianStore.pathFor(uid);
                info.name = intent.getStringExtra(EXTRA_SYMBIAN_NAME);
                if (info.name == null || info.name.length() == 0) {
                    info.name = String.format(Locale.US, "0x%08X", uid);
                }
                launchSymbianApp(info);
            }
        } else if (ACTION_DIRECT_RUN.equals(action)) {
            directRunFile();
        } else if (ACTION_BACKUP.equals(action)) {
            createBackup();
        } else if (ACTION_RESTORE.equals(action)) {
            restoreBackup();
        } else if (ACTION_RUN_MRP.equals(action)) {
            final String path = intent.getStringExtra(EXTRA_RUN_PATH);
            if (path != null && path.length() > 0) {
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        File file = new File(path);
                        if (file.isFile()) {
                            launchMrp(file);
                        } else {
                            MrpInfo missing = new MrpInfo();
                            missing.path = path;
                            missing.fileName = file.getName();
                            promptMissing(missing);
                        }
                    }
                }, 1200);
            }
        }
    }

    // ------------------------------------------------------------------
    // Local file / folder selection
    // ------------------------------------------------------------------

    private void importMrpFiles() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQ_IMPORT_FILES);
    }

    private void importJarFiles() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQ_IMPORT_JAR_FILES);
    }

    private void importSisFiles() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQ_IMPORT_SIS_FILES);
    }

    /** Installs one or more .sis/.sisx packages through the EKA2L1 core. */
    private void handleImportSis(final Intent data) {
        final List<Uri> uris = new ArrayList<Uri>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                uris.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) {
            return;
        }

        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Symbian.INSTALLING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<String> failed = new ArrayList<String>();
                final List<File> packages = new ArrayList<File>();
                final List<String> names = new ArrayList<String>();
                File tmpDir = new File(getCacheDir(), "sis");
                if (!tmpDir.exists()) {
                    tmpDir.mkdirs();
                }
                int index = 0;
                for (Uri uri : uris) {
                    index++;
                    String name = queryDisplayName(uri);
                    if (TextUtils.isEmpty(name)) {
                        name = "symbian_" + index + ".sis";
                    }
                    String lower = name.toLowerCase(Locale.ROOT);
                    if (!lower.endsWith(".sis") && !lower.endsWith(".sisx")) {
                        failed.add(name + AppText.Symbian.NOT_SIS);
                        continue;
                    }
                    try {
                        File tmp = new File(tmpDir, "import_" + index + "_" + sanitizeName(name));
                        copyUri(uri, tmp);
                        packages.add(tmp);
                        names.add(name);
                    } catch (Exception e) {
                        failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
                    }
                }

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        if (packages.isEmpty()) {
                            showSymbianError(failed.isEmpty()
                                    ? AppText.Symbian.NOT_SIS : failed.get(0));
                            return;
                        }
                        startSisInstall(packages, names, failed);
                    }
                });
            }
        }, "mrpbox-sis-copy").start();
    }

    /**
     * Installs already-copied SIS files.  When the 5320 firmware is missing the
     * packages are remembered so they can be installed right after the user
     * picks the firmware folder.
     */
    private void startSisInstall(final List<File> packages, final List<String> names,
                                 final List<String> preFailed) {
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Symbian.INSTALLING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                if (!SymbianManager.isSupported()) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) {
                                return;
                            }
                            dialog.dismiss();
                            showSymbianError(AppText.Symbian.UNSUPPORTED_CPU);
                        }
                    });
                    return;
                }
                final int status = SymbianManager.ensureDevice(MainActivity.this);
                if (status == SymbianManager.DEVICE_FIRMWARE_INSTALLED) {
                    persistPendingSis(packages, names);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) {
                                return;
                            }
                            dialog.dismiss();
                            restartForSymbian(AppText.Symbian.FIRMWARE_RESTART);
                        }
                    });
                    return;
                }
                if (status != SymbianManager.DEVICE_READY) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing()) {
                                return;
                            }
                            dialog.dismiss();
                            pendingSisFiles.clear();
                            pendingSisFiles.addAll(packages);
                            pendingSisNames.clear();
                            pendingSisNames.addAll(names);
                            if (status == SymbianManager.DEVICE_NO_FIRMWARE) {
                                showFirmwareRequiredDialog();
                            } else {
                                showSymbianError(AppText.Symbian.ENGINE_FAILED
                                        + SymbianManager.lastError());
                            }
                        }
                    });
                    return;
                }

                final List<String> failed = new ArrayList<String>(preFailed);
                final int[] installedPackages = new int[1];
                for (int i = 0; i < packages.size(); i++) {
                    File file = packages.get(i);
                    SymbianManager.InstallResult result =
                            SymbianManager.installPackage(MainActivity.this, file);
                    if (!result.ok) {
                        failed.add(names.get(i) + AppText.Glue.READ_FAILED_PREFIX
                                + result.error + "）");
                    } else {
                        installedPackages[0]++;
                    }
                    file.delete();
                }

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        if (installedPackages[0] > 0) {
                            // EKA2L1 only re-reads the Symbian app registry at
                            // startup, so the library is refreshed after a
                            // restart (same behaviour as the upstream app).
                            requestSymbianSync();
                            restartForSymbian(AppText.Symbian.INSTALL_RESTART);
                            return;
                        }
                        StringBuilder message = new StringBuilder();
                        message.append(AppText.Symbian.INSTALL_RESULT).append("0 个");
                        if (failed.isEmpty()) {
                            message.append("\n").append(AppText.Symbian.NO_NEW_APP);
                        } else {
                            message.append("\n\n").append(AppText.Symbian.INSTALL_FAILED_LIST);
                            for (String line : failed) {
                                message.append("\n· ").append(line);
                            }
                        }
                        new AppDialog.Builder(MainActivity.this)
                                .title(AppText.Symbian.INSTALL_TITLE)
                                .message(message.toString())
                                .positive(AppText.OK, null)
                                .show();
                        refreshLibrary();
                    }
                });
            }
        }, "mrpbox-symbian-install").start();
    }

    private static final String SYMBIAN_STATE_PREFS = "symbian_state";
    private static final String KEY_PENDING_SIS = "pending_sis";
    private static final String KEY_PENDING_SYNC = "pending_sync";

    /** Marks that the Symbian package list must be re-read after a restart. */
    private void requestSymbianSync() {
        getSharedPreferences(SYMBIAN_STATE_PREFS, MODE_PRIVATE).edit()
                .putBoolean(KEY_PENDING_SYNC, true).apply();
    }

    /**
     * Called on startup after an installation: imports every removable
     * package that is not in the library cache yet.  Firmware built-in apps
     * are not reported by EKA2L1, so only user-installed software is added.
     */
    private void syncSymbianIfNeeded() {
        final SharedPreferences preferences =
                getSharedPreferences(SYMBIAN_STATE_PREFS, MODE_PRIVATE);
        if (!preferences.getBoolean(KEY_PENDING_SYNC, false)) {
            return;
        }
        preferences.edit().remove(KEY_PENDING_SYNC).apply();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final int added = SymbianManager.syncInstalledApps(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        if (added > 0) {
                            Toast.makeText(MainActivity.this,
                                    AppText.Symbian.SYNC_ADDED + added + " 个塞班软件",
                                    Toast.LENGTH_LONG).show();
                        }
                        refreshLibrary();
                    }
                });
            }
        }, "mrpbox-symbian-sync").start();
    }

    /** Remembers SIS files so they are installed right after the restart. */
    private void persistPendingSis(List<File> packages, List<String> names) {
        org.json.JSONArray array = new org.json.JSONArray();
        for (int i = 0; i < packages.size(); i++) {
            org.json.JSONObject entry = new org.json.JSONObject();
            try {
                entry.put("path", packages.get(i).getAbsolutePath());
                entry.put("name", i < names.size() ? names.get(i) : packages.get(i).getName());
                array.put(entry);
            } catch (Exception ignored) {
            }
        }
        getSharedPreferences(SYMBIAN_STATE_PREFS, MODE_PRIVATE).edit()
                .putString(KEY_PENDING_SIS, array.toString()).apply();
    }

    /** Continues an import that was interrupted by the firmware restart. */
    private void resumePendingSis() {
        SharedPreferences preferences = getSharedPreferences(SYMBIAN_STATE_PREFS, MODE_PRIVATE);
        String json = preferences.getString(KEY_PENDING_SIS, null);
        if (json == null) {
            return;
        }
        preferences.edit().remove(KEY_PENDING_SIS).apply();
        final List<File> packages = new ArrayList<File>();
        final List<String> names = new ArrayList<String>();
        try {
            org.json.JSONArray array = new org.json.JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                org.json.JSONObject entry = array.optJSONObject(i);
                if (entry == null) {
                    continue;
                }
                File file = new File(entry.optString("path", ""));
                if (file.isFile()) {
                    packages.add(file);
                    names.add(entry.optString("name", file.getName()));
                }
            }
        } catch (Exception ignored) {
        }
        if (!packages.isEmpty()) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isFinishing()) {
                        startSisInstall(packages, names, new ArrayList<String>());
                    }
                }
            }, 1200);
        }
    }

    /**
     * Restarts the app process so EKA2L1 can boot the freshly installed 5320
     * device.  The native core reads the device list only during startup.
     */
    private void restartForSymbian(String message) {
        new AlertDialog.Builder(this)
                .setTitle(AppText.Symbian.TITLE)
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(AppText.Symbian.RESTART_NOW, (dialog, which) -> {
                    Intent intent = new Intent(MainActivity.this, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    Runtime.getRuntime().exit(0);
                })
                .show();
    }

    /** Installs a SIS file opened from a file manager ("open with"). */    private void importSisFromUri(final Uri uri) {
        if (uri == null) {
            return;
        }
        String name = queryDisplayName(uri);
        if (TextUtils.isEmpty(name) && "file".equals(uri.getScheme())) {
            name = new File(uri.getPath()).getName();
        }
        if (TextUtils.isEmpty(name)) {
            name = "package.sis";
        }
        String lower = name.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".sis") && !lower.endsWith(".sisx")) {
            showUnsupportedFile(name);
            return;
        }
        final String displayName = name;
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Symbian.INSTALLING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                File tmpDir = new File(getCacheDir(), "sis");
                if (!tmpDir.exists()) {
                    tmpDir.mkdirs();
                }
                final File tmp = new File(tmpDir,
                        "import_" + System.currentTimeMillis() + "_" + sanitizeName(displayName));
                String error = null;
                try {
                    copyUri(uri, tmp);
                } catch (Exception e) {
                    error = AppText.Import.READ_FILE_FAILED + e.getMessage();
                    tmp.delete();
                }
                final String failure = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        if (failure != null) {
                            showSymbianError(failure);
                            return;
                        }
                        List<File> packages = new ArrayList<File>();
                        packages.add(tmp);
                        List<String> names = new ArrayList<String>();
                        names.add(displayName);
                        startSisInstall(packages, names, new ArrayList<String>());
                    }
                });
            }
        }, "mrpbox-sis-open").start();
    }

    /** Installs a SIS file given by absolute path (used by automation/tests). */
    private void importSisFromPath(final String path) {
        final File source = new File(path);
        if (!source.isFile()) {
            showSymbianError("文件不存在：" + path);
            return;
        }
        File tmpDir = new File(getCacheDir(), "sis");
        if (!tmpDir.exists()) {
            tmpDir.mkdirs();
        }
        final File tmp = new File(tmpDir,
                "import_" + System.currentTimeMillis() + "_" + sanitizeName(source.getName()));
        try {
            copyFile(source, tmp);
        } catch (Exception e) {
            showSymbianError(AppText.Import.READ_FILE_FAILED + e.getMessage());
            return;
        }
        List<File> packages = new ArrayList<File>();
        packages.add(tmp);
        List<String> names = new ArrayList<String>();
        names.add(source.getName());
        startSisInstall(packages, names, new ArrayList<String>());
    }

    private void showFirmwareRequiredDialog() {        new AlertDialog.Builder(this)
                .setTitle(AppText.Symbian.FIRMWARE_TITLE)
                .setMessage(AppText.Symbian.FIRMWARE_MESSAGE)
                .setPositiveButton(AppText.Symbian.CHOOSE_FIRMWARE, (dialog, which) -> {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    try {
                        startActivityForResult(intent, REQ_FIRMWARE_TREE);
                    } catch (Exception e) {
                        showSymbianError(String.valueOf(e));
                    }
                })
                .setNegativeButton(AppText.CANCEL, (dialog, which) -> {
                    pendingSisFiles.clear();
                    pendingSisNames.clear();
                })
                .show();
    }

    /** Copies a user-picked folder with 5320.ROM / 5320.RPKG and installs it. */
    private void importFirmwareFromTree(final Uri tree) {
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Symbian.FIRMWARE_INSTALLING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String error = null;
                String warning = null;
                try {
                    androidx.documentfile.provider.DocumentFile root =
                            androidx.documentfile.provider.DocumentFile.fromTreeUri(
                                    MainActivity.this, tree);
                    List<androidx.documentfile.provider.DocumentFile> docs =
                            new ArrayList<androidx.documentfile.provider.DocumentFile>();
                    collectDocuments(root, docs, 0);
                    androidx.documentfile.provider.DocumentFile rom = null;
                    androidx.documentfile.provider.DocumentFile rpkg = null;
                    for (androidx.documentfile.provider.DocumentFile doc : docs) {
                        String name = doc.getName();
                        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
                        if (rom == null && lower.endsWith(".rom")) {
                            rom = doc;
                        } else if (rpkg == null && lower.endsWith(".rpkg")) {
                            rpkg = doc;
                        }
                    }
                    if (rom == null) {
                        error = AppText.Symbian.FIRMWARE_NOT_FOUND;
                    } else {
                        File romFile = copyDocument(rom,
                                SymbianManager.firmwareTarget(MainActivity.this, rom.getName()));
                        File rpkgFile = rpkg == null ? null : copyDocument(rpkg,
                                SymbianManager.firmwareTarget(MainActivity.this, rpkg.getName()));
                        if (rpkg == null) {
                            warning = AppText.Symbian.FIRMWARE_NO_RPKG;
                        }
                        SymbianManager.Firmware firmware = new SymbianManager.Firmware();
                        firmware.rom = romFile;
                        firmware.rpkg = rpkgFile;
                        int result = SymbianManager.installFirmware(MainActivity.this, firmware);
                        if (result != 0) {
                            error = AppText.Symbian.ENGINE_FAILED + SymbianManager.lastError();
                        }
                    }
                } catch (Throwable t) {
                    error = String.valueOf(t);
                }
                final String failure = error;
                final String note = warning;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        if (failure != null) {
                            showSymbianError(failure);
                            return;
                        }
                        if (!SymbianManager.hasDevice(MainActivity.this)) {
                            if (!pendingSisFiles.isEmpty()) {
                                persistPendingSis(pendingSisFiles, pendingSisNames);
                            }
                            restartForSymbian(AppText.Symbian.FIRMWARE_RESTART);
                            return;
                        }
                        Toast.makeText(MainActivity.this,
                                note == null ? AppText.Symbian.FIRMWARE_READY : note,
                                Toast.LENGTH_LONG).show();
                        if (!pendingSisFiles.isEmpty()) {
                            retryPendingSis();
                        }
                    }
                });
            }
        }, "mrpbox-symbian-firmware").start();
    }

    private void retryPendingSis() {
        List<File> packages = new ArrayList<File>(pendingSisFiles);
        List<String> names = new ArrayList<String>(pendingSisNames);
        pendingSisFiles.clear();
        pendingSisNames.clear();
        if (packages.isEmpty()) {
            return;
        }
        startSisInstall(packages, names, new ArrayList<String>());
    }

    private void collectDocuments(androidx.documentfile.provider.DocumentFile dir,
                                  List<androidx.documentfile.provider.DocumentFile> out,
                                  int depth) {
        if (dir == null || depth > 2) {
            return;
        }
        androidx.documentfile.provider.DocumentFile[] children = dir.listFiles();
        for (androidx.documentfile.provider.DocumentFile child : children) {
            if (child.isDirectory()) {
                collectDocuments(child, out, depth + 1);
            } else {
                out.add(child);
            }
        }
    }

    private File copyDocument(androidx.documentfile.provider.DocumentFile doc, File target) throws IOException {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = getContentResolver().openInputStream(doc.getUri());
            out = new FileOutputStream(target);
            byte[] buffer = new byte[131072];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) { }
            }
            if (out != null) {
                try { out.close(); } catch (Exception ignored) { }
            }
        }
        return target;
    }

    private void showSymbianError(String message) {
        new AppDialog.Builder(this)
                .title(AppText.Symbian.TITLE)
                .message(message == null ? AppText.Symbian.ENGINE_FAILED : message)
                .positive(AppText.OK, null)
                .show();
    }

    private void importGameFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQ_IMPORT_TREE);
    }

    private void directRunFile() {
        // ACTION_OPEN_DOCUMENT works without MANAGE_EXTERNAL_STORAGE and lets
        // the user pick a single MRP from any provider (SD card, Downloads,
        // cloud drive, ...).  The file is not imported into the game library.
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            startActivityForResult(intent, REQ_DIRECT_FILE);
        } catch (Exception e) {
            Toast.makeText(this, AppText.Import.OPEN_PICKER_FAILED + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Launch a file that was picked with ACTION_OPEN_DOCUMENT.  When the
     * provider exposes a real filesystem path we use it directly; otherwise
     * the content is copied into files/direct so the native runtime (which
     * needs a path) can open it.  The copy is not added to the game library.
     */
    private void handleDirectFile(final Uri uri) {
        if (uri == null) {
            return;
        }
        String displayName = queryDisplayName(uri);
        String lower = displayName == null ? "" : displayName.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".mrp") && !lower.endsWith(".jar")) {
            showUnsupportedFile(displayName);
            return;
        }
        File source = documentUriToFile(uri);
        if (source != null && source.isFile() && source.canRead()) {
            dispatchDirectFile(source, displayName, lower.endsWith(".jar"));
            return;
        }

        File dir = new File(getFilesDir(), "direct");
        if (!dir.exists() && !dir.mkdirs()) {
            Toast.makeText(this, AppText.Import.DIRECT_RUN_CACHE_FAILED, Toast.LENGTH_LONG).show();
            return;
        }
        String safeName = sanitizeName(displayName);
        String extension = lower.endsWith(".jar") ? ".jar" : ".mrp";
        if (!safeName.toLowerCase(Locale.ROOT).endsWith(extension)) {
            safeName = safeName + extension;
        }
        final File target = new File(dir,
                "direct_" + shortHash(uri.toString()) + "_" + safeName);
        try {
            copyUri(uri, target);
            dispatchDirectFile(target, displayName, ".jar".equals(extension));
        } catch (IOException e) {
            target.delete();
            Toast.makeText(this, AppText.Import.READ_FILE_FAILED + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Direct-run dispatch: validate the file by extension AND by content.
     * Unsupported or corrupt files are rejected with a dialog and are never
     * launched, so they cannot enter the history list.
     */
    private void dispatchDirectFile(File file, String displayName, boolean jar) {
        String shownName = TextUtils.isEmpty(displayName) ? file.getName() : displayName;
        if (jar) {
            if (!isValidJar(file)) {
                showInvalidFile(shownName, "JAR", AppText.Import.JAR_MANIFEST_MISSING);
                return;
            }
            installAndRunJar(file);
            return;
        }
        MrpInfo info = MrpInfoReader.read(file);
        if (!info.valid) {
            showInvalidFile(shownName, "MRP", AppText.Import.INVALID_MRPG);
            return;
        }
        launchMrp(file);
    }

    private void installAndRunJar(final File jar) {
        final AppRepository repository = new ViewModelProvider(this)
                .get(AppListModel.class).getAppRepository();
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Import.PREPARING_JAR, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String[] installed = new String[1];
                final String error = JarImportBridge.install(
                        jar, getApplication(), repository, installed);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        if (error != null || installed[0] == null) {
                            showInvalidFile(jar.getName(), "JAR",
                                    error == null ? AppText.Import.INSTALL_FAILED : error);
                            return;
                        }
                        String path = installed[0];
                        if (path.startsWith(new File(getFilesDir(), "direct")
                                .getAbsolutePath() + File.separator)) {
                            jar.delete();
                        }
                        try {
                            File appDir = new File(path);
                            writeJarSourceName(appDir, jar.getName());
                            J2meDefaults.applyForImport(appDir);
                            ru.playsoftware.j2meloader.config.Config.startApp(
                                    MainActivity.this, appDir.getName(), path, false);
                        } catch (Throwable t) {
                            Toast.makeText(MainActivity.this,
                                    AppText.Options.JAR_START_FAILED + t.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                        refreshLibrary();
                    }
                });
            }
        }, "mrpbox-direct-jar").start();
    }

    private void showUnsupportedFile(String name) {
        String shown = TextUtils.isEmpty(name) ? AppText.Import.SELECTED_FILE : name;
        new AlertDialog.Builder(this)
                .setTitle(AppText.Import.UNSUPPORTED_TYPE)
                .setMessage("无法运行：\n" + shown + "\n\n"
                        + "只能直接运行以下两种游戏：\n"
                        + "• .mrp 冒泡游戏\n"
                        + AppText.Import.TYPE_JAR)
                .setPositiveButton(AppText.OK, null)
                .show();
    }

    private void showInvalidFile(String name, String kind, String reason) {
        String shown = TextUtils.isEmpty(name) ? AppText.Import.SELECTED_FILE : name;
        new AlertDialog.Builder(this)
                .setTitle(AppText.Import.FILE_UNRUNNABLE)
                .setMessage(shown + "\n\n扩展名是 ." + kind.toLowerCase(Locale.ROOT)
                        + AppText.Import.NOT_VALID_CONTENT + kind + " 游戏：\n" + reason)
                .setPositiveButton(AppText.OK, null)
                .show();
    }

    private File documentUriToFile(Uri uri) {
        try {
            if ("file".equals(uri.getScheme())) {
                File file = new File(uri.getPath());
                return file.isFile() ? file : null;
            }
            String authority = uri.getAuthority();
            String docId = null;
            if ("com.android.externalstorage.documents".equals(authority)) {
                docId = DocumentsContract.getDocumentId(uri);
            } else if ("com.android.providers.downloads.documents".equals(authority)) {
                docId = DocumentsContract.getDocumentId(uri);
                if (docId != null && docId.startsWith("raw:")) {
                    File file = new File(docId.substring(4));
                    return file.isFile() ? file : null;
                }
            }
            if (docId == null) {
                return null;
            }
            int split = docId.indexOf(':');
            String volume = split >= 0 ? docId.substring(0, split) : docId;
            String relative = split >= 0 ? docId.substring(split + 1) : "";
            File root;
            if ("primary".equalsIgnoreCase(volume)) {
                root = Environment.getExternalStorageDirectory();
            } else {
                root = new File("/storage/" + volume);
            }
            File result = relative.isEmpty() ? root : new File(root, relative);
            return result.isFile() ? result : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void showDirectAccessDialog() {
        new AlertDialog.Builder(this)
                .setTitle(AppText.Import.FILE_ACCESS_PERMISSION)
                .setMessage("直接运行任意文件夹中的 MRP 需要文件访问权限。\n"
                        + AppText.Import.FOLDER_PICKER_HINT)
                .setPositiveButton(AppText.Options.GO_AUTH, (dialog, which) -> requestDirectStorageAccess())
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private boolean hasDirectStorageAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        if (Build.VERSION.SDK_INT >= 23) {
            return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void requestDirectStorageAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivityForResult(intent, REQ_ALL_FILES_SETTINGS);
            } catch (Exception e) {
                try {
                    startActivityForResult(new Intent(
                            Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                            REQ_ALL_FILES_SETTINGS);
                } catch (Exception ignored) {
                    Toast.makeText(this, AppText.Import.OPEN_ACCESS_SETTINGS_FAILED, Toast.LENGTH_SHORT).show();
                }
            }
        } else if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    REQ_STORAGE_PERMISSION);
        }
    }

    private void requestLegacyStoragePermission() {
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT <= 32
                && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    REQ_STORAGE_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE_PERMISSION && pendingFileManager) {
            pendingFileManager = false;
            startActivity(new Intent(this, FileManagerActivity.class));
            return;
        }
        if (requestCode == REQ_STORAGE_PERMISSION && grantResults.length > 0
                && grantResults[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, AppText.Import.NO_STORAGE_PERMISSION,
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_DATA_ROOT_PERMISSION) {
            if (StoragePermission.hasAccess(this)) {
                AssetInstaller.install(this);
                refreshLibrary();
                Toast.makeText(this, AppText.Import.ACCESS_GRANTED, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, AppText.Import.ACCESS_MISSING_GAME,
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (requestCode == REQ_ALL_FILES_SETTINGS) {
            if (pendingFileManager) {
                pendingFileManager = false;
                if (!hasDirectStorageAccess()) {
                    Toast.makeText(this, AppText.Import.ACCESS_MISSING_BROWSE,
                            Toast.LENGTH_SHORT).show();
                }
                startActivity(new Intent(this, FileManagerActivity.class));
                return;
            }
            if (hasDirectStorageAccess()) {
                directRunFile();
            } else {
                Toast.makeText(this, AppText.Import.STILL_NO_ACCESS, Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        if (requestCode == REQ_IMPORT_FILES) {
            handleImportFiles(data, false);
        } else if (requestCode == REQ_IMPORT_JAR_FILES) {
            handleImportFiles(data, true);
        } else if (requestCode == REQ_IMPORT_SIS_FILES) {
            handleImportSis(data);
        } else if (requestCode == REQ_FIRMWARE_TREE) {
            Uri tree = data.getData();
            if (tree != null) {
                persistReadPermission(data);
                importFirmwareFromTree(tree);
            }
        } else if (requestCode == REQ_IMPORT_TREE) {
            Uri tree = data.getData();
            if (tree != null) {
                persistReadPermission(data);
                importTreeInBackground(tree);
            }
        } else if (requestCode == REQ_DIRECT_TREE) {
            Uri tree = data.getData();
            if (tree != null) {
                persistReadPermission(data);
                handleDirectTree(tree);
            }
        } else if (requestCode == REQ_DIRECT_FILE) {
            Uri file = data.getData();
            if (file != null) {
                persistReadPermission(data);
                handleDirectFile(file);
            }
        } else if (requestCode == REQ_BACKUP_CREATE) {
            Uri uri = data.getData();
            if (uri != null) {
                runBackup(uri);
            }
        } else if (requestCode == REQ_RESTORE_OPEN) {
            Uri uri = data.getData();
            if (uri != null) {
                runRestore(uri);
            }
        }
    }

    private void persistReadPermission(Intent data) {
        if ((data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
            try {
                getContentResolver().takePersistableUriPermission(data.getData(),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
            }
        }
    }

    private static final class ImportResult {
        int mrpOk;
        int jarOk;
        int zipOk;
        int sisOk;
        final List<File> sisPackages = new ArrayList<File>();
        final List<String> sisNames = new ArrayList<String>();
        final List<String> failed = new ArrayList<String>();
    }

    private void handleImportFiles(Intent data, boolean jarOnly) {
        final List<Uri> uris = new ArrayList<Uri>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                uris.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) {
            return;
        }

        final AppRepository repository = new ViewModelProvider(this)
                .get(AppListModel.class).getAppRepository();
        final ProgressDialog dialog = ProgressDialog.show(this, null,
                AppText.Import.IMPORTING, true, false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final ImportResult result = new ImportResult();
                File mrpDir = externalMrpDir();
                if (!mrpDir.exists() && !mrpDir.mkdirs()) {
                    result.failed.add(AppText.Import.CREATE_MRP_DIR_FAILED);
                }
                File tmpDir = new File(getCacheDir(), "import");
                if (!tmpDir.exists() && !tmpDir.mkdirs()) {
                    result.failed.add(AppText.Options.IMPORT_CACHE_FAILED);
                }
                List<File> jars = new ArrayList<File>();
                List<String> jarNames = new ArrayList<String>();
                int index = 0;
                for (Uri uri : uris) {
                    index++;
                    String name = queryDisplayName(uri);
                    if (TextUtils.isEmpty(name)) {
                        name = "imported_" + index;
                    }
                    name = sanitizeName(name);
                    String lower = name.toLowerCase(java.util.Locale.ROOT);
                    if (lower.endsWith(".zip")) {
                        /*
                         * Resource packs are not games, but the MRP runtime
                         * looks for them next to the .mrp file, so copy them
                         * into the same directory during import.
                         */
                        File tmp = new File(tmpDir, "import_" + index + ".zip");
                        try {
                            copyUri(uri, tmp);
                            ZipValidator.Result check = ZipValidator.validate(tmp);
                            if (check != ZipValidator.Result.OK) {
                                tmp.delete();
                                result.failed.add(name + "（" + ZipValidator.message(check) + "）");
                                continue;
                            }
                            File dst = new File(mrpDir, name);
                            copyFile(tmp, dst);
                            tmp.delete();
                            result.zipOk++;
                        } catch (Exception e) {
                            tmp.delete();
                            result.failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
                        }
                        continue;
                    }
                    if (jarOnly && !lower.endsWith(".jar")) {
                        result.failed.add(name + AppText.Import.NOT_JAR);
                        continue;
                    }
                    if (lower.endsWith(".mrp")) {
                        File tmp = new File(tmpDir, "import_" + index + ".mrp");
                        try {
                            copyUri(uri, tmp);
                            MrpInfo info = MrpInfoReader.read(tmp);
                            if (!info.valid) {
                                result.failed.add(name + AppText.Import.NOT_MRP_FILE);
                                tmp.delete();
                                continue;
                            }
                            String safe = name.toLowerCase(java.util.Locale.ROOT)
                                    .endsWith(".mrp") ? name : name + ".mrp";
                            File dst = uniqueFile(mrpDir, safe);
                            copyFile(tmp, dst);
                            tmp.delete();
                            result.mrpOk++;
                        } catch (Exception e) {
                            tmp.delete();
                            result.failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
                        }
                    } else if (lower.endsWith(".jar")) {
                        File tmp = new File(tmpDir, "import_" + index + ".jar");
                        try {
                            copyUri(uri, tmp);
                            if (!isValidJar(tmp)) {
                                result.failed.add(name + AppText.Import.NOT_JAR_FILE);
                                tmp.delete();
                                continue;
                            }
                            jars.add(tmp);
                            jarNames.add(name);
                        } catch (Exception e) {
                            tmp.delete();
                            result.failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
                        }
                    } else {
                        result.failed.add(name + AppText.Import.UNSUPPORTED_FORMAT);
                    }
                }
                for (int i = 0; i < jars.size(); i++) {
                    File jar = jars.get(i);
                    String[] installed = new String[1];
                    String error = JarImportBridge.install(
                            jar, getApplication(), repository, installed);
                    jar.delete();
                    if (error == null) {
                        if (installed[0] != null) {
                            writeJarSourceName(new File(installed[0]), jarNames.get(i));
                            J2meDefaults.applyForImport(new File(installed[0]));
                        }
                        result.jarOk++;
                    } else {
                        result.failed.add(jarNames.get(i) + "（" + error + "）");
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        dialog.dismiss();
                        showImportResult(result);
                        refreshLibrary();
                    }
                });
            }
        }, "mrpbox-import").start();
    }

    private void showImportResult(ImportResult result) {
        int success = result.mrpOk + result.jarOk + result.sisOk;
        StringBuilder message = new StringBuilder();
        message.append("MRP：").append(result.mrpOk).append(" 个\n")
                .append("JAR：").append(result.jarOk).append(" 个\n")
                .append("塞班 SIS：").append(result.sisOk).append(" 个\n")
                .append(AppText.Import.RESOURCE_PACK).append(result.zipOk).append(" 个\n")
                .append(AppText.Import.FAILED).append(result.failed.size()).append(AppText.Glue.COUNT_SUFFIX);
        if (!result.failed.isEmpty()) {
            message.append("\n\n不符合要求的文件：");
            int limit = Math.min(result.failed.size(), 20);
            for (int i = 0; i < limit; i++) {
                message.append("\n• ").append(result.failed.get(i));
            }
            if (result.failed.size() > limit) {
                message.append("\n… 另有 ").append(result.failed.size() - limit)
                        .append(AppText.Glue.COUNT_SUFFIX);
            }
        }
        String title;
        if (success == 0 && result.zipOk == 0 && !result.failed.isEmpty()) {
            title = AppText.Import.NO_INSTALLABLE;
        } else if (result.failed.isEmpty()) {
            title = AppText.Import.DONE;
        } else {
            title = AppText.Import.DONE_PARTIAL;
        }
        new AppDialog.Builder(this)
                .title(title)
                .message(message.toString())
                .positive(AppText.OK, null)
                .show();
    }

    private void importTreeInBackground(final Uri tree) {
        final String rootId = DocumentsContract.getTreeDocumentId(tree);
        final AppRepository repository = new ViewModelProvider(this)
                .get(AppListModel.class).getAppRepository();
        final ImportResult result = new ImportResult();
        runBackground(AppText.Import.SCANNING_FOLDER, new BackgroundTask() {
            @Override
            public int run() throws Exception {
                File mrpDir = externalMrpDir();
                if (!mrpDir.exists() && !mrpDir.mkdirs()) {
                    throw new IOException(AppText.Import.CREATE_MRP_DIR_FAILED2);
                }
                File tmpDir = new File(getCacheDir(), "import_tree");
                if (!tmpDir.exists() && !tmpDir.mkdirs()) {
                    throw new IOException(AppText.Options.IMPORT_CACHE_FAILED);
                }
                copyTreeItems(tree, rootId, mrpDir, tmpDir, repository, 0, result);
                return result.mrpOk + result.jarOk + result.sisOk;
            }
        }, new TaskResult() {
            @Override
            public void onSuccess(int count) {
                showImportResult(result);
                refreshLibrary();
                if (!result.sisPackages.isEmpty()) {
                    // Installing SIS packages boots the Symbian core and may
                    // restart the app, so it runs after the MRP/JAR summary.
                    startSisInstall(result.sisPackages, result.sisNames,
                            new ArrayList<String>());
                }
            }
        });
    }

    private int copyTreeItems(Uri tree, String parentDocId, File mrpDir, File tmpDir,
                              AppRepository repository, int depth, ImportResult result) {
        if (depth > 16) {
            return 0;
        }
        int copied = 0;
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentDocId);
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(childrenUri, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
            }, null, null, null);
            if (cursor == null) {
                return 0;
            }
            while (cursor.moveToNext()) {
                String docId = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    copied += copyTreeItems(tree, docId, mrpDir, tmpDir, repository,
                            depth + 1, result);
                    continue;
                }
                if (TextUtils.isEmpty(name)) {
                    continue;
                }
                String lower = name.toLowerCase(Locale.ROOT);
                if (!lower.endsWith(".mrp") && !lower.endsWith(".jar")
                        && !lower.endsWith(".zip")
                        && !lower.endsWith(".sis") && !lower.endsWith(".sisx")) {
                    continue;
                }
                Uri fileUri = DocumentsContract.buildDocumentUriUsingTree(tree, docId);
                if (lower.endsWith(".mrp")) {
                    if (importTreeMrp(fileUri, name, mrpDir, result)) {
                        copied++;
                    }
                } else if (lower.endsWith(".zip")) {
                    if (importTreeZip(fileUri, name, mrpDir, tmpDir, result)) {
                        copied++;
                    }
                } else if (lower.endsWith(".sis") || lower.endsWith(".sisx")) {
                    if (importTreeSis(fileUri, name, tmpDir, result)) {
                        copied++;
                    }
                } else {
                    if (importTreeJar(fileUri, name, tmpDir, repository, result)) {
                        copied++;
                    }
                }
            }
        } catch (Exception e) {
            result.failed.add(AppText.Import.READ_FOLDER_FAILED + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return copied;
    }

    private boolean importTreeMrp(Uri fileUri, String name, File mrpDir, ImportResult result) {
        File dst = uniqueFile(mrpDir, sanitizeName(name));
        try {
            copyUri(fileUri, dst);
            MrpInfo info = MrpInfoReader.read(dst);
            if (!info.valid) {
                dst.delete();
                result.failed.add(name + AppText.Import.NOT_MRP_FILE);
                return false;
            }
            result.mrpOk++;
            return true;
        } catch (Exception e) {
            dst.delete();
            result.failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
            return false;
        }
    }

    private boolean importTreeZip(Uri fileUri, String name, File mrpDir, File tmpDir,
                                  ImportResult result) {
        File tmp = new File(tmpDir, "tree_" + System.nanoTime() + "_" + sanitizeName(name));
        try {
            copyUri(fileUri, tmp);
            ZipValidator.Result check = ZipValidator.validate(tmp);
            if (check != ZipValidator.Result.OK) {
                tmp.delete();
                result.failed.add(name + "（" + ZipValidator.message(check) + "）");
                return false;
            }
            File dst = new File(mrpDir, sanitizeName(name));
            copyFile(tmp, dst);
            tmp.delete();
            result.zipOk++;
            return true;
        } catch (Exception e) {
            tmp.delete();
            result.failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
            return false;
        }
    }

    private boolean importTreeSis(Uri fileUri, String name, File tmpDir, ImportResult result) {
        File tmp = new File(tmpDir, "tree_" + System.nanoTime() + "_" + sanitizeName(name));
        try {
            copyUri(fileUri, tmp);
            result.sisPackages.add(tmp);
            result.sisNames.add(name);
            result.sisOk++;
            return true;
        } catch (Exception e) {
            tmp.delete();
            result.failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
            return false;
        }
    }

    private boolean importTreeJar(Uri fileUri, String name, File tmpDir,
                                  AppRepository repository, ImportResult result) {        File tmp = new File(tmpDir, "tree_" + System.nanoTime() + "_" + sanitizeName(name));
        try {
            copyUri(fileUri, tmp);
            if (!isValidJar(tmp)) {
                tmp.delete();
                result.failed.add(name + AppText.Import.NOT_JAR_FILE);
                return false;
            }
            String[] installed = new String[1];
            String error = JarImportBridge.install(
                    tmp, getApplication(), repository, installed);
            tmp.delete();
            if (error != null) {
                result.failed.add(name + "（" + error + "）");
                return false;
            }
            if (installed[0] != null) {
                writeJarSourceName(new File(installed[0]), name);
                J2meDefaults.applyForImport(new File(installed[0]));
            }
            result.jarOk++;
            return true;
        } catch (Exception e) {
            tmp.delete();
            result.failed.add(name + AppText.Glue.READ_FAILED_PREFIX + e.getMessage() + "）");
            return false;
        }
    }

    private void restartApp() {
        try {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        } catch (Throwable ignored) {
        }
        finishAffinity();
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    private void handleDirectTree(final Uri tree) {
        final File dir = treeUriToFile(tree);
        if (dir == null || !dir.exists()) {
            new AlertDialog.Builder(this)
                    .setTitle(AppText.Import.NO_DIRECT_ACCESS)
                    .setMessage("当前文件提供器没有提供可直接使用的文件路径。\n"
                            + AppText.Import.FOLDER_ALTERNATIVE)
                    .setPositiveButton(AppText.Import.IMPORT_THIS_FOLDER, (dialog, which) -> importTreeInBackground(tree))
                    .setNegativeButton(AppText.CANCEL, null)
                    .show();
            return;
        }
        if (!dir.canRead()) {
            showDirectAccessDialog();
            return;
        }

        final List<File> found = new ArrayList<File>();
        collectMrps(dir, found, 0);
        if (found.isEmpty()) {
            Toast.makeText(this, AppText.Import.NO_MRP_IN_FOLDER,
                    Toast.LENGTH_LONG).show();
            return;
        }
        final String[] names = new String[found.size()];
        for (int i = 0; i < found.size(); i++) {
            File file = found.get(i);
            String relative = file.getAbsolutePath().substring(dir.getAbsolutePath().length());
            names[i] = (relative.startsWith(File.separator)
                    ? relative.substring(File.separator.length()) : relative)
                    + "\n" + formatSize(file.length());
        }
        new AlertDialog.Builder(this)
                .setTitle(AppText.Import.RUN_MRP_NO_COPY)
                .setItems(names, (dialog, which) -> dispatchDirectFile(
                        found.get(which), found.get(which).getName(), false))
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private File treeUriToFile(Uri tree) {
        try {
            if (!"com.android.externalstorage.documents".equals(tree.getAuthority())) {
                return null;
            }
            String docId = DocumentsContract.getTreeDocumentId(tree);
            int split = docId.indexOf(':');
            String volume = split >= 0 ? docId.substring(0, split) : docId;
            String relative = split >= 0 ? docId.substring(split + 1) : "";
            File root;
            if ("primary".equalsIgnoreCase(volume)) {
                root = Environment.getExternalStorageDirectory();
            } else {
                root = new File("/storage/" + volume);
            }
            File result = relative.isEmpty() ? root : new File(root, relative);
            return result.exists() ? result : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void collectMrps(File dir, List<File> out, int depth) {
        if (depth > 12 || out.size() >= 2000) {
            return;
        }
        for (File file : SafeFiles.list(dir).files) {
            if (file.isDirectory()) {
                collectMrps(file, out, depth + 1);
            } else if (file.getName().toLowerCase(Locale.ROOT).endsWith(".mrp")) {
                out.add(file);
            }
            if (out.size() >= 2000) {
                return;
            }
        }
    }

    private String queryDisplayName(Uri uri) {
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME},
                    null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    return cursor.getString(idx);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        String last = uri.getLastPathSegment();
        return last == null ? null : new File(last).getName();
    }

    private static void writeJarSourceName(File appDir, String name) {
        if (appDir == null || name == null || name.length() == 0) {
            return;
        }
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(new File(appDir, ".source_name"));
            out.write(name.getBytes("UTF-8"));
        } catch (Exception ignored) {
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static String readJarSourceName(File appDir) {
        File file = new File(appDir, ".source_name");
        if (!file.isFile()) {
            return "";
        }
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[512];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), "UTF-8").trim();
        } catch (Exception ignored) {
            return "";
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static String sanitizeName(String name) {
        if (TextUtils.isEmpty(name)) {
            return "imported.mrp";
        }
        return name.replace('/', '_').replace('\\', '_').replace('\0', '_');
    }

    private static File uniqueFile(File dir, String name) {
        File file = new File(dir, name);
        if (!file.exists()) {
            return file;
        }
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        for (int i = 1; i < 10000; i++) {
            file = new File(dir, base + " (" + i + ")" + ext);
            if (!file.exists()) {
                return file;
            }
        }
        return new File(dir, System.currentTimeMillis() + ext);
    }

    private void copyUri(Uri uri, File dst) throws IOException {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = getContentResolver().openInputStream(uri);
            if (in == null) {
                throw new IOException(AppText.Import.READ_FILE_FAILED2);
            }
            out = new FileOutputStream(dst);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                }
            }
            if (out != null) {
                try {
                    out.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Backup / restore
    // ------------------------------------------------------------------

    private void createBackup() {
        if (isEmulatorRunning()) {
            new AlertDialog.Builder(this)
                    .setTitle(AppText.Import.TIP)
                    .setMessage("MRP 正在运行，备份内容可能不完整。\n"
                            + AppText.Import.SUGGEST_EXIT_MRP)
                    .setPositiveButton(AppText.Import.CONTINUE_BACKUP, (dialog, which) -> startBackupPicker())
                    .setNegativeButton(AppText.CANCEL, null)
                    .show();
        } else {
            startBackupPicker();
        }
    }

    private void startBackupPicker() {
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, "mrpbox-backup-" + stamp + ".zip");
        try {
            startActivityForResult(intent, REQ_BACKUP_CREATE);
        } catch (Exception e) {
            Toast.makeText(this, AppText.Import.OPEN_SAVER_FAILED + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void restoreBackup() {
        if (isEmulatorRunning()) {
            new AlertDialog.Builder(this)
                    .setTitle(AppText.Import.EXIT_MRP_FIRST)
                    .setMessage(AppText.Import.RESTORE_EXIT_HINT
                            + AppText.Import.RESTORE_EXIT_HINT2)
                    .setPositiveButton(AppText.GOT_IT, null)
                    .show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(AppText.Import.RESTORE_BACKUP)
                .setMessage("恢复将覆盖当前游戏存档、MRP 文件、运行时文件和设置。\n"
                        + AppText.Import.CONTINUE_CONFIRM)
                .setPositiveButton(AppText.Import.CHOOSE_BACKUP_FILE, (dialog, which) -> {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    startActivityForResult(intent, REQ_RESTORE_OPEN);
                })
                .setNegativeButton(AppText.CANCEL, null)
                .show();
    }

    private void runBackup(final Uri uri) {
        runBackground(AppText.Import.CREATING_BACKUP, new BackgroundTask() {
            @Override
            public int run() throws Exception {
                BackupManager.Result result = BackupManager.createBackup(
                        MainActivity.this, uri, queryDisplayName(uri));
                lastMessage = AppText.Import.BACKED_UP + result.files + AppText.Glue.FILES_COUNT_PREFIX
                        + formatSize(result.bytes);
                if (result.skipped > 0) {
                    lastMessage += "\n跳过 " + result.skipped
                            + AppText.Import.NON_UTF8_ENTRIES;
                }
                return result.files;
            }
        }, new TaskResult() {
            @Override
            public void onSuccess(int count) {
                Toast.makeText(MainActivity.this, lastMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void runRestore(final Uri uri) {
        runBackground(AppText.Import.RESTORING, new BackgroundTask() {
            @Override
            public int run() throws Exception {
                BackupManager.Result result = BackupManager.restoreBackup(MainActivity.this, uri);
                AssetInstaller.install(MainActivity.this);
                lastMessage = AppText.Import.RESTORED + result.files + AppText.Glue.FILES_COUNT_PREFIX
                        + formatSize(result.bytes);
                if (result.note != null && result.note.length() > 0) {
                    lastMessage += "\n\n" + result.note;
                }
                return result.files;
            }
        }, new TaskResult() {
            @Override
            public void onSuccess(int count) {
                refreshLibrary();
                new AppDialog.Builder(MainActivity.this)
                        .title(AppText.Import.RESTORE_DONE)
                        .message(lastMessage + "\n\n需要重启应用以应用恢复的设置和数据目录。")
                        .cancelable(false)
                        .positive(AppText.Import.RESTART_APP, new Runnable() {
                            @Override
                            public void run() {
                                restartApp();
                            }
                        })
                        .show();
            }
        });
    }

    private boolean isEmulatorRunning() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) {
                return false;
            }
            String processName = getPackageName() + ":emu";
            for (ActivityManager.RunningAppProcessInfo info : am.getRunningAppProcesses()) {
                if (processName.equals(info.processName)) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Background task helpers
    // ------------------------------------------------------------------

    private interface BackgroundTask {
        int run() throws Exception;
    }

    private interface TaskResult {
        void onSuccess(int count);
    }

    private void runBackground(String message, final BackgroundTask task,
                               final TaskResult result) {
        dismissProgress();
        progress = new ProgressDialog(this);
        progress.setMessage(message);
        progress.setCancelable(false);
        progress.show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                int count = 0;
                Exception error = null;
                try {
                    count = task.run();
                } catch (Exception e) {
                    error = e;
                }
                final int finalCount = count;
                final Exception finalError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        dismissProgress();
                        if (finalError != null) {
                            ErrorDialog.show(MainActivity.this, AppText.OPERATION_FAILED, finalError);
                        } else {
                            result.onSuccess(finalCount);
                        }
                    }
                });
            }
        }).start();
    }

    private void dismissProgress() {
        if (progress != null) {
            try {
                progress.dismiss();
            } catch (Exception ignored) {
            }
            progress = null;
        }
    }
}
