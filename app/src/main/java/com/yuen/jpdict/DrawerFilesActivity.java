package com.yuen.jpdict;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** File library and document reader; local search itself stays in the drawer. */
public final class DrawerFilesActivity extends FloatingSearchPageActivity {
    static final int REQUEST_FILE = 43;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        String initial = state != null ? state.getString(FloatingSearchRoutes.EXTRA_FILE_ID, "")
                : getIntent().getStringExtra(FloatingSearchRoutes.EXTRA_FILE_ID);
        mountPage(new DrawerFilesPage(this, createPage("本地文件", false), initial, () -> {
            try { startActivityForResult(pickerIntent(), REQUEST_FILE); }
            catch (RuntimeException error) { Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show(); }
        }));
    }

    static Intent pickerIntent() {
        return new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[]{"text/plain", "text/markdown", "text/csv", "application/json"})
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
    }
}

final class DrawerFilesPage implements OverlayPageHost.Page {
    private final Context ctx;
    private final LinearLayout root, content;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private String selectedId;
    private AlertDialog deleteDialog;
    private volatile boolean closed;

    DrawerFilesPage(Context ctx, LinearLayout root, String initialId, Runnable pickFile) {
        this.ctx = ctx; this.root = root; this.selectedId = initialId == null ? "" : initialId;
        ScrollView scroll = new ScrollView(ctx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setPadding(dp(16), dp(8), dp(16), dp(16));
        content = new LinearLayout(ctx);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView add = label("添加文本文件", 15, AppTheme.BLUE);
        add.setGravity(android.view.Gravity.CENTER);
        add.setBackground(shape(AppTheme.SOFT));
        add.setOnClickListener(v -> { if (!closed) pickFile.run(); });
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(-1, dp(44));
        addParams.setMargins(dp(16), 0, dp(16), dp(8));
        root.addView(add, addParams);
        loadFiles();
    }

    @Override public View view() { return root; }

    @Override public boolean handleBack() {
        if (selectedId.isEmpty()) return false;
        selectedId = ""; loadFiles(); return true;
    }

    @Override public Bundle saveState() {
        Bundle s = new Bundle(); s.putString(FloatingSearchRoutes.EXTRA_FILE_ID, selectedId); return s;
    }

    @Override public void onResult(int request, int result, Intent data) {
        if (closed || worker.isShutdown() || request != DrawerFilesActivity.REQUEST_FILE || result != Activity.RESULT_OK || data == null) return;
        Uri uri = data.getData();
        worker.execute(() -> {
            try {
                DrawerSearchFileRepository.importDocument(ctx, uri);
                root.post(() -> { if (!closed) { selectedId = ""; loadFiles(); } });
            } catch (IOException error) {
                root.post(() -> { if (!closed) Toast.makeText(ctx, error.getMessage(), Toast.LENGTH_LONG).show(); });
            }
        });
    }

    @Override public void onClose(boolean finishing) {
        closed = true;
        if (deleteDialog != null) { deleteDialog.dismiss(); deleteDialog = null; }
        worker.shutdownNow();
    }

    private void loadFiles() {
        if (closed || worker.isShutdown()) return;
        worker.execute(() -> {
            List<DrawerSearchFileRepository.Document> files = DrawerSearchFileRepository.load(ctx);
            root.post(() -> {
                if (closed) return;
                content.removeAllViews();
                DrawerSearchFileRepository.Document document = null;
                for (DrawerSearchFileRepository.Document file : files) {
                    if (file.id.equals(selectedId)) document = file;
                }
                if (document != null) {
                    TextView title = label(document.name, 17, AppTheme.INK);
                    title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                    content.addView(title);
                    TextView body = label(document.content.isEmpty() ? "（空文件）" : document.content, 14, AppTheme.INK);
                    body.setTextIsSelectable(true);
                    body.setLineSpacing(dp(4), 1f);
                    body.setPadding(0, dp(12), 0, dp(12));
                    content.addView(body);
                    return;
                }
                TextView note = label("文件会保存在本机，抽屉搜索可检索文件名和正文。", 13, AppTheme.MUTED);
                note.setPadding(dp(4), 0, dp(4), dp(12));
                content.addView(note);
                if (files.isEmpty()) content.addView(label("尚未添加文本文件", 14, AppTheme.MUTED));
                for (DrawerSearchFileRepository.Document file : files) {
                    LinearLayout row = new LinearLayout(ctx);
                    row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(14), dp(12), dp(10), dp(12));
                    row.setBackground(shape(AppTheme.CARD));
                    TextView name = label(file.name, 15, AppTheme.INK);
                    name.setMaxLines(2);
                    row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
                    row.setContentDescription("文本文件：" + file.name);
                    row.setOnClickListener(v -> { if (!closed) { selectedId = file.id; loadFiles(); } });
                    SearchIconView delete = new SearchIconView(ctx, SearchIconView.Kind.CLOSE);
                    delete.setPadding(dp(11), dp(11), dp(11), dp(11));
                    delete.setContentDescription("删除文件：" + file.name);
                    delete.setOnClickListener(v -> {
                        if (closed) return;
                        if (deleteDialog != null) deleteDialog.dismiss();
                        deleteDialog = new AppTheme.DialogBuilder(ctx)
                                .setMessage("删除本机文件“" + file.name + "”？")
                                .setNegativeButton("取消", null)
                                .setPositiveButton("删除", (dialog, which) -> {
                                    if (closed || worker.isShutdown()) return;
                                    worker.execute(() -> {
                                        boolean removed = DrawerSearchFileRepository.delete(ctx, file.id);
                                        root.post(() -> {
                                            if (closed) return;
                                            if (!removed) Toast.makeText(ctx, "删除失败，请重试", Toast.LENGTH_SHORT).show();
                                            loadFiles();
                                        });
                                    });
                                }).create();
                        deleteDialog.show();
                    });
                    row.addView(delete, new LinearLayout.LayoutParams(dp(44), dp(44)));
                    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
                    params.bottomMargin = dp(6);
                    content.addView(row, params);
                }
            });
        });
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(ctx);
        view.setText(text); view.setTextSize(size); AppTheme.text(view, color);
        view.setIncludeFontPadding(false);
        return view;
    }

    private GradientDrawable shape(int color) {
        GradientDrawable background = new AppTheme.Shape();
        background.setColor(color); background.setCornerRadius(dp(18));
        return background;
    }

    private int dp(float value) { return Math.round(value * ctx.getResources().getDisplayMetrics().density); }
}
