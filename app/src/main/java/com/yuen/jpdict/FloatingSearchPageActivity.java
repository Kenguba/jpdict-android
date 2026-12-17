package com.yuen.jpdict;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.window.*;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared lifecycle handling for pages opened from the floating search host. */
abstract class FloatingSearchPageActivity extends Activity {
    private BroadcastReceiver pageSessionReceiver;
    private OnBackInvokedCallback pageBack;
    private View root;
    private boolean finishing;
    @Override protected void onCreate(Bundle state) {
        AppTheme.prepare(this);
        super.onCreate(state);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        pageSessionReceiver = FloatingSearchRoutes.pageSessionReceiver(this);
        FloatingSearchRoutes.registerPageSessionReceiver(this, pageSessionReceiver);
        FloatingSearchRoutes.noAnim(this);
        if (Build.VERSION.SDK_INT >= 33) {
            pageBack = Build.VERSION.SDK_INT >= 34 ? swipeBack(() -> finishing ? null : root, this::onBackPressed) : this::onBackPressed;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, pageBack);
        }
    }
    protected final LinearLayout createPage(String title, boolean close) {
        return createPage(title, close, 48);
    }
    protected final LinearLayout createPage(String title, boolean close, int toolbarHeightDp) {
        AppTheme.window(this, AppTheme.PAGE);
        return createPageRoot(this, title, close, toolbarHeightDp, this::onBackPressed);
    }

    static LinearLayout createPageRoot(Context c, String title, boolean close, int toolbarHeightDp, Runnable onBack) {
        float d = c.getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        AppTheme.background(root, AppTheme.PAGE);
        LinearLayout toolbar = new LinearLayout(c);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(Math.round(6 * d), 0, Math.round(16 * d), 0);
        SearchIconView back = new SearchIconView(c, close ? SearchIconView.Kind.CLOSE : SearchIconView.Kind.BACK);
        int p11 = Math.round(11 * d), p44 = Math.round(44 * d);
        back.setPadding(p11, p11, p11, p11);
        back.setContentDescription(close ? "关闭设置" : "返回");
        back.setOnClickListener(v -> onBack.run());
        toolbar.addView(back, new LinearLayout.LayoutParams(p44, p44));
        TextView label = new TextView(c);
        label.setText(title);
        AppTheme.text(label, AppTheme.INK);
        label.setTextSize(17);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setIncludeFontPadding(false);
        label.setPadding(Math.round(6 * d), 0, 0, 0);
        toolbar.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, Math.round(toolbarHeightDp * d)));
        return root;
    }

    boolean beginFinish() { if (finishing) return false; finishing = true; return true; }
    interface ViewTarget { View get(); }
    @android.annotation.SuppressLint("NewApi")
    static OnBackInvokedCallback swipeBack(ViewTarget target, Runnable onBack) {
        return new OnBackAnimationCallback() {
            @Override public void onBackStarted(BackEvent e) {
PerfProbe.swS(e.getSwipeEdge()); // PERF-PROBE
            View v = target.get(); if (v != null && v.getTranslationX() != 0) v.animate().cancel(); }
            @Override public void onBackProgressed(BackEvent e) {
                View v = target.get(); if (v == null) return;
                v.setTranslationX((e.getSwipeEdge() == BackEvent.EDGE_RIGHT ? -0.12f : 0.12f) * v.getWidth() * Math.max(0, Math.min(1, e.getProgress())));
PerfProbe.swP(v.getTranslationX()); // PERF-PROBE
            }
            @Override public void onBackCancelled() {
PerfProbe.swE("SWIPE_CANCEL"); // PERF-PROBE
            resetSwipe(target.get()); }
            @Override public void onBackInvoked() {
PerfProbe.swE("SWIPE_INVOKED"); // PERF-PROBE
            View v = target.get(); onBack.run(); if (v != null && v == target.get()) resetSwipe(v); }
        };
    }

    static void resetSwipe(View v) {
        if (v == null || v.getTranslationX() == 0) return;
        v.animate().translationX(0).setDuration(180).setInterpolator(new PathInterpolator(0.2f, 0, 0, 1)).start();
    }

    static void applyPageInsets(View view) {
        if (Build.VERSION.SDK_INT < 30) return;
        int l = view.getPaddingLeft(), t = view.getPaddingTop(), r = view.getPaddingRight(), b = view.getPaddingBottom();
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + Math.max(bars.bottom, insets.getInsets(WindowInsets.Type.ime()).bottom));
            return WindowInsets.CONSUMED;
        });
        view.requestApplyInsets();
    }

    @Override public void setContentView(View view) { super.setContentView(view); root = view; applyPageInsets(view); }

    @Override protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        FloatingSearchRoutes.onPageBackground(this);
    }

    @Override protected void onDestroy() {
        if (root != null) root.animate().cancel();
        if (Build.VERSION.SDK_INT >= 33 && pageBack != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(pageBack);
            pageBack = null;
        }
        if (pageSessionReceiver != null) {
            try { unregisterReceiver(pageSessionReceiver); }
            catch (RuntimeException ignored) {}
            pageSessionReceiver = null;
        }
        super.onDestroy();
    }
}
