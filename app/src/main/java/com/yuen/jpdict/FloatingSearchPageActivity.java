package com.yuen.jpdict;

import android.app.Activity;
import android.content.BroadcastReceiver;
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
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0);
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0);
        }
        PerfProbe.e2(this);
        if (Build.VERSION.SDK_INT >= 33) {
            pageBack = Build.VERSION.SDK_INT >= 34 ? swipeBack() : this::onBackPressed;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, pageBack);
        }
    }
    protected final LinearLayout createPage(String title, boolean close) {
        return createPage(title, close, 48);
    }
    protected final LinearLayout createPage(String title, boolean close, int toolbarHeightDp) {
        AppTheme.window(this, AppTheme.PAGE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        AppTheme.background(root, AppTheme.PAGE);
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(pageDp(6), 0, pageDp(16), 0);
        SearchIconView back = new SearchIconView(this,
                close ? SearchIconView.Kind.CLOSE : SearchIconView.Kind.BACK);
        back.setPadding(pageDp(11), pageDp(11), pageDp(11), pageDp(11));
        back.setContentDescription(close ? "关闭设置" : "返回");
        back.setOnClickListener(v -> onBackPressed());
        toolbar.addView(back, new LinearLayout.LayoutParams(pageDp(44), pageDp(44)));
        TextView label = new TextView(this);
        label.setText(title);
        AppTheme.text(label, AppTheme.INK);
        label.setTextSize(17);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setIncludeFontPadding(false);
        label.setPadding(pageDp(6), 0, 0, 0);
        toolbar.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, pageDp(toolbarHeightDp)));
        return root;
    }

    private int pageDp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    boolean beginFinish() { if (finishing) return false; finishing = true; return true; }
    View pageRoot() { return root; }
    @android.annotation.SuppressLint("NewApi") private OnBackInvokedCallback swipeBack() {
        return new OnBackAnimationCallback() {
            @Override public void onBackStarted(BackEvent e) { PerfProbe.swipeStart(FloatingSearchPageActivity.this, e.getSwipeEdge()); if (root != null && root.getTranslationX() != 0) root.animate().cancel(); }
            @Override public void onBackProgressed(BackEvent e) {
                if (root == null || finishing) return;
                float p = Math.max(0, Math.min(1, e.getProgress()));
                root.setTranslationX((e.getSwipeEdge() == BackEvent.EDGE_RIGHT ? -0.12f : 0.12f) * root.getWidth() * p);
            }
            @Override public void onBackCancelled() { resetSwipe(); }
            @Override public void onBackInvoked() { onBackPressed(); if (!isFinishing() && !finishing) resetSwipe(); }
        };
    }

    private void resetSwipe() {
        if (root == null || root.getTranslationX() == 0) return;
        root.animate().translationX(0).setDuration(180).setInterpolator(new PathInterpolator(0.2f, 0, 0, 1)).start();
    }

    @Override public void setContentView(View view) {
        super.setContentView(view);
        root = view;
        notifySearchAfterFirstFrame(view);
        if (Build.VERSION.SDK_INT < 30) return;
        int left = view.getPaddingLeft(), top = view.getPaddingTop();
        int right = view.getPaddingRight(), bottom = view.getPaddingBottom();
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            int keyboard = insets.getInsets(WindowInsets.Type.ime()).bottom;
            v.setPadding(left + bars.left, top + bars.top, right + bars.right,
                    bottom + Math.max(bars.bottom, keyboard));
            return WindowInsets.CONSUMED;
        });
        view.requestApplyInsets();
    }

    private void notifySearchAfterFirstFrame(View view) {
        Intent route = getIntent();
        String req = route == null ? null : route.getStringExtra(FloatingSearchRoutes.EXTRA_PAGE_REQUEST);
        if (req == null || req.isEmpty()) return;
        FloatingSearchRoutes.afterFrameCommit(view, () -> {
            Intent c = getIntent();
            if (isFinishing() || isDestroyed() || c == null || !req.equals(c.getStringExtra(FloatingSearchRoutes.EXTRA_PAGE_REQUEST))) return;
            Intent shown = new Intent(this, FloatingService.class).setAction(FloatingSearchRoutes.ACTION_PAGE_READY)
                    .putExtra(FloatingSearchRoutes.EXTRA_PAGE_REQUEST, req);
            if (c.hasExtra(FloatingService.EXTRA_HOST_SESSION)) shown.putExtra(FloatingService.EXTRA_HOST_SESSION, c.getStringExtra(FloatingService.EXTRA_HOST_SESSION));
            if (!FloatingService.dispatchDirect(shown)) FloatingSearchRoutes.startService(this, shown);
        });
    }

    @Override protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        FloatingSearchRoutes.onPageBackground(this);
    }

    @Override public void onWindowFocusChanged(boolean focused) { super.onWindowFocusChanged(focused); PerfProbe.pageFocus(this, focused, root); }
    @Override public void onEnterAnimationComplete() { super.onEnterAnimationComplete(); PerfProbe.e2EnterAnimDone(this); }
    @Override protected void onPause() { PerfProbe.pageEvent("PAGE_PAUSE", this); super.onPause(); }
    @Override protected void onStop() { PerfProbe.pageEvent("PAGE_STOP", this); super.onStop(); }

    @Override protected void onDestroy() {
        PerfProbe.pageEvent("PAGE_DESTROY", this);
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
