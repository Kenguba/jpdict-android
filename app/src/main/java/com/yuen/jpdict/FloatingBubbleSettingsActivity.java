package com.yuen.jpdict;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Dedicated appearance page for the draggable lookup bubble. */
public final class FloatingBubbleSettingsActivity extends FloatingSearchPageActivity {
    private FloatingBubbleSettingsView settingsView;
    private boolean previewing;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
PerfProbe.act(getIntent()); // PERF-PROBE
        LinearLayout root = createPage("悬浮按钮", false, 44);
        settingsView = mount(root, this, state == null ? null : state.getBundle("bubble_draft"), config -> {
            if (previewing) FloatingBubbleAppearance.preview(this, this, config);
        }, () -> BubbleImagePickerActivity.launch(this), () -> BubbleSvgPickerActivity.launch(this));
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        previewing = true;
        if (settingsView != null) FloatingBubbleAppearance.preview(this, this, settingsView.draft());
    }

    @Override protected void onPause() {
        previewing = false;
        FloatingBubbleAppearance.endPreview(this, this);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        if (settingsView != null) state.putBundle("bubble_draft", settingsView.saveDraftState());
        super.onSaveInstanceState(state);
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

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        deliverResult(this, settingsView, req, res, data);
    }

    @Override protected void onDestroy() {
        FloatingBubbleAppearance.endPreview(this, this);
        if (isFinishing()) FloatingBubbleAppearance.cleanupImages(this, null);
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (settingsView != null && settingsView.handleBack()) return;
        FloatingSearchRoutes.finishPage(this);
    }

}
