package com.yuen.jpdict;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Dedicated appearance page for the draggable lookup bubble. */
public final class FloatingBubbleSettingsActivity extends FloatingSearchPageActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Bundle draft = state == null ? null : state.containsKey("appearance_v3") ? state : state.getBundle("bubble_draft");
        mountPage(mountPage(createPage("悬浮按钮", false, 44), this, draft,
                () -> BubbleImagePickerActivity.launch(this), () -> BubbleSvgPickerActivity.launch(this)));
    }

    static OverlayPageHost.Page mountPage(LinearLayout root, Context c, Bundle draft,
            Runnable pickImage, Runnable pickSvg) {
        Object owner = new Object();
        boolean[] active = {false};
        FloatingBubbleSettingsView view = mount(root, c, draft,
                cfg -> { if (active[0]) FloatingBubbleAppearance.preview(c, owner, cfg); }, pickImage, pickSvg);
        return new OverlayPageHost.Page() {
            @Override public View view() { return root; }
            @Override public boolean handleBack() { return view.handleBack(); }
            @Override public void onShow() { active[0] = true; FloatingBubbleAppearance.preview(c, owner, view.draft()); }
            @Override public void onHide() {
                active[0] = false; view.finishEditing(); view.dismissDialogs();
                FloatingBubbleAppearance.endPreview(c, owner);
            }
            @Override public void onResult(int q, int r, Intent d) { deliverResult(c, view, q, r, d); }
            @Override public Bundle saveState() { return view.saveDraftState(); }
            @Override public void onClose(boolean finishing) {
                onHide();
                if (finishing && view.hasDirtyImages()) FloatingBubbleAppearance.cleanupImages(c, null);
            }
        };
    }

    static FloatingBubbleSettingsView mount(LinearLayout root, Context c, Bundle draft,
            FloatingBubbleSettingsView.PreviewListener preview, Runnable pickImage, Runnable pickSvg) {
        ScrollView scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        FloatingBubbleAppearance.Config init = draft == null ? FloatingBubbleAppearance.load(c) : FloatingBubbleAppearance.fromBundle(draft);
        FloatingBubbleSettingsView view = new FloatingBubbleSettingsView(c, init, preview, pickImage, pickSvg);
        view.restoreEditorState(draft);
        root.addView(view.stickyHeader(), new LinearLayout.LayoutParams(-1, -2));
        scroll.addView(view, new ScrollView.LayoutParams(-1, -2));
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> view.onPageScrolled(y));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        return view;
    }

    static void deliverResult(Context c, FloatingBubbleSettingsView v, int req, int res, Intent d) {
        if (res != RESULT_OK || d == null || v == null) return;
        if (req == BubbleImagePickerActivity.REQUEST_PICK_IMAGE) v.setDraftImage(d.getStringExtra(BubbleImagePickerActivity.EXTRA_IMAGE_NAME));
        else if (req == BubbleSvgPickerActivity.REQUEST_PICK_SVG) {
            try { v.setDraftSvg(d.getStringExtra(BubbleSvgPickerActivity.EXTRA_SVG_SOURCE), d.getStringExtra(BubbleSvgPickerActivity.EXTRA_SVG_NAME)); }
            catch (IllegalArgumentException invalid) { android.widget.Toast.makeText(c, "SVG 图标无效，已保留原样式", android.widget.Toast.LENGTH_LONG).show(); }
        }
    }
}
