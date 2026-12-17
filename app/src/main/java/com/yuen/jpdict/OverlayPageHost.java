package com.yuen.jpdict;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;

/** Single-Surface in-layer page stack mounted inside FloatingSearchView. */
final class OverlayPageHost {
    interface Page {
        View view();
        boolean handleBack();
        default void onResult(int req, int res, Intent data) {}
        default Bundle saveState() { return null; }
        default void onShow() {}
        default void onHide() {}
        default void onClose(boolean finishing) { onHide(); }
    }

    interface Host {
        LookupLinkActivity activity();
        void openRoute(String route);
        void experienceDrawer();
        void onEmpty();
    }

    static final class Snapshot {
        final ArrayList<String> routes = new ArrayList<>();
        final ArrayList<Bundle> states = new ArrayList<>();
    }

    private final ArrayList<String> routes = new ArrayList<>();
    private final ArrayList<Page> pages = new ArrayList<>();
    private LookupLinkActivity boundHost;
    private FrameLayout container;
    private Host host;
    private View exiting;

    static boolean supports(String route) {
        return FloatingSearchRoutes.PAGE_BUBBLE_SETTINGS.equals(route)
                || FloatingSearchRoutes.PAGE_SETTINGS.equals(route)
                || FloatingSearchRoutes.PAGE_DRAWER_MODE.equals(route)
                || FloatingSearchRoutes.PAGE_DICTIONARIES.equals(route)
                || isFiles(route);
    }

    private static boolean isFiles(String route) {
        return FloatingSearchRoutes.PAGE_FILES.equals(route)
                || (route != null && route.startsWith(FloatingSearchRoutes.PAGE_FILES + "/"));
    }

    boolean hasPage() { return !pages.isEmpty(); }
    boolean sameHost(Activity a) { return pages.isEmpty() || boundHost == a; }
    View topView() { return pages.isEmpty() ? null : pages.get(pages.size() - 1).view(); }

    Snapshot saveStack() {
        if (pages.isEmpty()) return null;
        Snapshot snap = new Snapshot();
        for (int i = 0; i < pages.size(); i++) {
            snap.routes.add(routes.get(i));
            snap.states.add(pages.get(i).saveState());
        }
        return snap;
    }

    boolean open(FrameLayout c, Host h, String route, Bundle saved) {
        LookupLinkActivity act = h == null ? null : h.activity();
        if (act == null) return false;
        cancelExiting();
        Page page = create(act, h, route, saved);
        if (page == null) return false;
        if (!pages.isEmpty()) {
            Page prev = pages.get(pages.size() - 1);
            prev.onHide(); prev.view().setVisibility(View.GONE);
        }
        container = c; host = h; boundHost = act;
        View v = page.view();
        v.setClickable(true); v.setFocusable(true);
        c.addView(v, new FrameLayout.LayoutParams(-1, -1));
        FloatingSearchPageActivity.applyPageInsets(v);
        routes.add(route); pages.add(page);
        page.onShow();
        return true;
    }

    boolean handleBack() {
        if (pages.isEmpty()) return false;
        if (pages.get(pages.size() - 1).handleBack()) return true;
        pop(true, true);
        if (!pages.isEmpty()) {
            Page next = pages.get(pages.size() - 1);
            next.view().setVisibility(View.VISIBLE); next.onShow();
        } else {
            boundHost = null;
            if (host != null) host.onEmpty();
        }
        return true;
    }

    void onResult(int req, int res, Intent data) {
        if (!pages.isEmpty()) pages.get(pages.size() - 1).onResult(req, res, data);
    }

    void clear() { clear(true); }

    void clear(boolean finishing) {
        cancelExiting();
        while (!pages.isEmpty()) pop(false, finishing);
        container = null; host = null; boundHost = null;
    }

    private void pop(boolean animate, boolean finishing) {
        routes.remove(routes.size() - 1);
        Page p = pages.remove(pages.size() - 1);
        p.onClose(finishing);
        View v = p.view(); v.animate().cancel();
        if (v instanceof FloatingSearchPageActivity.PageRoot) ((FloatingSearchPageActivity.PageRoot) v).exiting = true;
        if (animate && container != null && DrawerMotionController.animationsEnabled(v.getContext())) {
            cancelExiting(); exiting = v;
            v.setClickable(false); v.setFocusable(false);
            float shift = 32f * v.getResources().getDisplayMetrics().density;
            float target = v.getTranslationX() + (v.getTranslationX() < 0 ? -shift : shift);
            v.animate().translationX(target).alpha(0f).setDuration(110)
                    .setInterpolator(new PathInterpolator(0.16f, 1f, 0.3f, 1f))
                    .withEndAction(() -> { if (exiting == v) exiting = null; if (container != null) container.removeView(v); }).start();
        } else if (container != null) container.removeView(v);
    }

    private void cancelExiting() {
        if (exiting == null) return;
        View old = exiting; exiting = null;
        old.animate().cancel();
        if (container != null) container.removeView(old);
    }

    private Page create(LookupLinkActivity act, Host h, String route, Bundle saved) {
        ContextThemeWrapper themed = new ContextThemeWrapper(act,
                AppTheme.isDark() ? R.style.Theme_Jpdict_Page_Dark : R.style.Theme_Jpdict_Page);
        if (FloatingSearchRoutes.PAGE_BUBBLE_SETTINGS.equals(route)) {
            return FloatingBubbleSettingsActivity.mountPage(pageRoot(themed, "悬浮按钮", false, 44), themed, saved,
                    () -> { LookupLinkActivity a = h.activity(); if (a != null) a.launchForResult(() -> BubbleImagePickerActivity.launch(a)); },
                    () -> { LookupLinkActivity a = h.activity(); if (a != null) a.launchForResult(() -> BubbleSvgPickerActivity.launch(a)); });
        }
        if (FloatingSearchRoutes.PAGE_SETTINGS.equals(route)) {
            return new SearchSettingsPage(themed, pageRoot(themed, "设置", true, 48), new SearchSettingsPage.Host() {
                @Override public Activity activity() { return h.activity(); }
                @Override public void openPage(String target) { h.openRoute(target); }
                @Override public void openSystem(Intent intent) {
                    LookupLinkActivity a = h.activity();
                    if (a != null) a.launchForResult(() -> a.startActivity(intent));
                }
            });
        }
        if (FloatingSearchRoutes.PAGE_DRAWER_MODE.equals(route)) {
            return new DrawerModePage(themed, pageRoot(themed, "侧边栏模式", false, 48), h::experienceDrawer);
        }
        if (FloatingSearchRoutes.PAGE_DICTIONARIES.equals(route)) {
            return new DictionaryPage(themed, pageRoot(themed, "词库管理", false, 44), saved, new DictionaryPage.Host() {
                @Override public Activity activity() { return h.activity(); }
                @Override public void launch(Runnable run) { LookupLinkActivity a = h.activity(); if (a != null) a.launchForResult(run); }
            });
        }
        if (isFiles(route)) {
            String id = saved != null ? saved.getString(FloatingSearchRoutes.EXTRA_FILE_ID, "")
                    : route.startsWith(FloatingSearchRoutes.PAGE_FILES + "/")
                            ? route.substring(FloatingSearchRoutes.PAGE_FILES.length() + 1) : "";
            return new DrawerFilesPage(themed, pageRoot(themed, "本地文件", false, 48), id, () -> {
                LookupLinkActivity a = h.activity();
                if (a == null) return;
                try { a.launchForResult(() -> a.startActivityForResult(DrawerFilesActivity.pickerIntent(), DrawerFilesActivity.REQUEST_FILE)); }
                catch (RuntimeException error) { Toast.makeText(themed, "无法打开文件选择器", Toast.LENGTH_SHORT).show(); }
            });
        }
        return null;
    }

    private LinearLayout pageRoot(ContextThemeWrapper themed, String title, boolean close, int toolbarDp) {
        LinearLayout root = FloatingSearchPageActivity.createPageRoot(themed, title, close, toolbarDp, this::handleBack);
        AppTheme.observe(root, () -> themed.setTheme(
                AppTheme.isDark() ? R.style.Theme_Jpdict_Page_Dark : R.style.Theme_Jpdict_Page));
        return root;
    }
}
