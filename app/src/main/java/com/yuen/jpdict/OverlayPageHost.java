package com.yuen.jpdict;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import java.util.ArrayList;

/** Single-Surface in-layer page stack mounted inside FloatingSearchView. */
final class OverlayPageHost {
    interface Page {
        View view();
        boolean handleBack();
        default void onResult(int req, int res, Intent data) {}
        default Bundle saveState() { return null; }
        default void onClose() {}
    }

    private final ArrayList<String> routes = new ArrayList<>();
    private final ArrayList<Page> pages = new ArrayList<>();
    private FrameLayout container;
    private Runnable onEmpty;

    static boolean supports(String route) { return FloatingSearchRoutes.PAGE_BUBBLE_SETTINGS.equals(route); }
    boolean hasPage() { return !pages.isEmpty(); }
    View topView() { return pages.isEmpty() ? null : pages.get(pages.size() - 1).view(); }
    String topRoute() { return routes.isEmpty() ? null : routes.get(routes.size() - 1); }
    Bundle saveTopState() { return pages.isEmpty() ? null : pages.get(pages.size() - 1).saveState(); }

    boolean open(FrameLayout c, LookupLinkActivity host, String route, Bundle saved, Runnable emptyAction) {
        Page page = create(host, route, saved);
        if (page == null) return false;
        container = c; onEmpty = emptyAction;
        View v = page.view();
        v.setClickable(true); v.setFocusable(true);
long pT5=PerfProbe.n(); // PERF-PROBE
        c.addView(v, new FrameLayout.LayoutParams(-1, -1));
        FloatingSearchPageActivity.applyPageInsets(v);
        routes.add(route); pages.add(page);
PerfProbe.s("T5_ADD",pT5); PerfProbe.f(v,"T6_FRM"); // PERF-PROBE
        return true;
    }

    boolean handleBack() {
        if (pages.isEmpty()) return false;
        Page top = pages.get(pages.size() - 1);
        if (top.handleBack()) return true;
PerfProbe.exit("overlay"); // PERF-PROBE
        pop();
        if (pages.isEmpty() && onEmpty != null) onEmpty.run();
        return true;
    }

    void onResult(int req, int res, Intent data) {
        if (!pages.isEmpty()) pages.get(pages.size() - 1).onResult(req, res, data);
    }

    void clear() {
        while (!pages.isEmpty()) pop();
        container = null; onEmpty = null;
    }

    private void pop() {
        routes.remove(routes.size() - 1);
        Page p = pages.remove(pages.size() - 1);
        View v = p.view(); v.animate().cancel();
long pB1=PerfProbe.n(); // PERF-PROBE
        if (container != null) container.removeView(v);
PerfProbe.s("B1_POP",pB1); // PERF-PROBE
        p.onClose();
    }

    private Page create(LookupLinkActivity host, String route, Bundle saved) {
        if (!FloatingSearchRoutes.PAGE_BUBBLE_SETTINGS.equals(route)) return null;
long pT2=PerfProbe.n(); // PERF-PROBE
        LinearLayout root = FloatingSearchPageActivity.createPageRoot(host, "悬浮按钮", false, 44, this::handleBack);
long pT3=PerfProbe.s("T2_ROOT",pT2); // PERF-PROBE
        Object owner = new Object();
        boolean[] active = {true};
        FloatingBubbleSettingsView view = FloatingBubbleSettingsActivity.mount(root, host, saved,
                c -> { if (active[0]) FloatingBubbleAppearance.preview(host, owner, c); },
                () -> host.launchForResult(() -> BubbleImagePickerActivity.launch(host)),
                () -> host.launchForResult(() -> BubbleSvgPickerActivity.launch(host)));
long pT4=PerfProbe.s("T3_MNT",pT3); // PERF-PROBE
        FloatingBubbleAppearance.preview(host, owner, view.draft());
PerfProbe.s("T4_PRV",pT4); // PERF-PROBE
        return new Page() {
            @Override public View view() { return root; }
            @Override public boolean handleBack() { return view.handleBack(); }
            @Override public void onResult(int q, int r, Intent d) { FloatingBubbleSettingsActivity.deliverResult(host, view, q, r, d); }
            @Override public Bundle saveState() { return view.saveDraftState(); }
            @Override public void onClose() {
                active[0] = false;
long pB2=PerfProbe.n(); // PERF-PROBE
                FloatingBubbleAppearance.endPreview(host, owner);
long pB3=PerfProbe.s("B2_PRV",pB2); // PERF-PROBE
                FloatingBubbleAppearance.cleanupImages(host, null);
PerfProbe.s("B3_CLN",pB3); // PERF-PROBE
            }
        };
    }
}
