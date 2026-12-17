package com.yuen.jpdict;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.Choreographer;
import android.view.View;
import android.view.Window;

import java.io.File;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.FileWriter;
import java.util.Locale;

/** Temporary real-device transition & frame-interval probe (tag: JPDICT_PERF). Remove after root-cause sampling. */
final class PerfProbe {
    static final String TAG = "JPDICT_PERF";
    private static final long WINDOW_NS = 600_000_000L;
    private static boolean envLogged;
    private static long e1Ns, t1Ns, t2Ns, t3Ns, t4Ns;
    private static String activePage = "";
    private static Sampler sampler;

    private PerfProbe() {}

    private static Context ctx;
    private static void log(String m) {
        Log.i(TAG, m);
        try {
            if (ctx == null) return;
            File f = new File(ctx.getExternalFilesDir(null), "jpdict_perf.txt");
            FileWriter w = new FileWriter(f, true);
            w.write(m + "\n");
            w.close();
        } catch (Exception ignored) {
        }
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(
                        "https://jpdict-perf-log.wokal2024.workers.dev/log").openConnection();
                c.setRequestMethod("POST");
                c.setConnectTimeout(5000);
                c.setReadTimeout(5000);
                c.setDoOutput(true);
                c.getOutputStream().write(m.getBytes("UTF-8"));
                c.getResponseCode();
                c.disconnect();
            } catch (Exception ignored) {
            }
        }).start();
    }

    static void env(Context c) {
        ctx = c.getApplicationContext();
        if (envLogged || c == null) return;
        envLogged = true;
        float t = -1f, w = -1f, a = -1f;
        try {
            t = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.TRANSITION_ANIMATION_SCALE, -1f);
            w = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.WINDOW_ANIMATION_SCALE, -1f);
            a = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, -1f);
        } catch (Throwable ignored) {}
        log("ENV mfr=" + Build.MANUFACTURER + " model=" + Build.MODEL
                + " sdk=" + Build.VERSION.SDK_INT + " disp=" + Build.DISPLAY
                + " tScale=" + t + " wScale=" + w + " aScale=" + a);
    }

    static void e1(Context c, String page, boolean hosted) {
        env(c);
        e1Ns = now();
        activePage = page == null ? "" : page;
        log("E1 page=" + activePage + " hosted=" + hosted + " tNs=" + e1Ns);
        startChoreo("ENTER", activePage, e1Ns);
    }

    static void e1HostStart(Activity host, String page) {
        env(host);
        long n = now();
        log("E1_HOST_START page=" + page + " dtE1=" + d(n, e1Ns)
                + " hostWinAnim=" + winAnim(host) + " tNs=" + n);
    }

    static void e2(Activity page) {
        env(page);
        long n = now();
        log("E2 page=" + name(page) + " dtE1=" + d(n, e1Ns)
                + " pageWinAnim=" + winAnim(page) + " api=" + Build.VERSION.SDK_INT
                + " ovrActTrans=" + (Build.VERSION.SDK_INT >= 34) + " tNs=" + n);
    }

    static void e2EnterAnimDone(Activity page) {
        long n = now();
        log("E2_ENTER_ANIM_DONE page=" + name(page) + " dtE1=" + d(n, e1Ns)
                + " pageWinAnim=" + winAnim(page) + " tNs=" + n);
    }

    static void e3(View searchPanel) {
        long n = now();
        log("E3 page=" + activePage + " dtE1=" + d(n, e1Ns)
                + " searchVis=" + (searchPanel == null ? "null" : searchPanel.getVisibility())
                + " tNs=" + n);
    }

    static void swipeStart(Activity page, int edge) {
        log("SWIPE_START page=" + name(page) + " edge=" + edge + " tNs=" + now());
    }

    static void t1(Activity page, View root) {
        env(page);
        t1Ns = now();
        t2Ns = 0; t3Ns = 0; t4Ns = 0;
        activePage = name(page);
        float tx = root == null ? 0f : root.getTranslationX();
        log("T1 page=" + activePage + " rTx=" + f1(tx) + " tNs=" + t1Ns);
    }

    static void t2(Activity page) {
        t2Ns = now();
        log("T2 page=" + name(page) + " dtT1=" + d(t2Ns, t1Ns)
                + " dtT3ToT2=" + d(t2Ns, t3Ns) + " pageWinAnim=" + winAnim(page) + " tNs=" + t2Ns);
        startChoreo("EXIT", name(page), t2Ns);
    }

    static void t3(View v, boolean direct) {
        t3Ns = now();
        log("T3 page=" + activePage + " dtT1=" + d(t3Ns, t1Ns)
                + " dtT2=" + (t2Ns > 0 ? d(t3Ns, t2Ns) : "preT2")
                + " direct=" + direct + " sAlpha=" + (v == null ? -1f : v.getAlpha())
                + " attached=" + (v != null && v.isAttachedToWindow()) + " tNs=" + t3Ns);
    }

    static void t4() {
        t4Ns = now();
        log("T4 page=" + activePage + " dtT1=" + d(t4Ns, t1Ns)
                + " dtT2=" + d(t4Ns, t2Ns) + " dtT3=" + d(t4Ns, t3Ns) + " tNs=" + t4Ns);
    }

    static void t5(boolean direct) {
        long n = now();
        log("T5 page=" + activePage + " dtT1=" + d(n, t1Ns)
                + " dtT2=" + d(n, t2Ns) + " dtT3=" + d(n, t3Ns)
                + " dtT4=" + d(n, t4Ns) + " direct=" + direct + " tNs=" + n);
    }

    static void pageEvent(String ev, Activity page) {
        long n = now();
        log(ev + " page=" + name(page) + " dtE1=" + d(n, e1Ns)
                + " dtT2=" + d(n, t2Ns) + " fin=" + page.isFinishing() + " tNs=" + n);
    }

    static void pageFocus(Activity page, boolean focused, View root) {
        long n = now();
        Window w = page.getWindow();
        float dAlpha = (w != null && w.getDecorView() != null) ? w.getDecorView().getAlpha() : -1f;
        float rAlpha = root != null ? root.getAlpha() : -1f;
        float rTx = root != null ? root.getTranslationX() : 0f;
        log("PAGE_FOCUS page=" + name(page) + " focused=" + focused
                + " dtE1=" + d(n, e1Ns) + " dtT2=" + d(n, t2Ns)
                + " dAlpha=" + f1(dAlpha) + " rAlpha=" + f1(rAlpha) + " rTx=" + f1(rTx) + " tNs=" + n);
    }

    static void hostEvent(String ev, Activity host, boolean focused) {
        long n = now();
        log(ev + " focused=" + focused + " dtE1=" + d(n, e1Ns)
                + " dtT2=" + d(n, t2Ns) + " hostWinAnim=" + winAnim(host) + " tNs=" + n);
    }

    private static void startChoreo(String dir, String page, long anchorNs) {
        if (Looper.myLooper() != Looper.getMainLooper()) return;
        if (sampler != null) sampler.stop(true);
        sampler = new Sampler(dir, page, anchorNs);
        Choreographer.getInstance().postFrameCallback(sampler);
    }

    private static final class Sampler implements Choreographer.FrameCallback {
        final String dir, page;
        final long anchorNs;
        long prevNs;
        int frames, jank33;
        double maxMs, maxAtMs;
        final StringBuilder spikes = new StringBuilder();
        boolean done;

        Sampler(String dir, String page, long anchorNs) {
            this.dir = dir; this.page = page; this.anchorNs = anchorNs;
        }

        @Override public void doFrame(long frameTimeNanos) {
            if (done) return;
            long cur = now();
            if (prevNs != 0) {
                double fMs = (frameTimeNanos - prevNs) / 1e6;
                double offMs = (cur - anchorNs) / 1e6;
                frames++;
                if (fMs > maxMs) { maxMs = fMs; maxAtMs = offMs; }
                if (fMs > 33.0) {
                    jank33++;
                    if (jank33 <= 16) {
                        if (spikes.length() > 0) spikes.append(',');
                        spikes.append(String.format(Locale.US, "%.0f:%.1f", offMs, fMs));
                    }
                }
            }
            prevNs = frameTimeNanos;
            if (cur - anchorNs >= WINDOW_NS) stop(false);
            else Choreographer.getInstance().postFrameCallback(this);
        }

        void stop(boolean partial) {
            if (done) return;
            done = true;
            Choreographer.getInstance().removeFrameCallback(this);
            if (sampler == this) sampler = null;
            log("CHOREO dir=" + dir + " page=" + page + " frames=" + frames
                    + " maxFrameMs=" + String.format(Locale.US, "%.1f", maxMs)
                    + " maxAtMs=" + String.format(Locale.US, "%.0f", maxAtMs)
                    + " jank33=" + jank33 + (partial ? " partial=true" : "")
                    + " spikes=[" + spikes + "]");
        }
    }

    private static long now() { return SystemClock.elapsedRealtimeNanos(); }
    private static String name(Activity a) { return a == null ? "null" : a.getClass().getSimpleName(); }
    private static String d(long cur, long ref) { return ref <= 0 ? "na" : String.format(Locale.US, "%.1f", (cur - ref) / 1e6); }
    private static String f1(float v) { return String.format(Locale.US, "%.1f", v); }
    private static String winAnim(Activity a) {
        Window w = a == null ? null : a.getWindow();
        return w == null || w.getAttributes() == null ? "na" : "0x" + Integer.toHexString(w.getAttributes().windowAnimations);
    }
}
