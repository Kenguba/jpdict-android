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
    private OverlayPageHost.Page page;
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

    static final class PageRoot extends LinearLayout {
        boolean exiting;
        PageRoot(Context c) { super(c); setOrientation(VERTICAL); }
        @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
            return !exiting && super.dispatchTouchEvent(ev);
        }
    }

    static PageRoot createPageRoot(Context c, String title, boolean close, int toolbarHeightDp, Runnable onBack) {
        float d = c.getResources().getDisplayMetrics().density;
        PageRoot root = new PageRoot(c);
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
            @Override public void onBackStarted(BackEvent e) { View v = target.get(); if (v != null && v.getTranslationX() != 0) v.animate().cancel(); }
            @Override public void onBackProgressed(BackEvent e) {
                View v = target.get(); if (v == null) return;
                v.setTranslationX((e.getSwipeEdge() == BackEvent.EDGE_RIGHT ? -0.12f : 0.12f) * v.getWidth() * Math.max(0, Math.min(1, e.getProgress())));
            }
            @Override public void onBackCancelled() { resetSwipe(target.get()); }
            @Override public void onBackInvoked() { View v = target.get(); onBack.run(); if (v != null && v == target.get()) resetSwipe(v); }
        };
    }

    static void resetSwipe(View v) {
        if (v == null || v.getTranslationX() == 0) return;
        v.animate().translationX(0).setDuration(180).setInterpolator(new PathInterpolator(0.2f, 0, 0, 1)).start();
    }

    static void applyPageInsets(View view) {
        int l = view.getPaddingLeft(), t = view.getPaddingTop(), r = view.getPaddingRight(), b = view.getPaddingBottom();
        if (Build.VERSION.SDK_INT >= 30) {
            view.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + Math.max(bars.bottom, insets.getInsets(WindowInsets.Type.ime()).bottom));
                return WindowInsets.CONSUMED;
            });
            view.requestApplyInsets();
        } else if (view.getParent() instanceof FloatingSearchView) {
            int id = view.getResources().getIdentifier("status_bar_height", "dimen", "android");
            int status = id == 0 ? 0 : view.getResources().getDimensionPixelSize(id);
            view.setOnApplyWindowInsetsListener((v, insets) -> {
                int top = insets.getSystemWindowInsetTop();
                v.setPadding(l + insets.getSystemWindowInsetLeft(), t + (top > 0 ? top : status),
                        r + insets.getSystemWindowInsetRight(), b + insets.getSystemWindowInsetBottom());
                return insets;
            });
            view.requestApplyInsets();
        }
    }

    protected final void mountPage(OverlayPageHost.Page p) { page = p; setContentView(p.view()); }
    @Override public void setContentView(View view) { super.setContentView(view); root = view; applyPageInsets(view); }

    @Override protected void onResume() { super.onResume(); if (page != null) page.onShow(); }
    @Override protected void onPause() { if (page != null) page.onHide(); super.onPause(); }
    @Override protected void onSaveInstanceState(Bundle s) {
        Bundle b = page == null ? null : page.saveState();
        if (b != null) s.putAll(b);
        super.onSaveInstanceState(s);
    }
    @Override protected void onActivityResult(int q, int r, Intent d) {
        super.onActivityResult(q, r, d);
        if (page != null) page.onResult(q, r, d);
    }
    @Override public void onBackPressed() {
        if (page != null && page.handleBack()) return;
        FloatingSearchRoutes.finishPage(this);
    }

    @Override protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        FloatingSearchRoutes.onPageBackground(this);
    }

    @Override protected void onDestroy() {
        if (page != null) page.onClose(isFinishing());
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
