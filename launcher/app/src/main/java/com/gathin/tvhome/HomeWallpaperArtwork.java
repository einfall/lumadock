package com.gathin.tvhome;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.View;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;

/** Publishes the rendered background layers, before Home's widgets and dock are drawn. */
final class HomeWallpaperArtwork {
    private final Object owner = new Object();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService thumbnails = Executors.newSingleThreadExecutor();
    private final WallpaperMediaSession session;
    private final PowerManager power;
    private final View root;
    private final HomeBackdrop backdrop;
    private final LiveWallpaperPlayer live;
    private final Supplier<WallpaperPlayer> themeWallpaper;
    private final Runnable capture = () -> capture(2);
    private Future<?> download;
    private Bitmap youtubeThumbnail;
    private String youtubeId = "";
    private long revision;
    private boolean active;

    HomeWallpaperArtwork(Activity activity, View root, HomeBackdrop backdrop,
                         LiveWallpaperPlayer live, Supplier<WallpaperPlayer> themeWallpaper) {
        session = WallpaperMediaSession.get(activity);
        power = activity.getSystemService(PowerManager.class);
        this.root = root;
        this.backdrop = backdrop;
        this.live = live;
        this.themeWallpaper = themeWallpaper;
    }

    void start() {
        active = true;
        changed();
    }

    void stop() {
        active = false;
        cancelCapture();
        session.stop(owner);
    }

    void close() {
        stop();
        thumbnails.shutdownNow();
        if (youtubeThumbnail != null) youtubeThumbnail.recycle();
        youtubeThumbnail = null;
    }

    void changed() {
        if (!active) return;
        cancelCapture();
        if (!visible()) {
            session.stop(owner);
            return;
        }
        String mode = live.artworkSource().isEmpty() ? WallpaperMediaSession.MODE_STILL
                : WallpaperMediaSession.MODE_LIVE;
        session.start(owner, mode);
        session.clear(owner, mode);
        main.postDelayed(capture, 90);
    }

    private void cancelCapture() {
        revision++;
        main.removeCallbacksAndMessages(null);
        if (download != null) download.cancel(true);
        download = null;
    }

    private boolean visible() {
        return active && (power == null || power.isInteractive());
    }

    private void capture(int retries) {
        if (!visible()) return;
        try {
            String source = live.artworkSource();
            if (!source.isEmpty()) {
                if (!live.artworkReady()) return; // The first actual video frame will request a capture.
                String videoId = YouTubeVideo.id(source);
                if (!videoId.isEmpty()) {
                    youtubeCover(videoId);
                    return;
                }
                Bitmap frame = live.artwork();
                if (frame != null) session.publish(owner, WallpaperMediaSession.MODE_LIVE, frame);
                else retry(retries);
                return;
            }
            View still = backdrop.artworkView();
            Bitmap artwork;
            if (still != null) {
                if (still.getWidth() == 0 || still.getHeight() == 0) {
                    retry(retries);
                    return;
                }
                artwork = newArtwork();
                Canvas canvas = new Canvas(artwork);
                canvas.scale(artwork.getWidth() / (float) still.getWidth(),
                        artwork.getHeight() / (float) still.getHeight());
                still.draw(canvas);
            } else {
                Bitmap theme = themeWallpaper.get().artwork();
                if (theme != null) artwork = theme.copy(Bitmap.Config.ARGB_8888, false);
                else {
                    artwork = newArtwork();
                    artwork.eraseColor(root.getBackground() instanceof ColorDrawable
                            ? ((ColorDrawable) root.getBackground()).getColor() : Color.BLACK);
                }
            }
            if (artwork != null) session.publish(owner, WallpaperMediaSession.MODE_STILL, artwork);
        } catch (RuntimeException | OutOfMemoryError unavailable) {
            // Background playback must continue even when a device cannot capture a frame.
        }
    }

    private void retry(int retries) {
        if (retries > 0) main.postDelayed(() -> capture(retries - 1), 150);
    }

    private void youtubeCover(String id) {
        if (id.equals(youtubeId) && youtubeThumbnail != null) {
            session.publish(owner, WallpaperMediaSession.MODE_LIVE,
                    youtubeThumbnail.copy(Bitmap.Config.ARGB_8888, false));
            return;
        }
        long requested = revision;
        download = thumbnails.submit(() -> {
            Bitmap image = YouTubeBrowser.fetchThumbnail(id);
            main.post(() -> {
                if (requested != revision || !visible()) {
                    if (image != null) image.recycle();
                    return;
                }
                download = null;
                if (image == null) return;
                if (youtubeThumbnail != null) youtubeThumbnail.recycle();
                youtubeThumbnail = image;
                youtubeId = id;
                try {
                    session.publish(owner, WallpaperMediaSession.MODE_LIVE,
                            image.copy(Bitmap.Config.ARGB_8888, false));
                } catch (OutOfMemoryError unavailable) {
                    // This optional metadata should not affect playback.
                }
            });
        });
    }

    private static Bitmap newArtwork() {
        return Bitmap.createBitmap(WallpaperMediaSession.ART_WIDTH, WallpaperMediaSession.ART_HEIGHT,
                Bitmap.Config.ARGB_8888);
    }
}
