package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.system.ErrnoException;
import android.system.Os;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Publishes the visible Luma wallpaper as metadata without taking ownership of media controls. */
final class WallpaperMediaSession {
    static final String MODE_LIVE = "live";
    static final String MODE_STILL = "still";
    static final String MODE_SCREENSAVER = "screensaver";
    static final String MODE_EXTRA = "com.gathin.tvhome.wallpaper_mode";
    static final int ART_WIDTH = 640;
    static final int ART_HEIGHT = 360;

    private static final String TITLE = "Luma Dock";
    private static final String TAG = "LumaWallpaperMedia";
    private static WallpaperMediaSession instance;

    private final Context app;
    private final Object coverLock = new Object();
    private final ThreadPoolExecutor coverWriter = new ThreadPoolExecutor(0, 1, 1, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(1), task -> new Thread(task, "LumaDockWallpaperCover"));

    // Session and owner are managed on the main thread. The writer only accesses the cover queue.
    private MediaSession session;
    private Object owner;
    private String mode = MODE_STILL;

    // Guarded by coverLock. At most one encode is running and one newer cover is waiting.
    private long revision;
    private Cover pendingCover;
    private boolean draining;

    static synchronized WallpaperMediaSession get(Context context) {
        if (instance == null) instance = new WallpaperMediaSession(context.getApplicationContext());
        return instance;
    }

    private WallpaperMediaSession(Context app) {
        this.app = app;
    }

    /** Last completed cover in the app's external files directory, or null if storage is unavailable. */
    static File artworkFile(Context context) {
        File external = context.getExternalFilesDir(null);
        return external == null ? null : new File(new File(external, "wallpaper-media"), "cover.jpg");
    }

    /** Claim the shared session on the main thread using a private token for this visible owner. */
    void start(Object token, String currentMode) {
        if (token == null) return;
        String nextMode = checkedMode(currentMode);
        if (owner == token && session != null && mode.equals(nextMode)) return;
        owner = token;
        invalidateCover();
        mode = nextMode;
        try {
            if (session == null) {
                session = new MediaSession(app, "LumaDockWallpaper");
                session.setPlaybackState(new PlaybackState.Builder()
                        .setActions(0)
                        .setState(PlaybackState.STATE_NONE, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 0f)
                        .build());
            }
            updateMetadata(null, true);
            session.setActive(true);
        } catch (RuntimeException failure) {
            releaseSession();
            Log.w(TAG, "Could not start wallpaper metadata session", failure);
        }
    }

    /** Keep the title during a source change and invalidate artwork accepted for the previous source. */
    void clear(Object token, String currentMode) {
        if (token == null || owner != token) return;
        invalidateCover();
        changeMetadata(currentMode, null);
    }

    /**
     * Transfer a private capture bitmap on the main thread. The caller must not reuse or recycle it.
     * A stale capture is discarded, and a bounded software ARGB capture can be used without copying.
     */
    void publish(Object token, String currentMode, Bitmap artwork) {
        if (token == null || owner != token) {
            recycle(artwork);
            return;
        }
        Bitmap preview = prepareArtwork(artwork);
        if (preview == null) {
            clear(token, currentMode);
            return;
        }
        changeMetadata(currentMode, preview);
        enqueueCover(preview);
    }

    /** Release the platform session for this owner. An older owner's pause cannot stop its successor. */
    void stop(Object token) {
        if (token == null || owner != token) return;
        owner = null;
        invalidateCover();
        releaseSession();
    }

    private void changeMetadata(String currentMode, Bitmap artwork) {
        String nextMode = checkedMode(currentMode);
        boolean modeChanged = !mode.equals(nextMode);
        mode = nextMode;
        try {
            updateMetadata(artwork, modeChanged);
        } catch (RuntimeException failure) {
            Log.w(TAG, "Could not publish wallpaper metadata", failure);
        }
    }

    private void updateMetadata(Bitmap artwork, boolean refreshExtras) {
        if (session == null) return;
        String subtitle = subtitle(mode);
        MediaMetadata.Builder metadata = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, "luma-dock:wallpaper:" + mode)
                .putString(MediaMetadata.METADATA_KEY_TITLE, TITLE)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, TITLE)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, subtitle);
        if (artwork != null) metadata.putBitmap(MediaMetadata.METADATA_KEY_ART, artwork)
                .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork);
        session.setMetadata(metadata.build());
        if (refreshExtras) {
            Bundle extras = new Bundle();
            extras.putString(MODE_EXTRA, mode);
            session.setExtras(extras);
        }
    }

    private void releaseSession() {
        MediaSession previous = session;
        session = null;
        if (previous != null) {
            try {
                previous.release();
            } catch (RuntimeException failure) {
                Log.w(TAG, "Could not release wallpaper metadata session", failure);
            }
        }
    }

    private static String checkedMode(String mode) {
        if (MODE_LIVE.equals(mode)) return MODE_LIVE;
        if (MODE_SCREENSAVER.equals(mode)) return MODE_SCREENSAVER;
        return MODE_STILL;
    }

    private static String subtitle(String mode) {
        switch (mode) {
            case MODE_LIVE: return "Live-Hintergrund";
            case MODE_SCREENSAVER: return "Bildschirmschoner";
            default: return "Standbild";
        }
    }

    private static Bitmap prepareArtwork(Bitmap artwork) {
        if (artwork == null || artwork.isRecycled()) return null;
        Bitmap preview = artwork;
        try {
            float scale = Math.min(1f, Math.min(ART_WIDTH / (float) artwork.getWidth(),
                    ART_HEIGHT / (float) artwork.getHeight()));
            if (scale < 1f) preview = Bitmap.createScaledBitmap(artwork,
                    Math.max(1, Math.round(artwork.getWidth() * scale)),
                    Math.max(1, Math.round(artwork.getHeight() * scale)), true);
            if (preview.getConfig() != Bitmap.Config.ARGB_8888) {
                Bitmap software = preview.copy(Bitmap.Config.ARGB_8888, false);
                if (preview != artwork) recycle(preview);
                preview = software;
            }
            return preview;
        } catch (RuntimeException | OutOfMemoryError failure) {
            if (preview != artwork) recycle(preview);
            preview = null;
            return null;
        } finally {
            if (preview != artwork) recycle(artwork);
        }
    }

    private static void recycle(Bitmap bitmap) {
        if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
    }

    private void invalidateCover() {
        synchronized (coverLock) {
            revision++;
            pendingCover = null;
        }
    }

    private void enqueueCover(Bitmap artwork) {
        synchronized (coverLock) {
            pendingCover = new Cover(++revision, artwork);
            if (!draining) {
                draining = true;
                coverWriter.execute(this::drainCovers);
            }
        }
    }

    private void drainCovers() {
        for (;;) {
            Cover latest;
            synchronized (coverLock) {
                latest = pendingCover;
                pendingCover = null;
                if (latest == null) {
                    draining = false;
                    return;
                }
            }
            writeCover(latest);
        }
    }

    private void writeCover(Cover cover) {
        File temporary = null;
        try {
            File target = artworkFile(app);
            if (target == null) return;
            File directory = target.getParentFile();
            if (directory == null || (!directory.isDirectory() && !directory.mkdirs())) return;
            temporary = new File(directory, "cover.jpg.tmp");
            try (FileOutputStream stream = new FileOutputStream(temporary)) {
                if (!cover.artwork.compress(Bitmap.CompressFormat.JPEG, 85, stream)) return;
                stream.getFD().sync();
            }
            synchronized (coverLock) {
                // Only commit a completed encode if a newer publication or lifecycle change has not replaced it.
                if (cover.revision == revision) Os.rename(temporary.getAbsolutePath(), target.getAbsolutePath());
            }
        } catch (IOException | ErrnoException | RuntimeException | OutOfMemoryError failure) {
            Log.w(TAG, "Could not write wallpaper cover", failure);
        } finally {
            if (temporary != null) {
                try {
                    if (temporary.isFile() && !temporary.delete())
                        Log.w(TAG, "Could not remove temporary wallpaper cover");
                } catch (SecurityException failure) {
                    Log.w(TAG, "Could not remove temporary wallpaper cover", failure);
                }
            }
        }
    }

    private static final class Cover {
        final long revision;
        final Bitmap artwork;

        Cover(long revision, Bitmap artwork) {
            this.revision = revision;
            this.artwork = artwork;
        }
    }
}
