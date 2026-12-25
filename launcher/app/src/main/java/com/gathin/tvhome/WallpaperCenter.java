package com.gathin.tvhome;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Gallery overview with local thumbnails and bounded catalog posters. Browsing never starts a video. */
final class WallpaperCenter {
    private static final int PREVIEW_LIMIT = 8;
    private final Activity activity;
    private final Runnable changed;
    private final SettingsSheet sheet;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SharedPreferences settings, live;
    private final List<Row> rows = new ArrayList<>();
    private final List<View> actions = new ArrayList<>();
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(2, 2, 0, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(32), new ThreadPoolExecutor.AbortPolicy());
    private final LruCache<String, Bitmap> thumbnails = new LruCache<String, Bitmap>(3 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getAllocationByteCount(); }
    };
    private final Map<String, List<WeakReference<Card>>> loading = new HashMap<>();
    private final TextView current;
    private Row favorites;
    private Set<String> favoriteSnapshot = Collections.emptySet();
    private boolean closed;
    private final Runnable refresh = this::refresh;
    private final SharedPreferences.OnSharedPreferenceChangeListener preferenceChanged = (prefs, key) -> {
        main.removeCallbacks(refresh);
        main.post(refresh);
    };

    static void show(Activity activity, Runnable changed) {
        if (!activity.isFinishing() && !activity.isDestroyed()) new WallpaperCenter(activity, changed).show();
    }

    private WallpaperCenter(Activity activity, Runnable changed) {
        this.activity = activity;
        this.changed = changed == null ? () -> {} : changed;
        settings = activity.getSharedPreferences(Config.SETTINGS_NAME, 0);
        live = LiveWallpaperPrefs.prefs(activity);
        sheet = new SettingsSheet(activity, s(R.string.wallpaper_center_title));
        sheet.wide(900);
        sheet.glass(24);
        sheet.hint(s(R.string.wallpaper_center_hint));

        LinearLayout content = column();
        current = text("", 11);
        current.setTextColor(0xFFBDCADB);
        current.setSingleLine(true);
        current.setEllipsize(TextUtils.TruncateAt.END);
        current.setPadding(dp(3), 0, dp(3), dp(7));
        content.addView(current, new LinearLayout.LayoutParams(-1, dp(24)));
        LinearLayout toolbar = new LinearLayout(activity);
        addAction(toolbar, "move", s(R.string.wallpaper_center_rotation),
                () -> DesignStudio.background(activity, "Wechsel"));
        addAction(toolbar, "moon", s(R.string.wallpaper_center_saver), () -> SaverSettings.open(activity));
        content.addView(toolbar, new LinearLayout.LayoutParams(-1, dp(38)));

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        scroll.setFillViewport(false);
        LinearLayout collections = column();
        collections.setPadding(0, dp(6), 0, dp(5));
        scroll.addView(collections, new ScrollView.LayoutParams(-1, -2));
        content.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        sheet.content(content);

        List<Entry> gradients = new ArrayList<>();
        gradients.add(new Entry("original", "0", s(R.string.wallpaper_center_theme), "", -1));
        for (int i = 0; i < HomeBackdrop.COLORS.length; i++)
            gradients.add(new Entry("gradient", String.valueOf(i), HomeBackdrop.NAMES[i], "", i));
        List<Entry> photos = new ArrayList<>();
        for (SaverCatalog.Photo photo : SaverCatalog.photos(activity))
            photos.add(new Entry("photo", photo.file, photo.title, "", -1));
        addRow(collections, s(R.string.wallpaper_center_photos), photos,
                () -> DesignStudio.background(activity, "Bilder"), false);
        addRow(collections, s(R.string.wallpaper_center_gradients), gradients,
                () -> DesignStudio.background(activity, "Verläufe"), false);
        addRow(collections, s(R.string.wallpaper_center_live), videos("all"),
                () -> DesignStudio.background(activity, "Live-Hintergründe"), true);
        favorites = addRow(collections, s(R.string.wallpaper_center_favorites), videos("favorites"),
                () -> DesignStudio.favorites(activity), true);
        favoriteSnapshot = LiveWallpaperSelection.favorites(activity);
        settings.registerOnSharedPreferenceChangeListener(preferenceChanged);
        live.registerOnSharedPreferenceChangeListener(preferenceChanged);
        sheet.dialog.setOnDismissListener(dialog -> close());
        refresh();
    }

    private void show() {
        sheet.show();
        if (!rows.isEmpty()) focus(rows.get(0), 0);
    }

    private List<Entry> videos(String pool) {
        List<Entry> entries = new ArrayList<>();
        for (LiveWallpaperCatalog.Item item : LiveWallpaperSelection.pool(activity, pool)) {
            String origin = "A".equals(item.source) ? "Apple" : "youtube".equals(item.source) ? "YouTube"
                    : LiveWallpaperCatalog.sourceName(item.source);
            entries.add(new Entry("live", item.url, item.title, origin, -1, item.thumbnail));
        }
        return entries;
    }

    private void addAction(LinearLayout parent, String icon, String title, Runnable use) {
        LinearLayout button = new LinearLayout(activity);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(10), 0, dp(10), 0);
        button.setBackground(cardBackground());
        button.setFocusable(true);
        button.setClickable(true);
        button.setId(View.generateViewId());
        ImageView glyph = new ImageView(activity);
        glyph.setImageDrawable(new AppGlyph(icon));
        glyph.setImageTintList(android.content.res.ColorStateList.valueOf(0xFFE7EFF8));
        button.addView(glyph, new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView label = text(title, 11);
        label.setPadding(dp(8), 0, 0, 0);
        button.addView(label);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        if (!actions.isEmpty()) params.setMarginStart(dp(7));
        parent.addView(button, params);
        int index = actions.size();
        actions.add(button);
        button.setContentDescription(title);
        button.setOnClickListener(v -> use.run());
        button.setOnKeyListener((v, key, event) -> {
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && !rows.isEmpty()) focus(rows.get(0), 0);
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (event.getAction() == KeyEvent.ACTION_DOWN)
                    actions.get(Math.max(0, Math.min(actions.size() - 1,
                            index + (key == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1)))).requestFocus();
                return true;
            }
            // Up remains available for the shell's Back and full-screen preview buttons.
            return false;
        });
    }

    private Row addRow(LinearLayout parent, String title, List<Entry> entries, Runnable open, boolean motion) {
        Row row = new Row(title, open, motion);
        rows.add(row);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        parent.addView(row.container, params);
        populate(row, entries);
        return row;
    }

    private void populate(Row row, List<Entry> entries) {
        for (Card card : row.cards) card.ok.cancel();
        row.cards.clear();
        row.strip.removeAllViews();
        row.count.setText(activity.getString(R.string.wallpaper_center_count, row.title, entries.size()));
        List<Entry> preview = new ArrayList<>(entries.subList(0, Math.min(PREVIEW_LIMIT, entries.size())));
        // Keep the current selection visible even if it is beyond the first preview cards.
        for (Entry entry : entries) if (selected(entry) && !preview.contains(entry)) {
            if (preview.size() == PREVIEW_LIMIT) preview.set(PREVIEW_LIMIT - 1, entry); else preview.add(entry);
            break;
        }
        for (Entry entry : preview) {
            Card card = new Card(row, entry, row.cards.size());
            row.cards.add(card);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(156), dp(108));
            params.setMarginEnd(dp(7));
            row.strip.addView(card.box, params);
            thumbnail(card);
        }
        if (entries.isEmpty()) {
            TextView empty = text(s(R.string.wallpaper_center_empty_favorites), 11);
            empty.setTextColor(0xFFA8B7CA);
            empty.setGravity(Gravity.CENTER_VERTICAL);
            empty.setPadding(dp(10), 0, dp(14), 0);
            row.strip.addView(empty, new LinearLayout.LayoutParams(dp(480), dp(108)));
        }
        row.all.setOnKeyListener((v, key, event) -> navigate(row, row.cards.size(), key, event));
        row.all.setContentDescription(activity.getString(R.string.wallpaper_center_all_description,
                row.title, entries.size()));
    }

    private boolean navigate(Row row, int index, int key, KeyEvent event) {
        int direction;
        if (key == KeyEvent.KEYCODE_DPAD_LEFT) direction = -1;
        else if (key == KeyEvent.KEYCODE_DPAD_RIGHT) direction = 1;
        else if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                int next = rows.indexOf(row) + (key == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : -1);
                if (next < 0) actions.get(0).requestFocus();
                else if (next < rows.size()) focus(rows.get(next), index);
            }
            return true;
        } else return false;
        if (event.getAction() == KeyEvent.ACTION_DOWN) focus(row, index + direction);
        return true;
    }

    private void focus(Row row, int index) {
        int at = Math.max(0, Math.min(row.cards.size(), index));
        if (at == row.cards.size()) row.all.requestFocus(); else row.cards.get(at).box.requestFocus();
    }

    private void apply(Entry entry) {
        if (closed) return;
        if ("live".equals(entry.kind)) LiveWallpaperPrefs.select(activity, entry.id, entry.title);
        else HomeBackdrop.select(activity, entry.kind, entry.id);
        changed.run();
        refresh();
    }

    private boolean selected(Entry entry) {
        if ("live".equals(entry.kind)) return live.getBoolean("enabled", false)
                && entry.id.equals(LiveWallpaperPrefs.source(activity));
        return !live.getBoolean("enabled", false)
                && entry.kind.equals(settings.getString(HomeBackdrop.MODE, "original"))
                && ("original".equals(entry.kind) || entry.id.equals(settings.getString(HomeBackdrop.ID, "0")));
    }

    private void toggle(Card card) {
        if (closed) return;
        boolean on = LiveWallpaperSelection.toggle(activity, card.entry.id);
        Toast.makeText(activity, on ? R.string.wallpaper_center_favorite_added
                : R.string.wallpaper_center_favorite_removed, Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void refresh() {
        if (closed || activity.isFinishing() || activity.isDestroyed()) return;
        current.setText(activity.getString(R.string.wallpaper_center_current, BackgroundSelection.currentLabel(activity)));
        Set<String> snapshot = LiveWallpaperSelection.favorites(activity);
        if (favorites != null && !snapshot.equals(favoriteSnapshot)) {
            int position = -1;
            for (int i = 0; i < favorites.cards.size(); i++)
                if (favorites.cards.get(i).box.hasFocus()) position = i;
            favoriteSnapshot = snapshot;
            populate(favorites, videos("favorites"));
            if (position >= 0) focus(favorites, position);
        }
        for (Row row : rows) for (Card card : row.cards) {
            boolean active = selected(card.entry);
            boolean favorite = "live".equals(card.entry.kind) && snapshot.contains(card.entry.id);
            card.box.setSelected(active);
            card.active.setVisibility(active ? View.VISIBLE : View.GONE);
            card.favorite.setVisibility(favorite ? View.VISIBLE : View.GONE);
            card.box.setContentDescription(card.entry.title + (active ? " · " + s(R.string.wallpaper_center_active) : "")
                    + (favorite ? " · " + s(R.string.wallpaper_center_favorites) : ""));
        }
    }

    private void thumbnail(Card card) {
        Entry entry = card.entry;
        if (entry.gradient >= 0) { card.image.setImageDrawable(HomeBackdrop.gradient(entry.gradient)); return; }
        if ("original".equals(entry.kind)) { card.image.setImageDrawable(HomeBackdrop.gradient(4)); return; }
        card.placeholder.setVisibility(View.VISIBLE);
        String key = entry.kind + ":" + entry.id;
        Bitmap cached = thumbnails.get(key);
        if (cached != null) { bindThumbnail(card, cached); return; }
        List<WeakReference<Card>> waiting = loading.get(key);
        if (waiting != null) { waiting.add(new WeakReference<>(card)); return; }
        waiting = new ArrayList<>();
        waiting.add(new WeakReference<>(card));
        loading.put(key, waiting);
        try {
            worker.execute(() -> {
                Bitmap result = null;
                try {
                    if (!Thread.currentThread().isInterrupted()) result = "photo".equals(entry.kind)
                            ? photoThumbnail(entry.id) : !entry.thumbnail.isEmpty()
                            ? LiveWallpaperThumbnail.load(activity, entry.thumbnail) : cachedVideoThumbnail(entry.id);
                } catch (IOException | RuntimeException | OutOfMemoryError ignored) { /* A missing preview never blocks browsing. */ }
                Bitmap bitmap = result;
                main.post(() -> {
                    List<WeakReference<Card>> targets = loading.remove(key);
                    if (closed) { if (bitmap != null) bitmap.recycle(); return; }
                    if (bitmap == null) return;
                    thumbnails.put(key, bitmap);
                    if (targets != null) for (WeakReference<Card> target : targets) {
                        Card bound = target.get();
                        if (bound != null) bindThumbnail(bound, bitmap);
                    }
                });
            });
        } catch (RejectedExecutionException full) { loading.remove(key); }
    }

    private void bindThumbnail(Card card, Bitmap bitmap) {
        if (closed || bitmap.isRecycled()) return;
        // Binding a detached ImageView is safe: its drawable must already be present on first attach.
        card.image.setImageBitmap(bitmap);
        card.image.setVisibility(View.VISIBLE);
        card.placeholder.setVisibility(View.GONE);
        card.image.invalidate();
        card.box.invalidate();
    }

    /** A sharp, bounded ARGB preview, independent of the saver's very small RGB565 thumbnails. */
    private Bitmap photoThumbnail(String id) throws IOException {
        if (!SaverPolicy.photoId(id)) return null;
        String path = "saver_photos/" + id;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream input = activity.getAssets().open(path)) {
            BitmapFactory.decodeStream(input, null, options);
        }
        if (options.outWidth < 1 || options.outHeight < 1) return null;
        options.inSampleSize = 1;
        while (options.outWidth / options.inSampleSize > 640
                || options.outHeight / options.inSampleSize > 360) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inScaled = false;
        Bitmap decoded;
        try (InputStream input = activity.getAssets().open(path)) {
            decoded = BitmapFactory.decodeStream(input, null, options);
        }
        if (decoded == null) return null;
        float scale = Math.min(1f, Math.min(320f / decoded.getWidth(), 180f / decoded.getHeight()));
        Bitmap result = decoded;
        if (scale < 1f) result = Bitmap.createScaledBitmap(decoded,
                Math.max(1, Math.round(decoded.getWidth() * scale)),
                Math.max(1, Math.round(decoded.getHeight() * scale)), true);
        if (result != decoded) decoded.recycle();
        if (result.getConfig() != Bitmap.Config.ARGB_8888) {
            Bitmap argb = result.copy(Bitmap.Config.ARGB_8888, false);
            result.recycle();
            return argb;
        }
        return result;
    }

    private Bitmap cachedVideoThumbnail(String source) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            StringBuilder name = new StringBuilder();
            for (byte value : digest.digest(source.getBytes(StandardCharsets.UTF_8)))
                name.append(String.format(Locale.ROOT, "%02x", value));
            File directory = activity.getExternalFilesDir(null);
            if (directory == null) directory = activity.getFilesDir();
            File file = new File(new File(directory, "video-thumbs"), name + ".jpg");
            if (!file.isFile() || file.length() > 512 * 1024) return null;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), options);
            options.inSampleSize = 1;
            while (options.outWidth / options.inSampleSize > 320 || options.outHeight / options.inSampleSize > 180)
                options.inSampleSize *= 2;
            options.inJustDecodeBounds = false;
            options.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        } catch (Exception ignored) { return null; }
    }

    private void close() {
        if (closed) return;
        closed = true;
        settings.unregisterOnSharedPreferenceChangeListener(preferenceChanged);
        live.unregisterOnSharedPreferenceChangeListener(preferenceChanged);
        main.removeCallbacksAndMessages(null);
        worker.shutdownNow();
        loading.clear();
        for (Row row : rows) for (Card card : row.cards) { card.ok.cancel(); card.image.setImageDrawable(null); }
        thumbnails.evictAll();
    }

    private final class Row {
        final String title;
        final LinearLayout container = column(), strip = new LinearLayout(activity);
        final List<Card> cards = new ArrayList<>();
        final TextView count, all;
        final boolean motion;
        Row(String title, Runnable open, boolean motion) {
            this.title = title;
            this.motion = motion;
            count = text("", 13);
            count.setTextColor(0xFFE5EDF8);
            count.setPadding(dp(3), dp(4), 0, dp(5));
            container.addView(count, new LinearLayout.LayoutParams(-1, dp(28)));
            LinearLayout band = new LinearLayout(activity);
            HorizontalScrollView scroll = new HorizontalScrollView(activity);
            scroll.setHorizontalScrollBarEnabled(false);
            scroll.setClipToPadding(false);
            scroll.addView(strip, new HorizontalScrollView.LayoutParams(-2, -1));
            band.addView(scroll, new LinearLayout.LayoutParams(0, dp(108), 1));
            all = text(s(R.string.wallpaper_center_all), 12);
            all.setGravity(Gravity.CENTER);
            all.setPadding(dp(8), 0, dp(8), 0);
            all.setFocusable(true);
            all.setClickable(true);
            all.setId(View.generateViewId());
            all.setBackground(cardBackground());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(98), dp(108));
            params.setMarginStart(dp(6));
            band.addView(all, params);
            all.setOnClickListener(v -> open.run());
            container.addView(band, new LinearLayout.LayoutParams(-1, dp(108)));
        }
    }

    private final class Card {
        final Entry entry;
        final LinearLayout box = column();
        final ImageView image = new ImageView(activity);
        final TextView active, favorite, placeholder;
        final FavoriteOkKey ok;
        Card(Row row, Entry entry, int index) {
            this.entry = entry;
            box.setFocusable(true);
            box.setClickable(true);
            box.setId(View.generateViewId());
            box.setPadding(dp(4), dp(4), dp(4), dp(4));
            box.setBackground(cardBackground());
            box.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View view) {
                    Bitmap cached = thumbnails.get(entry.kind + ":" + entry.id);
                    if (cached != null) bindThumbnail(Card.this, cached);
                    image.invalidate();
                }
                @Override public void onViewDetachedFromWindow(View view) { }
            });
            FrameLayout preview = new FrameLayout(activity);
            int hue = entry.id.hashCode();
            preview.setBackground(round(0xFF182330 | (hue & 0x000B0F0F), 7));
            preview.setClipToOutline(true);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            preview.addView(image, new FrameLayout.LayoutParams(-1, -1));
            placeholder = text("live".equals(entry.kind) ? "▶" : "▧", 25);
            placeholder.setGravity(Gravity.CENTER);
            placeholder.setTextColor(0xFFA6C0DE);
            placeholder.setVisibility(View.GONE);
            preview.addView(placeholder, new FrameLayout.LayoutParams(-1, -1));
            if (row.motion) addBadge(preview, s(R.string.wallpaper_center_motion), Gravity.TOP | Gravity.LEFT, 0xFFADD4FF);
            active = addBadge(preview, "✓", Gravity.TOP | Gravity.RIGHT, 0xFFFFFFFF);
            active.setContentDescription(s(R.string.wallpaper_center_active));
            favorite = addBadge(preview, "★", Gravity.BOTTOM | Gravity.LEFT, 0xFFFFCF85);
            if (!entry.source.isEmpty()) addBadge(preview, entry.source, Gravity.BOTTOM | Gravity.RIGHT, 0xFFE5EFFF);
            box.addView(preview, new LinearLayout.LayoutParams(-1, 0, 1));
            TextView label = text(entry.title, 10);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER_VERTICAL);
            label.setPadding(dp(3), 0, dp(3), 0);
            box.addView(label, new LinearLayout.LayoutParams(-1, dp(21)));
            ok = new FavoriteOkKey(box, () -> "live".equals(entry.kind), () -> toggle(this),
                    (view, key, event) -> navigate(row, index, key, event));
            box.setOnClickListener(v -> apply(entry));
            box.setOnFocusChangeListener((v, focused) -> {
                if (!focused) ok.cancel();
                box.animate().cancel();
                if (Config.load(activity).reducedMotion) { box.setScaleX(1); box.setScaleY(1); }
                else box.animate().scaleX(focused ? 1.015f : 1).scaleY(focused ? 1.015f : 1).setDuration(120).start();
            });
        }
    }

    private static final class Entry {
        final String kind, id, title, source, thumbnail;
        final int gradient;
        Entry(String kind, String id, String title, String source, int gradient) {
            this(kind, id, title, source, gradient, "");
        }
        Entry(String kind, String id, String title, String source, int gradient, String thumbnail) {
            this.kind = kind; this.id = id; this.title = title; this.source = source; this.gradient = gradient;
            this.thumbnail = thumbnail;
        }
    }

    private TextView addBadge(FrameLayout parent, String label, int gravity, int ink) {
        TextView badge = text(label, 9);
        badge.setTextColor(ink);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(5), dp(2), dp(5), dp(2));
        badge.setBackground(round(0xDD17202B, 5));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-2, -2, gravity);
        params.setMargins(dp(4), dp(4), dp(4), dp(4));
        parent.addView(badge, params);
        return badge;
    }

    private StateListDrawable cardBackground() {
        StateListDrawable states = new StateListDrawable();
        GradientDrawable focused = round(0x384E6379, 10);
        focused.setStroke(dp(1.5f), 0xFFF4F8FF);
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        GradientDrawable selected = round(0x243D648A, 10);
        selected.setStroke(dp(1), 0xFF8CBEF1);
        states.addState(new int[]{android.R.attr.state_selected}, selected);
        GradientDrawable normal = round(0x16FFFFFF, 10);
        normal.setStroke(dp(.6f), 0x32FFFFFF);
        states.addState(new int[]{}, normal);
        return states;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }
    private LinearLayout column() { LinearLayout view = new LinearLayout(activity); view.setOrientation(LinearLayout.VERTICAL); return view; }
    private TextView text(String value, int size) { return GlassDialog.text(activity, value, size); }
    private String s(int id) { return activity.getString(id); }
    private int dp(float value) { return SettingsSheet.dp(activity, value); }
}
