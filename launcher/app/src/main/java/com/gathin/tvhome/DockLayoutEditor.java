package com.gathin.tvhome;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** All dock settings in four shallow tabs alongside the real, event-driven Home preview. */
final class DockLayoutEditor {
    static void show(Activity a, Runnable changed) { new DockLayoutEditor(a, changed); }
    private final Activity a;
    private final Runnable changed;
    private final SharedPreferences prefs;
    private final SettingsSheet sheet;
    private final ScrollView scroll;
    private final StudioPreview preview;
    private GridSlider corners;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener = (p, key) -> {
        if (TileStyle.SHAPE.equals(key)) syncCornerState();
    };

    private DockLayoutEditor(Activity a, Runnable changed) {
        this.a = a;
        this.changed = changed;
        prefs = a.getSharedPreferences(Config.SETTINGS_NAME, 0);
        sheet = new SettingsSheet(a, "Dock & Layout");
        sheet.wide(920);
        sheet.glass(24);
        sheet.hint("↑ ↓ Einstellung wählen · ◀ ▶ direkt ändern · Vorschau bleibt live");

        LinearLayout split = new LinearLayout(a);
        split.setPadding(dp(12), dp(9), dp(6), dp(3));
        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setPadding(dp(3), dp(6), dp(22), dp(8));
        TextView brand = GlassDialog.text(a, "LUMA DOCK", 11);
        brand.setLetterSpacing(.12f);
        brand.setTextColor(0xFF9BC8F5);
        left.addView(brand);
        TextView title = GlassDialog.text(a, "Dock-Einstellungen", 22);
        title.setPadding(0, dp(13), 0, dp(10));
        left.addView(title);
        TextView hint = GlassDialog.text(a, "Änderungen erscheinen direkt in der Vorschau.", 12);
        hint.setTextColor(0xFFABBBCD);
        left.addView(hint);
        preview = new StudioPreview(a);
        preview.setBackgroundColor(0x60101720);
        int width = Math.min(290, Math.round(a.getResources().getDisplayMetrics().widthPixels / a.getResources().getDisplayMetrics().density * .29f));
        LinearLayout.LayoutParams image = new LinearLayout.LayoutParams(-1, dp(width * 9f / 16f));
        image.topMargin = dp(22);
        left.addView(preview, image);
        TextView live = GlassDialog.text(a, "LIVE-VORSCHAU", 9);
        live.setTextColor(0xFF8DA8C2);
        live.setPadding(0, dp(7), 0, 0);
        left.addView(live);
        split.addView(left, new LinearLayout.LayoutParams(0, -1, .9f));

        LinearLayout right = new LinearLayout(a);
        right.setOrientation(LinearLayout.VERTICAL);
        SettingsTabs tabs = new SettingsTabs(a, "Dock-Einstellungen",
                new String[]{"Layout", "Navigation", "Material", "Position"}, 0, this::tab);
        right.addView(tabs, new LinearLayout.LayoutParams(-1, dp(42)));
        scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        ((ViewGroup) sheet.body.getParent()).removeView(sheet.body);
        scroll.addView(sheet.body);
        LinearLayout.LayoutParams content = new LinearLayout.LayoutParams(-1, 0, 1);
        content.topMargin = dp(8);
        right.addView(scroll, content);
        split.addView(right, new LinearLayout.LayoutParams(0, -1, 1.5f));
        sheet.content(split);
        tab(0);
        prefs.registerOnSharedPreferenceChangeListener(listener);
        sheet.dialog.setOnDismissListener(d -> prefs.unregisterOnSharedPreferenceChangeListener(listener));
        sheet.show();
    }

    private int dp(float n) { return SettingsSheet.dp(a, n); }
    private void save(SharedPreferences.Editor editor) {
        editor.putLong(Config.SETTINGS_REVISION_KEY, prefs.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
        changed.run();
        preview.refresh();
    }

    private void tab(int selected) {
        corners = null;
        sheet.clearRows();
        switch (selected) {
            case 1: navigation(); break;
            case 2:
                sheet.toggle("Weihnachtsmodus", "Schneekante, Winterdorf und Rentierschlitten",
                        prefs.getBoolean(ChristmasDockTrim.ENABLED, false),
                        on -> save(prefs.edit().putBoolean(ChristmasDockTrim.ENABLED, on)));
                DockStylePopup.append(a, () -> { changed.run(); preview.refresh(); }, sheet);
                break;
            case 3:
                sheet.toggle("Hilfslinien", "Bildschirmmitte, Kanten und sichtbare Elemente", prefs.getBoolean(PlacementGuides.SHOW, true),
                        on -> prefs.edit().putBoolean(PlacementGuides.SHOW, on).apply());
                sheet.toggle("Einrasten", "Dock, Widgets und Texte beim Verschieben ausrichten", prefs.getBoolean(PlacementGuides.SNAP, false),
                        on -> prefs.edit().putBoolean(PlacementGuides.SNAP, on).apply());
                DockPlacementPopup.append(a, sheet, () -> { changed.run(); preview.refresh(); });
                break;
            default: layout();
        }
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    private void layout() {
        String[] shapes = {"banner", "square", "circle"};
        sheet.options("grid", "Kachelform", new String[]{"Rechteck", "Quadrat", "Kreis"},
                i -> shapes[i].equals(TileStyle.shape(a)), i -> save(prefs.edit().putString(TileStyle.SHAPE, shapes[i])));
        sheet.add(new GridSlider(a, "Icon-Größe (%)", 50, 125, TileStyle.sizePercent(a),
                n -> save(prefs.edit().putInt(TileStyle.SIZE, n))));
        corners = new GridSlider(a, "Eckenrundung (dp)", 0, 60, TileStyle.cornerDp(a),
                n -> save(prefs.edit().putInt(TileStyle.CORNER, n)));
        sheet.add(corners);
        syncCornerState();
        sheet.add(new GridSlider(a, "Apps im Dock", 4, 8, prefs.getInt("dock_columns", Config.load(a).columns),
                n -> save(prefs.edit().putInt("dock_columns", n))));
        sheet.add(new GridSlider(a, "Kachelabstand", 0, 48, TileStyle.spacingDp(a),
                n -> save(prefs.edit().putInt(TileStyle.SPACING, n))));
        sheet.add(new GridSlider(a, "Apps pro Rasterreihe", 4, 8, Config.load(a).columns,
                n -> save(prefs.edit().putInt("columns", n))));
        sheet.add(new GridSlider(a, "Sichtbare Reihen unter dem Dock", 0, 3, Config.load(a).rowsBelowDock,
                n -> save(prefs.edit().putInt(Config.ROWS_BELOW_DOCK_KEY, n))));
        sheet.info("0 Reihen: Dock unten ohne sichtbare Rasterreihe. Quadrat und Kreis verwenden App-Icons statt breiter TV-Banner.");
        int[] opacity = {100, 70, 50, 30};
        sheet.options("dock", "Dock-Deckkraft", new String[]{"100 %", "70 %", "50 %", "30 %"},
                i -> opacity() == opacity[i], i -> {
                    DockStyle style = DockStyle.load(a, Config.load(a));
                    SharedPreferences.Editor edit = prefs.edit();
                    if ("legacy".equals(style.mode)) edit.putInt(Config.DOCK_OPACITY_KEY, opacity[i]);
                    else edit.putInt(DockStyle.key(style.mode, DockStyle.TRANSPARENCY), 100 - opacity[i]);
                    save(edit);
                });
        sheet.row("refresh", "Form & Größe zurücksetzen", "Rechteck und bisherige Standardmaße", () -> {
            save(prefs.edit().remove(TileStyle.SHAPE).remove(TileStyle.CORNER).remove(TileStyle.SIZE).remove(TileStyle.SPACING));
            tab(0);
        });
    }

    private void syncCornerState() {
        if (corners == null) return;
        boolean enabled = !"circle".equals(TileStyle.shape(a));
        corners.setEnabled(enabled);
        corners.setFocusable(enabled);
        corners.setAlpha(enabled ? 1 : .35f);
    }

    private int opacity() {
        Config config = Config.load(a);
        DockStyle style = DockStyle.load(a, config);
        return "legacy".equals(style.mode) ? config.dockOpacity : 100 - style.transparency;
    }

    private void navigation() {
        Config cfg = Config.load(a);
        sheet.toggle(a.getString(R.string.dock_only), a.getString(R.string.dock_only_hint), cfg.singleRow,
                on -> save(prefs.edit().putBoolean("dock_only", on)));
        DockBrowsePopup.append(a, changed, sheet);
        String[] ids = {"custom", "name", "installed", "frequent"};
        sheet.options("move", "Sortierung", new String[]{"Eigene", "Name", "Installiert", "Häufig geöffnet"},
                i -> ids[i].equals(DockPolicy.mode(prefs.getString("dock_sort", "custom"))),
                i -> save(prefs.edit().putString("dock_sort", ids[i])));
        sheet.toggle(a.getString(R.string.dock_wrap), a.getString(R.string.dock_wrap_hint), prefs.getBoolean("dock_wrap", false),
                on -> save(prefs.edit().putBoolean("dock_wrap", on)));
        sheet.toggle(a.getString(R.string.dock_counter), a.getString(R.string.dock_counter_hint), prefs.getBoolean("dock_counter", false),
                on -> save(prefs.edit().putBoolean("dock_counter", on)));
        if (a instanceof MainActivity) {
            MainActivity home = (MainActivity) a;
            sheet.row("move", "Zähler-Pill verschieben", "Mit den Pfeiltasten frei positionieren", home::moveDockCounter);
            sheet.row("refresh", "Zähler-Position zurücksetzen", null, home::resetDockCounter);
        }
    }
}
