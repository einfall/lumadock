package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.View;
import android.view.Window;

/** Captures the saver window after a committed scene change. All calls run on the main thread. */
final class SaverArtworkCapture {
    private static final String MODE = WallpaperMediaSession.MODE_SCREENSAVER;
    private static final long ENTRY_SETTLE_MS = 1_350;
    private static final long DRAW_SETTLE_MS = 160;
    private static final long RETRY_DELAY_MS = 180;
    private static final int MAX_ATTEMPTS = 3;

    private final Window window;
    private final WallpaperMediaSession session;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable request = this::capture;
    private boolean active;
    private boolean copying;
    private int generation;
    private int attempts;
    private long entryReadyAt;
    private long captureAt;

    SaverArtworkCapture(Context context, Window window) {
        this.window = window;
        session = WallpaperMediaSession.get(context);
    }

    void start() {
        if (active) return;
        active = true;
        entryReadyAt = SystemClock.uptimeMillis() + ENTRY_SETTLE_MS;
        session.start(this, MODE);
    }

    void clearScene() {
        cancelPending();
        if (active) session.clear(this, MODE);
    }

    void sceneCommitted(long settleMillis) {
        if (!active) return;
        generation++;
        long settled = SystemClock.uptimeMillis() + settleMillis + DRAW_SETTLE_MS;
        // A caption often changes on the same frame as the scene. Honor its longer transition.
        captureAt = Math.max(captureAt, Math.max(entryReadyAt, settled));
        attempts = MAX_ATTEMPTS;
        schedule();
    }

    void stop() {
        if (!active) return;
        active = false;
        cancelPending();
        session.stop(this);
    }

    private void cancelPending() {
        generation++;
        attempts = 0;
        captureAt = 0;
        // PixelCopy owns a bitmap until its callback runs, even across a stop or source change.
        handler.removeCallbacks(request);
    }

    private void schedule() {
        handler.removeCallbacks(request);
        if (active && !copying && attempts > 0) handler.postAtTime(request, captureAt);
    }

    private View visibleDecor() {
        View decor = window.peekDecorView();
        if (decor == null || !decor.isAttachedToWindow() || !decor.isShown()
                || decor.getWindowVisibility() != View.VISIBLE) return null;
        return decor;
    }

    private void capture() {
        if (!active || copying || attempts == 0) return;
        attempts--;
        View decor = visibleDecor();
        if (decor == null || decor.getWidth() < 1 || decor.getHeight() < 1) {
            retry();
            return;
        }
        int width = decor.getWidth();
        int height = decor.getHeight();
        float scale = Math.min(1f, Math.min(WallpaperMediaSession.ART_WIDTH / (float) width,
                WallpaperMediaSession.ART_HEIGHT / (float) height));
        Bitmap frame;
        try {
            frame = Bitmap.createBitmap(Math.max(1, Math.round(width * scale)),
                    Math.max(1, Math.round(height * scale)), Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError unavailable) {
            attempts = 0;
            return;
        }
        int token = generation;
        copying = true;
        try {
            PixelCopy.request(window, frame, result -> complete(token, result, frame), handler);
        } catch (IllegalArgumentException | IllegalStateException unavailable) {
            copying = false;
            frame.recycle();
            retry();
        }
    }

    private void complete(int token, int result, Bitmap frame) {
        copying = false;
        if (!active || token != generation) {
            frame.recycle();
            schedule();
            return;
        }
        if (result == PixelCopy.SUCCESS && visibleDecor() != null) {
            attempts = 0;
            session.publish(this, MODE, frame);
            return;
        }
        frame.recycle();
        retry();
    }

    private void retry() {
        captureAt = SystemClock.uptimeMillis() + RETRY_DELAY_MS;
        schedule();
    }
}
