package com.yuen.jpdict;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

/** Native library page using the existing floating-page route and lifecycle. */
public final class DictionaryActivity extends FloatingSearchPageActivity {
    private DictionaryPage page;
    private final TextView[] tabButtons = new TextView[2];

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        page = new DictionaryPage(this, createPage("词库管理", false, 44), state, new DictionaryPage.Host() {
            @Override public Activity activity() { return DictionaryActivity.this; }
            @Override public void launch(Runnable run) { run.run(); }
        });
        System.arraycopy(page.tabButtons, 0, tabButtons, 0, 2);
        mountPage(page);
    }

    @Override protected void onUserLeaveHint() { if (page == null || !page.picking) super.onUserLeaveHint(); }
    @Override protected void onStart() { super.onStart(); if (page != null) page.onStart(getIntent()); }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); if (page != null) page.onStart(intent); }
    @Override protected void onStop() { if (page != null) page.onStop(); super.onStop(); }
}

final class DictionaryPage implements OverlayPageHost.Page {
    interface Host {
        Activity activity();
        void launch(Runnable run);
    }

    private static final int FILES = 201, TREE = 202, BACKUP = 203, RESTORE = 204;
    private final Context ctx;
    private final LinearLayout root, content;
    private final Host host;
    private final DictionaryRepository repository;
    private final DictionaryOperation operations;
    private final ScrollView scroll;
    final TextView[] tabButtons = new TextView[2];
    private TextView status;
    private DictionaryListView libraries;
    private String expandedId, filter = "", replaceId;
    private boolean copy = true, fullBackup, downloads, started, wasStarted, refreshPending, closed;
    boolean picking;
    private int pageGeneration;
    private AlertDialog activeDialog;
    private DictionaryBrowseDialog activeBrowse;

    DictionaryPage(Context ctx, LinearLayout root, Bundle state, Host host) {
        this.ctx = ctx; this.root = root; this.host = host;
        repository = DictionaryRepository.get(ctx);
        operations = DictionaryOperation.get(ctx);
        if (state != null) {
            copy = state.getBoolean("copy", true); picking = state.getBoolean("picking");
            fullBackup = state.getBoolean("full"); replaceId = state.getString("replace");
            downloads = state.getBoolean("downloads"); expandedId = state.getString("expanded");
            filter = state.getString("filter", "");
        }
        int edge = ctx.getResources().getConfiguration().screenWidthDp <= 355 ? 8 : 16;
        LinearLayout tabs = new LinearLayout(ctx);
        tabs.setPadding(dp(edge), 0, dp(edge), 0);
        for (String tab : new String[]{"已安装", "词库下载"}) {
            TextView button = text(tab, 16, 0xff007aff); button.setGravity(Gravity.CENTER);
            button.setPadding(0, 0, 0, 0); button.setIncludeFontPadding(false);
            button.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            button.setBackgroundResource(R.drawable.dictionary_tab);
            tabButtons[tab.equals("已安装") ? 0 : 1] = button;
            tabs.addView(button, new LinearLayout.LayoutParams(0, dp(36), 1));
            button.setOnClickListener(v -> { if (!closed) { downloads = tab.equals("词库下载"); refresh(); } });
        }
        root.addView(tabs);
        View tabLine = new View(ctx); AppTheme.background(tabLine, 0x66e6e8eb);
        AppTheme.observe(tabLine, () -> tabLine.setVisibility(AppTheme.isDark() ? View.INVISIBLE : View.VISIBLE));
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, dp(1));
        lineParams.leftMargin = dp(edge); lineParams.rightMargin = dp(edge);
        root.addView(tabLine, lineParams);
        scroll = new ScrollView(ctx); scroll.setVerticalScrollBarEnabled(false); scroll.setPadding(dp(edge), dp(4), dp(edge), 0);
        content = new LinearLayout(ctx); content.setOrientation(LinearLayout.VERTICAL); scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        refresh();
    }

    @Override public View view() { return root; }
    @Override public boolean handleBack() { return libraries != null && libraries.cancelDrag(); }

    void onStart(Intent intent) {
        boolean refreshOnReturn = wasStarted; started = wasStarted = true;
        operations.attach(host.activity(), this);
        if (intent != null && intent.getBooleanExtra("show_dictionary_progress", false)) {
            intent.removeExtra("show_dictionary_progress"); operations.restore();
        }
        if (refreshOnReturn) { refreshPending = false; refresh(); }
    }

    void onStop() { started = false; operations.background(this); }

    @Override public void onShow() {
        if (closed) return;
        started = true;
        operations.attach(host.activity(), this);
        if (refreshPending) { refreshPending = false; refresh(); }
    }

    @Override public void onHide() {
        started = false;
        refreshPending = true;
        if (libraries != null) libraries.cancelDrag();
        dismissModals();
        InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
    }

    @Override public void onClose(boolean finishing) {
        closed = true;
        onHide();
        operations.detach(this, finishing);
    }

    @Override public Bundle saveState() {
        Bundle state = new Bundle();
        state.putBoolean("copy", copy); state.putBoolean("picking", picking); state.putBoolean("full", fullBackup);
        state.putString("expanded", expandedId); state.putString("filter", filter);
        state.putString("replace", replaceId); state.putBoolean("downloads", downloads);
        return state;
    }

    @Override public void onResult(int request, int result, Intent data) {
        if (closed) return;
        picking = false;
        if (result != Activity.RESULT_OK || data == null) return;
        if (request == BACKUP || request == RESTORE) {
            Uri uri = data.getData(); if (uri == null) return;
            runOperation(() -> {
                if (request == BACKUP) DictionaryBackup.write(repository, uri, fullBackup, operations::progress);
                else DictionaryBackup.restore(repository, uri, operations::progress);
            }); return;
        }
        List<Uri> uris = new ArrayList<>();
        if (data.getClipData() != null) for (int i = 0; i < data.getClipData().getItemCount(); i++) uris.add(data.getClipData().getItemAt(i).getUri());
        else if (data.getData() != null) uris.add(data.getData());
        for (Uri uri : uris) {
            try { ctx.getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (SecurityException error) { if (!copy) { report(new java.io.IOException("文件提供方不允许持久授权，请选择内部导入")); return; } }
        }
        String id = replaceId; boolean copyFiles = copy;
        List<DictionaryRepository.Document> files = new ArrayList<>();
        DictionaryRepository backend = repository;
        if (request == TREE) runOperation(() -> files.addAll(backend.scanTree(uris.get(0))),
                page -> page.chooseTreeBooks(files, copyFiles, id));
        else runOperation(() -> {
            for (Uri uri : uris) files.add(repository.document(uri, ""));
            repository.install(files, copyFiles, id, operations::progress);
        });
    }

    private Activity liveHost() {
        Activity act = host.activity();
        return !closed && act != null && !act.isFinishing() && !act.isDestroyed() ? act : null;
    }

    private void dismissModals() {
        if (activeDialog != null) { activeDialog.dismiss(); activeDialog = null; }
        if (activeBrowse != null) { activeBrowse.dismiss(); activeBrowse = null; }
    }

    private AppTheme.DialogBuilder dialogBuilder() {
        Activity act = liveHost();
        return act == null ? null : new AppTheme.DialogBuilder(act);
    }

    private void showDialog(AlertDialog dialog) {
        if (closed) return;
        dismissModals(); activeDialog = dialog;
        dialog.setOnDismissListener(d -> { if (activeDialog == d) activeDialog = null; });
        dialog.show();
    }

    private int dp(int value) { return Math.round(value * ctx.getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size, int color) {
        TextView t = new TextView(ctx); t.setText(value); t.setTextSize(size); AppTheme.text(t, color);
        t.setPadding(dp(14), dp(12), dp(14), dp(12)); return t;
    }
    private LinearLayout card() {
        LinearLayout card = new LinearLayout(ctx); card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable background = new AppTheme.Shape(); background.setColor(AppTheme.CARD); background.setCornerRadius(dp(20));
        card.setBackground(background); LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2); params.bottomMargin = dp(12);
        card.setLayoutParams(params); return card;
    }
    private void action(LinearLayout parent, String label, Runnable action) {
        TextView row = text(label, 15, AppTheme.BLUE); row.setMinimumHeight(dp(48));
        row.setOnClickListener(v -> { if (!closed) action.run(); }); parent.addView(row);
    }

    private void refresh() {
        if (closed) return;
        for (int i = 0; i < tabButtons.length; i++) {
            boolean selected = downloads == (i == 1);
            tabButtons[i].setSelected(selected);
            AppTheme.text(tabButtons[i], selected ? 0xff007aff : 0xff5c687d);
        }
        int generation = ++pageGeneration;
        content.removeAllViews(); status = text("正在读取词库…", 14, AppTheme.MUTED); content.addView(status);
        if (downloads) {
            repository.execute(() -> {
                List<DictionaryCatalog.Package> catalog = DictionaryCatalog.load(ctx);
                root.post(() -> {
                    if (closed || !downloads || pageGeneration != generation) return;
                    status.setText("示例目录 · 当前不提供真实下载");
                    for (DictionaryCatalog.Package p : catalog) {
                        LinearLayout c = card(); c.addView(text(p.name, 17, AppTheme.INK));
                        c.addView(text(p.description + "\n" + p.publisher + " · " + p.version + "\n" + p.mode + " · " + p.license.optString("name"), 13, AppTheme.MUTED));
                        action(c, p.mode == DictionaryCatalog.Mode.PREVIEW ? "演示词库 · 不可下载" : "下载器尚未接入", () -> info("词库下载", "当前仅预览目录元数据，不发出下载请求，也不会生成安装记录。"));
                        content.addView(c);
                    }
                });
            }, this::report);
        } else repository.execute(() -> {}, error -> {
            if (closed || downloads || pageGeneration != generation) return;
            if (error != null) { report(error); return; }
            installed();
        });
    }

    private void installed() {
        int position = scroll.getScrollY();
        content.removeAllViews();
        LinearLayout search = new LinearLayout(ctx); search.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new AppTheme.Shape(); bg.setColor(0xffe8ebef); bg.setCornerRadius(dp(14)); search.setBackground(bg);
        search.setPadding(dp(12), 0, dp(8), 0);
        SearchIconView magnifier = new SearchIconView(ctx, SearchIconView.Kind.SEARCH); magnifier.setColor(0xff80858d);
        search.addView(magnifier, new LinearLayout.LayoutParams(dp(21), dp(21)));
        EditText field = new EditText(ctx); AppTheme.input(field); field.setSingleLine(); field.setTextSize(14); field.setHint("搜索已安装的词库"); field.setText(filter);
        AppTheme.background(field, android.graphics.Color.TRANSPARENT); field.setPadding(dp(9), 0, dp(4), 0); field.setContentDescription("搜索已安装的词库");
        search.addView(field, new LinearLayout.LayoutParams(0, dp(40), 1));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(-1, -2); searchLp.bottomMargin = dp(8); content.addView(search, searchLp);
        LinearLayout actions = new LinearLayout(ctx);
        shortcut(actions, "导入本地词库", "MDX / MDD 及配套资源", SearchIconView.Kind.IMPORT, () -> chooseImport(null));
        shortcut(actions, "存储与迁移", "存储、备份与恢复", SearchIconView.Kind.DATABASE, this::migration);
        content.addView(actions);
        LinearLayout reorderHint = new LinearLayout(ctx); reorderHint.setGravity(Gravity.CENTER_VERTICAL);
        reorderHint.setPadding(dp(6), dp(12), dp(6), dp(12));
        SearchIconView reorder = new SearchIconView(ctx, SearchIconView.Kind.REORDER); reorder.setColor(0xffa4a7ad);
        reorderHint.addView(reorder, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView hint = text("长按卡片或右侧手柄拖动排序", 11, 0xff90959d); hint.setPadding(dp(8), 0, 0, 0);
        reorderHint.addView(hint); content.addView(reorderHint);
        renderLibraries();
        field.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { if (!closed) { filter = s.toString(); renderLibraries(); } }
            public void afterTextChanged(Editable s) {}
        });
        scroll.post(() -> { if (!closed) scroll.scrollTo(0, position); });
    }

    private void shortcut(LinearLayout parent, String title, String subtitle, SearchIconView.Kind kind, Runnable run) {
        LinearLayout tile = card(); tile.setOrientation(LinearLayout.HORIZONTAL); tile.setGravity(Gravity.CENTER_VERTICAL); tile.setPadding(dp(9), dp(12), dp(6), dp(12));
        SearchIconView icon = new SearchIconView(ctx, kind); icon.setColor(AppTheme.BLUE); tile.addView(icon, new LinearLayout.LayoutParams(dp(25), dp(28)));
        LinearLayout labels = new LinearLayout(ctx); labels.setOrientation(LinearLayout.VERTICAL); labels.setPadding(dp(7), 0, 0, 0);
        TextView heading = text(title, 13, AppTheme.INK); heading.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD); heading.setPadding(0, 0, 0, dp(4)); labels.addView(heading);
        TextView note = text(subtitle, 9, AppTheme.MUTED); note.setPadding(0, 0, 0, 0); labels.addView(note); tile.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1); if (parent.getChildCount() > 0) lp.leftMargin = dp(8); parent.addView(tile, lp);
        tile.setOnClickListener(v -> { if (!closed) run.run(); });
    }

    private void renderLibraries() {
        if (libraries != null) content.removeView(libraries);
        if (status != null) content.removeView(status);
        libraries = new DictionaryListView(ctx, scroll, this::saveOrder);
        content.addView(libraries);
        int count = 0;
        for (DictionaryRepository.Dictionary d : repository.list()) {
            if (!d.name.toLowerCase(Locale.ROOT).contains(filter.trim().toLowerCase(Locale.ROOT))) continue;
            count++;
            DictionaryCardView card = new DictionaryCardView(ctx, d, new DictionaryCardView.Actions() {
                public void toggleDetails(DictionaryCardView c) {
                    if (closed || libraries.isDragging()) return;
                    AutoTransition transition = new AutoTransition(); transition.setDuration(180); TransitionManager.beginDelayedTransition(libraries, transition);
                    expandedId = c.isOpen() ? null : c.dictionary.id;
                    for (DictionaryCardView row : libraries.cards()) row.setOpen(row.dictionary.id.equals(expandedId));
                }
                public void enable(DictionaryCardView c, boolean value) {
                    repository.execute(() -> repository.enable(d.id, value), error -> { report(error); if (!closed && error != null) c.restoreEnabled(!value); });
                }
                public void expandLookup(DictionaryCardView c, boolean value) {
                    repository.execute(() -> repository.setLookupExpanded(d.id, value), error -> { report(error); if (!closed && error != null) c.restoreExpanded(!value); });
                }
                public void rename(DictionaryCardView c) { if (!closed) renameDictionary(d); }
                public void files(DictionaryCardView c) { if (!closed) manageFiles(d); }
                public void browse(DictionaryCardView c) {
                    if (liveHost() == null) return;
                    dismissModals();
                    activeBrowse = new DictionaryBrowseDialog(ctx, repository, d);
                    activeBrowse.show();
                }
                public void uninstall(DictionaryCardView c) { if (!closed) uninstallDictionary(d); }
                public void drag(DictionaryCardView c) { if (!closed) libraries.start(c); }
                public void move(DictionaryCardView c, int direction) { if (!closed) moveDictionary(d, direction); }
            });
            card.setOpen(d.id.equals(expandedId)); libraries.add(card);
        }
        if (count == 0) { status = text(repository.list().isEmpty() ? "尚未安装词库，可导入 MDX、MDD 及配套资源文件。" : "没有匹配的词库", 14, AppTheme.MUTED); content.addView(status); }
    }

    private void saveOrder(List<String> visibleOrder) {
        // Filtering keeps hidden libraries in place; only reorder the visible slots.
        List<String> order = new ArrayList<>(); int index = 0;
        for (DictionaryRepository.Dictionary d : repository.list()) order.add(visibleOrder.contains(d.id) ? visibleOrder.get(index++) : d.id);
        DictionaryListView savingList = libraries; savingList.setSaving(true);
        repository.execute(() -> repository.reorder(order), error -> { savingList.setSaving(false); report(error); if (error != null) refresh(); });
    }

    private void moveDictionary(DictionaryRepository.Dictionary d, int direction) {
        List<String> ids = new ArrayList<>(); for (DictionaryRepository.Dictionary f : repository.list()) ids.add(f.id);
        int index = ids.indexOf(d.id), target = index + direction;
        if (target >= 0 && target < ids.size()) { Collections.swap(ids, index, target); repository.execute(() -> repository.reorder(ids), error -> { report(error); if (error == null) refresh(); }); }
    }

    private void renameDictionary(DictionaryRepository.Dictionary d) {
        AppTheme.DialogBuilder builder = dialogBuilder(); if (builder == null) return;
        EditText name = new EditText(ctx); AppTheme.input(name); name.setText(d.name); name.setSingleLine(); name.setSelectAllOnFocus(true);
        AlertDialog dialog = builder.setTitle("重命名词库").setView(name).setPositiveButton("保存", null).create();
        dialog.setOnShowListener(x -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v ->
                repository.execute(() -> repository.rename(d.id, name.getText().toString()), error -> { report(error); if (error == null) { dialog.dismiss(); refresh(); } })));
        showDialog(dialog);
    }

    private void manageFiles(DictionaryRepository.Dictionary d) {
        choices("文件管理", new String[]{"查看文件与状态", "更新 / 替换 / 重新关联", "复制到内部存储", "向上移动", "向下移动"}, (dialog, which) -> {
            if (which == 0) {
                StringBuilder files = new StringBuilder(d.status + "\nID: " + d.id + "\n");
                for (DictionaryRepository.Document f : d.files) files.append('\n').append(f.path).append("\n").append(f.uri);
                info(d.name, files.toString());
            } else if (which == 1) chooseImport(d.id);
            else if (which == 2) {
                if (d.storage == DictionaryRepository.StorageMode.APP_PRIVATE) info("存储", "此词典已在 JPDict 内部存储。");
                else runOperation(() -> repository.install(d.files, true, d.id, operations::progress));
            } else moveDictionary(d, which == 3 ? -1 : 1);
        });
    }

    private void uninstallDictionary(DictionaryRepository.Dictionary d) {
        AppTheme.DialogBuilder builder = dialogBuilder(); if (builder == null) return;
        showDialog(builder.setTitle(d.storage == DictionaryRepository.StorageMode.APP_PRIVATE ? "删除内部词库副本？" : "解除词库关联？")
                .setMessage(d.storage == DictionaryRepository.StorageMode.APP_PRIVATE ? "将删除 JPDict 内部文件，原始外部文件保持不变。" : "仅删除安装记录，不删除原始外部文件。")
                .setPositiveButton("确定", (x, y) -> runOperation(() -> repository.delete(d))).setNegativeButton("取消", null).create());
    }

    private void pick(Intent intent, int req) {
        Activity act = liveHost(); if (act == null) return;
        picking = true;
        try { host.launch(() -> act.startActivityForResult(intent, req)); }
        catch (RuntimeException error) { picking = false; Toast.makeText(ctx, "无法打开文件选择器", Toast.LENGTH_SHORT).show(); }
    }

    private void chooseImport(String id) {
        if (operations.running()) { info("操作进行中", "当前操作正在后台继续，点按进度浮球查看。"); return; }
        replaceId = id;
        choices("词库存储位置", new String[]{"导入到 JPDict（独立内部副本）", "外部直接读取（保留 URI 授权）"}, (d, which) -> {
            copy = which == 0;
            choices("选择词库", new String[]{"选择文件（MDX / MDD / JS / CSS / 字体）", "选择整个词典文件夹（包含子目录）"}, (x, y) -> {
                Intent intent = new Intent(y == 0 ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT_TREE);
                if (y == 0) intent.setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                pick(intent, y == 0 ? FILES : TREE);
            });
        });
    }

    private void migration() {
        choices("存储与迁移", new String[]{"完整备份（包含内部词库文件）", "轻量备份（仅清单与设置）", "恢复备份"}, (dialog, which) -> {
            fullBackup = which == 0;
            Intent intent = new Intent(which == 2 ? Intent.ACTION_OPEN_DOCUMENT : Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip");
            if (which != 2) intent.putExtra(Intent.EXTRA_TITLE, "jpdict-dictionaries-" + (fullBackup ? "full" : "light") + ".zip");
            pick(intent, which == 2 ? RESTORE : BACKUP);
        });
    }

    private void choices(String title, String[] labels, android.content.DialogInterface.OnClickListener select) {
        AppTheme.DialogBuilder builder = dialogBuilder(); if (builder == null) return;
        LinearLayout panel = new LinearLayout(ctx); panel.setOrientation(LinearLayout.VERTICAL);
        TextView heading = text(title, 16, AppTheme.INK); heading.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        heading.setIncludeFontPadding(false); heading.setPadding(dp(8), dp(2), dp(8), dp(8)); panel.addView(heading);
        AlertDialog dialog = builder.create(); dialog.setView(panel, 0, 0, 0, 0);
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView row = text(labels[i], 14, 0xff34373b); row.setIncludeFontPadding(false);
            row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(8), dp(10), dp(8), dp(10)); row.setMinimumHeight(dp(44));
            android.util.TypedValue feedback = new android.util.TypedValue(); ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, feedback, true);
            row.setBackgroundResource(feedback.resourceId); panel.addView(row);
            row.setOnClickListener(v -> { dialog.dismiss(); select.onClick(dialog, index); });
        }
        dialog.setCanceledOnTouchOutside(true); showDialog(dialog);
    }

    private void chooseTreeBooks(List<DictionaryRepository.Document> files, boolean copyFiles, String id) {
        AppTheme.DialogBuilder builder = dialogBuilder(); if (builder == null) return;
        List<DictionaryRepository.Document> books = new ArrayList<>();
        for (DictionaryRepository.Document f : files) if (f.path.toLowerCase(Locale.ROOT).endsWith(".mdx")) books.add(f);
        if (books.isEmpty()) { report(new java.io.IOException("所选文件夹中没有 MDX 词库")); return; }
        if (books.size() == 1) { runOperation(() -> repository.install(files, copyFiles, id, operations::progress)); return; }
        String[] names = new String[books.size()]; boolean[] checked = new boolean[books.size()];
        for (int i = 0; i < names.length; i++) names[i] = books.get(i).path;
        AlertDialog dialog = builder.setTitle(id == null ? "选择要安装的词库" : "选择要替换的词库（一本）")
                .setMultiChoiceItems(names, checked, (d, which, value) -> checked[which] = value)
                .setPositiveButton("导入及配套资源", null).setNegativeButton("取消", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            List<DictionaryRepository.Document> selected = new ArrayList<>(); int count = 0;
            for (DictionaryRepository.Document f : files) if (!f.path.toLowerCase(Locale.ROOT).endsWith(".mdx")) selected.add(f);
            for (int i = 0; i < checked.length; i++) if (checked[i]) { selected.add(books.get(i)); count++; }
            if (count == 0 || (id != null && count != 1)) {
                Toast.makeText(ctx, id == null ? "请至少选择一本词库" : "替换时请选择一本词库", Toast.LENGTH_SHORT).show(); return;
            }
            dialog.dismiss(); runOperation(() -> repository.install(selected, copyFiles, id, operations::progress));
        }));
        showDialog(dialog);
    }

    private void runOperation(DictionaryRepository.Work work) { runOperation(work, null); }
    private void runOperation(DictionaryRepository.Work work, DictionaryOperation.PageContinuation after) {
        Activity act = liveHost(); if (act == null) return;
        android.content.SharedPreferences prefs = ctx.getSharedPreferences("DictionaryActivity", Context.MODE_PRIVATE);
        if (android.os.Build.VERSION.SDK_INT >= 33
                && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                && !prefs.getBoolean("operation_notification_requested", false)) {
            prefs.edit().putBoolean("operation_notification_requested", true).apply();
            host.launch(() -> act.requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 205));
        }
        java.lang.ref.WeakReference<DictionaryPage> ref = new java.lang.ref.WeakReference<>(this);
        operations.start(act, this, repository, work, error -> {
            DictionaryPage page = ref.get();
            if (page == null || page.closed || !page.started) return;
            page.refresh();
        }, after);
    }

    private void report(Exception error) {
        if (error != null) info("词库操作失败", error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage());
    }

    private void info(String title, String message) {
        AppTheme.DialogBuilder builder = dialogBuilder(); if (builder == null) return;
        showDialog(builder.setTitle(title).setMessage(message).setPositiveButton("关闭", null).create());
    }
}
