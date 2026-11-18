package com.mrpbox.emulator;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Environment;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dual-pane resource pack importer.
 *
 * <p>The left pane lists ZIP files (folders stay visible for navigation), the
 * right pane defaults to the configured mythroad directory and receives the
 * extracted content.  Tapping a ZIP on the left imports it into the right
 * pane.  Long-pressing any item opens the copy/move/rename/delete menu.</p>
 */
public class FileManagerActivity extends Activity {
    private static final int REQ_STORAGE = 7001;

    private int BG;
    private int CARD;
    private int TEXT;
    private int SUB;
    private int MUTED;
    private int ACCENT;
    private int ACCENT_SOFT;
    private int AMBER_TEXT;
    private int AMBER_SOFT;
    private int DIVIDER;
    private int PATH_LEFT;
    private int PATH_RIGHT;

    private final File[] panes = new File[2];
    private int active = 0;

    private final ListView[] lists = new ListView[2];
    private final TextView[] pathViews = new TextView[2];
    private final TextView[] statusViews = new TextView[2];
    private final ArrayAdapter<File>[] adapters = new ArrayAdapter[2];
    private TextView dataLabelView;
    private TextView dataPathView;
    private TextView dataWarningView;
    private boolean builtDarkTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        builtDarkTheme = AppTheme.isDark(this);
        applyThemeColors();
        AppTheme.applySystemBars(this);
        panes[0] = defaultLeftPane();
        panes[1] = DataPaths.getMythroad(this);
        setContentView(buildLayout());
        refreshAll();
    }

    private void applyThemeColors() {
        AppTheme.Palette p = AppTheme.palette(this);
        BG = p.bg;
        CARD = p.card;
        TEXT = p.text;
        SUB = p.sub;
        MUTED = p.muted;
        ACCENT = p.accent;
        ACCENT_SOFT = p.accentSoft;
        AMBER_TEXT = p.warnText;
        AMBER_SOFT = p.warnBg;
        DIVIDER = p.divider;
        PATH_LEFT = p.dark ? 0xFFA9B3C1 : 0xFF42526E;
        PATH_RIGHT = p.dark ? 0xFFD9B27A : 0xFF7A6036;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (builtDarkTheme != AppTheme.isDark(this)) {
            recreate();
            return;
        }
        refreshAll();
    }

    @Override
    public void onBackPressed() {
        File dir = panes[active];
        File parent = dir == null ? null : dir.getParentFile();
        if (parent != null && parent.isDirectory()) {
            up(active);
        } else if (active != 0) {
            setActive(0);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_STORAGE) {
            refreshAll();
        }
    }

    private File defaultLeftPane() {
        if (StoragePermission.hasAccess(this)) {
            File root = Environment.getExternalStorageDirectory();
            if (root != null && root.isDirectory()) {
                return root;
            }
        }
        return DataPaths.getExternalRoot(this);
    }

    @SuppressWarnings("unchecked")
    private View buildLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(),
                    0, insets.getSystemWindowInsetBottom());
            return insets;
        });

        root.addView(buildHeader(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams dataParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dataParams.setMargins(dp(12), dp(8), dp(12), 0);
        root.addView(buildDataCard(), dataParams);

        LinearLayout panesLayout = new LinearLayout(this);
        panesLayout.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams panesParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        panesParams.setMargins(dp(12), dp(8), dp(12), dp(6));
        root.addView(panesLayout, panesParams);

        for (int i = 0; i < 2; i++) {
            final int index = i;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(cardBackground());
            card.setClipToOutline(true);

            LinearLayout header = new LinearLayout(this);
            header.setOrientation(LinearLayout.VERTICAL);
            header.setPadding(dp(10), dp(8), dp(10), dp(8));
            header.setBackgroundColor(i == 0 ? ACCENT_SOFT : AMBER_SOFT);

            TextView role = new TextView(this);
            role.setText(i == 0 ? AppText.Files.SOURCE_ZIP : AppText.Files.TARGET_MYTHROAD);
            role.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
            role.setTypeface(Typeface.DEFAULT_BOLD);
            role.setTextColor(i == 0 ? ACCENT : AMBER_TEXT);
            header.addView(role, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView path = new TextView(this);
            path.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10);
            path.setSingleLine(true);
            path.setEllipsize(TextUtils.TruncateAt.START);
            path.setTextColor(i == 0 ? PATH_LEFT : PATH_RIGHT);
            path.setPadding(0, dp(2), 0, 0);
            header.addView(path, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.addView(header, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            ListView list = new ListView(this);
            list.setDivider(new android.graphics.drawable.ColorDrawable(DIVIDER));
            list.setDividerHeight(dp(1));
            list.setBackgroundColor(Color.TRANSPARENT);
            list.setPadding(dp(2), dp(2), dp(2), dp(2));
            list.setClipToPadding(false);
            list.setFastScrollEnabled(true);
            card.addView(list, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            TextView status = new TextView(this);
            status.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10);
            status.setTextColor(MUTED);
            status.setPadding(dp(10), dp(6), dp(10), dp(8));
            card.addView(status, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            cardParams.setMargins(i == 0 ? 0 : dp(4), 0, i == 0 ? dp(4) : 0, 0);
            panesLayout.addView(card, cardParams);

            pathViews[i] = path;
            lists[i] = list;
            statusViews[i] = status;
            ArrayAdapter<File> adapter = new FileAdapter(this, new ArrayList<File>());
            adapters[i] = adapter;
            list.setAdapter(adapter);
            list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    File item = adapters[index].getItem(position);
                    if (item == null) {
                        return;
                    }
                    setActive(index);
                    if (item.isDirectory()) {
                        enter(index, item);
                    } else if (index == 0) {
                        startImport(item);
                    } else {
                        showItemMenu(index, item);
                    }
                }
            });
            list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
                @Override
                public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                    File item = adapters[index].getItem(position);
                    if (item != null) {
                        setActive(index);
                        showItemMenu(index, item);
                    }
                    return true;
                }
            });
            list.setOnTouchListener((v, event) -> {
                setActive(index);
                return false;
            });
        }

        root.addView(buildToolbar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return root;
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(CARD);
        header.setPadding(dp(10), dp(10), dp(14), dp(10));

        TextView back = new TextView(this);
        back.setText("←");
        back.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 24);
        back.setTextColor(ACCENT);
        back.setGravity(Gravity.CENTER);
        back.setPadding(dp(10), 0, dp(14), 0);
        back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(AppText.IMPORT_RESOURCE);
        title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTextColor(TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titles.addView(title);
        TextView subtitle = new TextView(this);
        subtitle.setText(AppText.Files.ZIP_HINT);
        subtitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
        subtitle.setTextColor(SUB);
        subtitle.setPadding(0, dp(2), 0, 0);
        titles.addView(subtitle);
        header.addView(titles, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(CARD);
        wrapper.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View line = new View(this);
        line.setBackgroundColor(DIVIDER);
        wrapper.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return wrapper;
    }

    private View buildDataCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBackground());
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setOnClickListener(v -> {
            if (!StoragePermission.hasAccess(this)) {
                StoragePermission.request(this, REQ_STORAGE);
            }
        });

        dataLabelView = new TextView(this);
        dataLabelView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13);
        dataLabelView.setTextColor(TEXT);
        dataLabelView.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(dataLabelView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dataPathView = new TextView(this);
        dataPathView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10);
        dataPathView.setTextColor(SUB);
        dataPathView.setSingleLine(true);
        dataPathView.setEllipsize(TextUtils.TruncateAt.START);
        dataPathView.setPadding(0, dp(3), 0, 0);
        card.addView(dataPathView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dataWarningView = new TextView(this);
        dataWarningView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11);
        dataWarningView.setTextColor(AMBER_TEXT);
        dataWarningView.setPadding(0, dp(6), 0, 0);
        dataWarningView.setVisibility(View.GONE);
        card.addView(dataWarningView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private View buildToolbar() {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(CARD);

        View line = new View(this);
        line.setBackgroundColor(DIVIDER);
        wrapper.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(8), dp(8), dp(10));

        bar.addView(toolbarButton(AppText.Files.BACK_HOME, true, v -> goHome()), toolbarParams(1.25f, 8));
        bar.addView(toolbarButton(AppText.Files.PREVIOUS_PAGE, false, v -> up(active)), toolbarParams(1f, 4));
        bar.addView(toolbarButton(AppText.Files.NEW_FOLDER, false, v -> newFolder()), toolbarParams(1.15f, 4));
        bar.addView(toolbarButton(AppText.REFRESH, false, v -> refreshAll()), toolbarParams(0.8f, 8));

        wrapper.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return wrapper;
    }

    private TextView toolbarButton(String text, boolean primary, View.OnClickListener listener) {
        TextView button = new TextView(this);
        button.setText(text);
        button.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(primary ? Color.WHITE : ACCENT);
        button.setBackground(UiKit.rounded(this,
                primary ? ACCENT : ACCENT_SOFT, AppDimens.RADIUS_M));
        button.setClickable(true);
        button.setOnClickListener(listener);
        return button;
    }

    private LinearLayout.LayoutParams toolbarParams(float weight, int marginDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, dp(44), weight);
        params.setMargins(dp(marginDp), 0, dp(marginDp), 0);
        return params;
    }

    private GradientDrawable cardBackground() {
        return UiKit.roundedStroke(this, CARD, AppDimens.RADIUS_L, DIVIDER);
    }

    private void goHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void setActive(int index) {
        active = index;
        updateHeaders();
    }

    private void enter(int index, File dir) {
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        panes[index] = dir;
        refresh(index);
    }

    private void up(int index) {
        File current = panes[index];
        File parent = current == null ? null : current.getParentFile();
        if (parent != null && parent.isDirectory()) {
            panes[index] = parent;
            refresh(index);
        }
    }

    private void refreshAll() {
        if (dataLabelView != null) {
            dataLabelView.setText(AppText.Files.DATA_DIR + DataPaths.label(this));
        }
        if (dataPathView != null) {
            dataPathView.setText(DataPaths.getRoot(this).getAbsolutePath());
        }
        if (dataWarningView != null) {
            boolean access = StoragePermission.hasAccess(this);
            dataWarningView.setVisibility(access ? View.GONE : View.VISIBLE);
            dataWarningView.setText(AppText.Files.NO_PERMISSION_HINT);
        }
        refresh(0);
        refresh(1);
        updateHeaders();
    }

    private void refresh(int index) {
        File dir = panes[index];
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        List<File> entries = FileOps.list(dir);
        if (index == 0) {
            List<File> filtered = new ArrayList<>();
            for (File file : entries) {
                if (file.isDirectory()
                        || file.getName().toLowerCase(Locale.US).endsWith(".zip")) {
                    filtered.add(file);
                }
            }
            entries = filtered;
        }
        adapters[index].clear();
        adapters[index].addAll(entries);
        adapters[index].notifyDataSetChanged();
        pathViews[index].setText(dir.getAbsolutePath());
        statusViews[index].setText((index == active ? "▶ " : "")
                + entries.size() + AppText.Files.ITEM_SUFFIX + (index == active ? AppText.Files.OPERATION_BAR : ""));
    }

    private void updateHeaders() {
        for (int i = 0; i < 2; i++) {
            boolean selected = i == active;
            int normal = i == 0 ? PATH_LEFT : PATH_RIGHT;
            int highlight = i == 0 ? ACCENT : AMBER_TEXT;
            pathViews[i].setTextColor(selected ? highlight : normal);
            pathViews[i].getPaint().setFakeBoldText(selected);
            pathViews[i].invalidate();
            statusViews[i].setTextColor(selected ? highlight : MUTED);
        }
    }

    private void startImport(final File zip) {
        final ZipValidator.Result result = ZipValidator.validate(zip);
        if (result != ZipValidator.Result.OK) {
            new AlertDialog.Builder(this)
                    .setTitle(AppText.Files.RESOURCE_IMPORT_FAILED)
                    .setMessage(ZipValidator.message(result))
                    .setPositiveButton(AppText.OK, null)
                    .show();
            return;
        }
        final File target = panes[1];
        if (target == null || !target.isDirectory()) {
            toast(AppText.Files.RIGHT_DIR_INVALID);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(AppText.IMPORT_RESOURCE)
                .setMessage("将 \"" + zip.getName() + "\" 解压到右侧目录：\n"
                        + target.getAbsolutePath()
                        + "\n\n“合并”会跳过已存在的文件；“覆盖”会重新解压并替换同名文件。")
                .setNegativeButton(AppText.Files.MERGE_SKIP, (d, w) -> doImport(zip, target, false))
                .setPositiveButton(AppText.Files.OVERWRITE, (d, w) -> doImport(zip, target, true))
                .show();
    }

    private void doImport(final File zip, final File target, final boolean overwrite) {
        runTask(AppText.Files.EXTRACTING, () -> {
            ResourcePack.Stats stats = new ResourcePack.Stats();
            Throwable failure = null;
            try {
                stats = ResourcePack.importZipFile(this, zip, target, overwrite, null);
            } catch (Exception e) {
                failure = e;
            }
            final ResourcePack.Stats result = stats;
            final Throwable error = failure;
            runOnUiThread(() -> {
                refresh(1);
                refresh(0);
                if (error != null) {
                    ErrorDialog.show(this, AppText.IMPORT_FAILED, error);
                    return;
                }
                if (result.imported > 0) {
                    String message = AppText.Files.IMPORTED + result.imported + AppText.Files.FILES_SUFFIX;
                    if (result.skipped > 0) {
                        message += AppText.Files.SKIPPED_SUFFIX + result.skipped + AppText.Files.SKIPPED_FILES_SUFFIX;
                    }
                    if (result.failed > 0) {
                        message += AppText.Files.FAILED_SUFFIX + result.failed + AppText.Glue.COUNT_SUFFIX;
                    }
                    toast(message);
                } else if (result.skipped > 0) {
                    new AppDialog.Builder(this)
                            .title(AppText.Files.RESOURCE_EXISTS)
                            .message(AppText.Files.RESOURCE_EXISTS_HINT
                                    + result.skipped + " 个文件。\n\n"
                                    + AppText.Files.RESOURCE_OVERWRITE_HINT)
                            .positive(AppText.GOT_IT, null)
                            .show();
                } else {
                    new AppDialog.Builder(this)
                            .title(AppText.Files.NOTHING_TO_IMPORT)
                            .message(AppText.Files.RESOURCE_EMPTY_HINT)
                            .positive(AppText.GOT_IT, null)
                            .show();
                }
            });
        });
    }

    private void showItemMenu(final int index, final File file) {
        final int other = 1 - index;
        final String[] items = {AppText.Files.COPY_TO_OTHER, AppText.Files.MOVE_TO_OTHER, AppText.Files.RENAME, AppText.DELETE, AppText.DETAILS};
        AppDialog.showActions(this, file.getName(), AppText.Files.FILE_OPERATION, items,
                new AppDialog.OnChoice() {
                    @Override
                    public void onChoice(int which) {
                        switch (which) {
                            case 0:
                                transfer(index, other, file, false);
                                break;
                            case 1:
                                transfer(index, other, file, true);
                                break;
                            case 2:
                                rename(index, file);
                                break;
                            case 3:
                                delete(index, file);
                                break;
                            case 4:
                                details(file);
                                break;
                            default:
                                break;
                        }
                    }
                });
    }

    private void transfer(final int index, final int other, final File file, final boolean move) {
        final File destDir = panes[other];
        if (destDir == null || !destDir.isDirectory()) {
            toast(AppText.Files.OTHER_DIR_INVALID);
            return;
        }
        runTask(move ? AppText.Files.MOVING : AppText.Files.COPYING, () -> {
            File target = FileOps.uniqueTarget(destDir, file.getName());
            boolean done = move ? FileOps.move(file, target) : FileOps.copy(file, target);
            final boolean ok = done;
            runOnUiThread(() -> {
                refresh(index);
                refresh(other);
                if (ok) {
                    toast(move ? AppText.Files.MOVED : AppText.Files.COPIED);
                } else {
                    AppErrors.report(FileManagerActivity.this, AppText.OPERATION_FAILED,
                            (move ? AppText.Files.MOVE_FAILED : AppText.Files.COPY_FAILED) + file.getName());
                }
            });
        });
    }

    private void rename(final int index, final File file) {
        AppDialog.showInput(this, AppText.Files.RENAME, AppText.Files.RENAME_HINT,
                file.getName(), AppText.Files.NAME, new AppDialog.OnInput() {
                    @Override
                    public void onInput(String text) {
                        String name = text == null ? "" : text.trim();
                        if (name.length() == 0 || name.contains("/")) {
                            AppErrors.report(FileManagerActivity.this, AppText.Files.RENAME_FAILED,
                                    AppText.Files.INVALID_NAME + name);
                            return;
                        }
                        File target = new File(file.getParentFile(), name);
                        if (target.exists()) {
                            AppErrors.report(FileManagerActivity.this, AppText.Files.RENAME_FAILED,
                                    AppText.Files.SAME_NAME_EXISTS + name);
                            return;
                        }
                        if (file.renameTo(target)) {
                            refresh(index);
                        } else {
                            AppErrors.report(FileManagerActivity.this, AppText.Files.RENAME_FAILED,
                                    AppText.Files.RENAME_FILE_FAILED + file.getName());
                        }
                    }
                });
    }

    private void delete(final int index, final File file) {
        AppDialog.showConfirm(this, AppText.Files.DELETE_FILE,
                AppText.Files.CONFIRM_DELETE + file.getName() + AppText.Files.DELETE_SUFFIX, AppText.DELETE,
                new Runnable() {
                    @Override
                    public void run() {
                        runTask(AppText.Files.DELETING, () -> {
                            FileOps.delete(file);
                            runOnUiThread(() -> {
                                refresh(index);
                                toast(AppText.Files.DELETED);
                            });
                        });
                    }
                });
    }

    private void details(File file) {
        String text = AppText.Files.PATH + file.getAbsolutePath()
                + "\n类型：" + (file.isDirectory() ? AppText.Files.FOLDER : AppText.Files.FILE)
                + "\n大小：" + FileOps.formatSize(FileOps.size(file))
                + "\n修改时间：" + FileOps.formatTime(file.lastModified());
        new AlertDialog.Builder(this)
                .setTitle(AppText.DETAILS)
                .setMessage(text)
                .setPositiveButton(AppText.OK, null)
                .show();
    }

    private void newFolder() {
        final int index = active;
        final File dir = panes[index];
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        AppDialog.showInput(this, AppText.Files.NEW_FOLDER, AppText.Files.CREATE_FOLDER_HINT,
                "", AppText.Files.FOLDER_NAME, new AppDialog.OnInput() {
                    @Override
                    public void onInput(String text) {
                        String name = text == null ? "" : text.trim();
                        if (name.length() == 0 || name.contains("/")) {
                            AppErrors.report(FileManagerActivity.this, AppText.Files.CREATE_FOLDER_FAILED,
                                    AppText.Files.INVALID_NAME + name);
                            return;
                        }
                        File target = new File(dir, name);
                        if (target.exists()) {
                            AppErrors.report(FileManagerActivity.this, AppText.Files.CREATE_FOLDER_FAILED,
                                    AppText.Files.SAME_NAME_EXISTS + name);
                            return;
                        }
                        if (target.mkdirs()) {
                            refresh(index);
                        } else {
                            AppErrors.report(FileManagerActivity.this, AppText.Files.CREATE_FOLDER_FAILED,
                                    AppText.Files.CREATE_FOLDER_FAILED2 + name);
                        }
                    }
                });
    }

    private void runTask(String message, Runnable work) {
        final ProgressDialog dialog = new ProgressDialog(this);
        dialog.setMessage(message);
        dialog.setCancelable(false);
        dialog.show();
        new Thread(() -> {
            try {
                work.run();
            } finally {
                runOnUiThread(dialog::dismiss);
            }
        }, "mrpbox-file-task").start();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** Two-line row with a type chip, matching the app's card style. */
    private final class FileAdapter extends ArrayAdapter<File> {
        private final FileManagerActivity host;

        FileAdapter(FileManagerActivity host, List<File> items) {
            super(host, 0, items);
            this.host = host;
        }

        private static final class Holder {
            final TextView title;
            final TextView subtitle;
            final TextView chip;

            Holder(TextView title, TextView subtitle, TextView chip) {
                this.title = title;
                this.subtitle = subtitle;
                this.chip = chip;
            }
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            Holder holder;
            if (convertView instanceof LinearLayout && convertView.getTag() instanceof Holder) {
                row = (LinearLayout) convertView;
                holder = (Holder) convertView.getTag();
            } else {
                row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(host.dp(12), host.dp(9), host.dp(12), host.dp(9));
                row.setBackgroundColor(Color.TRANSPARENT);

                LinearLayout texts = new LinearLayout(host);
                texts.setOrientation(LinearLayout.VERTICAL);
                TextView title = new TextView(host);
                title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
                title.setTextColor(TEXT);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                TextView subtitle = new TextView(host);
                subtitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10);
                subtitle.setTextColor(SUB);
                subtitle.setSingleLine(false);
                subtitle.setMaxLines(2);
                subtitle.setEllipsize(TextUtils.TruncateAt.END);
                subtitle.setPadding(0, host.dp(2), 0, 0);
                texts.addView(title);
                texts.addView(subtitle);
                row.addView(texts, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView chip = new TextView(host);
                chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9);
                chip.setTypeface(Typeface.DEFAULT_BOLD);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(host.dp(7), host.dp(2), host.dp(7), host.dp(2));
                LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                chipParams.setMargins(host.dp(8), 0, 0, 0);
                row.addView(chip, chipParams);

                holder = new Holder(title, subtitle, chip);
                row.setTag(holder);
            }

            File file = getItem(position);
            if (file == null) {
                return row;
            }
            boolean dir = file.isDirectory();
            String name = file.getName().toLowerCase(Locale.US);
            boolean zip = name.endsWith(".zip");
            holder.title.setText(dir ? file.getName() + "/" : file.getName());
            if (dir) {
                holder.subtitle.setText(AppText.Files.CLICK_TO_ENTER);
            } else {
                holder.subtitle.setText(FileOps.formatSize(file.length()) + " · "
                        + FileOps.formatTime(file.lastModified()));
            }
            if (dir) {
                holder.chip.setText(AppText.Files.FOLDER);
                setChip(holder.chip, ACCENT_SOFT, ACCENT);
            } else if (zip) {
                holder.chip.setText("ZIP");
                setChip(holder.chip, AMBER_SOFT, AMBER_TEXT);
            } else {
                holder.chip.setText(AppText.Files.FILE);
                setChip(holder.chip, 0xFFF1F4F8, SUB);
            }
            return row;
        }

        private void setChip(TextView chip, int color, int textColor) {
            chip.setBackground(UiKit.rounded(host, color, 7));
            chip.setTextColor(textColor);
        }
    }
}
