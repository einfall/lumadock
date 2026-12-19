package com.gathin.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** A compact native control center; all existing editors remain available in clear groups. */
final class ControlCenter {
    static void show(MainActivity home, Runnable changed) { new ControlCenter(home, changed); }

    private final MainActivity a;
    private final Runnable changed;
    private final SettingsSheet sheet;
    private final LinearLayout list;

    private ControlCenter(MainActivity a, Runnable changed) {
        this.a = a;
        this.changed = changed;
        sheet = new SettingsSheet(a, "Kontrollzentrum");
        sheet.glass(26);
        sheet.hint("↑ ↓ navigieren · OK öffnen · Zurück schließen");
        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(3), 0, dp(3), dp(6));
        scroll.addView(list);
        sheet.content(scroll);

        TextView brand = GlassDialog.text(a, "LUMA DOCK  ·  " + version(), 10);
        brand.setTextColor(0xFFA8B8CA);
        brand.setLetterSpacing(.08f);
        brand.setPadding(dp(7), dp(2), 0, dp(7));
        list.addView(brand);

        LinearLayout quick = new LinearLayout(a);
        quick.setGravity(Gravity.CENTER_VERTICAL);
        quick.addView(quick("tv", "Quellen", () -> homeAction(R.id.btnInputs)), weight(72));
        quick.addView(quick("network", "Netzwerk", () -> homeAction(R.id.btnWifi)), weight(72));
        quick.addView(quick("tune", "Anzeige", () -> system(Settings.ACTION_DISPLAY_SETTINGS)), weight(72));
        quick.addView(quick("grid", "Geöffnete Apps", () -> RecentAppsSettings.show(a)), weight(72));
        list.addView(quick, new LinearLayout.LayoutParams(-1, dp(76)));

        LinearLayout wallpaper = SettingsSheet.row(a, "photo", "Hintergrund & Bildschirmschoner",
                "Sammlungen, Live-Hintergründe und Wechsel", "›");
        StudioPreview thumb = new StudioPreview(a);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setClipToOutline(true);
        GradientDrawable thumbShape = new GradientDrawable();
        thumbShape.setColor(0xFF17212B);
        thumbShape.setCornerRadius(dp(7));
        thumb.setBackground(thumbShape);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(62), dp(36));
        tp.setMarginStart(dp(7));
        wallpaper.addView(thumb, wallpaper.getChildCount() - 1, tp);
        wallpaper.setOnClickListener(v -> WallpaperCenter.show(a, changed));
        add(wallpaper, 64);

        group("DOCK & APPS");
        pair("dock", "Dock & Layout", "Form, Größe und direkte Vorschau", () -> DockLayoutEditor.show(a, changed),
                "grid", "Apps verwalten", "Anzeigen, verschieben und sperren", () -> DesignPopup.openCategory(a, changed, "apps"));
        pair("folder", "Dock-Ordner", "Ordner und App-Listen", () -> DockFolderSettings.show(a, changed),
                "video", "Content-Vorschau", "Kanäle deiner Apps", () -> ContentPreviewSettings.show(a));

        group("DESIGN & WIDGETS");
        pair("star", "Fokus & Effekte", "Rahmen, Glanz und Zoom", () -> FocusMotionPopup.show(a, changed),
                "text", "Schriften & Icons", "Schrift, App-Namen und Icon-Packs", () -> TypographyPopup.show(a, changed));
        pair("cpu", "Widgets", "Hinzufügen und gestalten", () -> HomeWidgetsPopup.show(a, a.homeWidgets()),
                "cloud", "Uhr & Wetter", "Kopfzeile und OpenWeather", () -> DesignPopup.openCategory(a, changed, "status"));
        pair("tune", "Buttons & Widget-Stil", "Gemeinsame Glas-Themes", () -> SurfaceThemePopup.show(a),
                "timer", "Ruhe & Sleeptimer", "Schonerstart und Ausschaltzeit", () -> DesignPopup.openCategory(a, changed, "rest"));

        group("SYSTEM");
        pair("volume", "Ton & HDMI-CEC", "Sonos, Anzeige und Navigationston", () -> DesignPopup.openCategory(a, changed, "audio"),
                "settings", "Profile & Sicherung", "Speichern und zwischen TVs übertragen", () -> DesignProfilesPopup.show(a));
        pair("settings", "Launcher & System", "Start-App und Android-Einstellungen", () -> DesignPopup.openCategory(a, changed, "system"),
                "text", "Info & Updates", "Luma Dock, Version und Projekt", () -> AppInfoPopup.show(a));

        sheet.show();
        wallpaper.requestFocus();
    }

    private int dp(float value) { return SettingsSheet.dp(a, value); }
    private LinearLayout.LayoutParams weight(int height) { return new LinearLayout.LayoutParams(0, dp(height), 1); }

    private View quick(String glyph, String name, Runnable action) {
        LinearLayout item = new LinearLayout(a);
        item.setId(View.generateViewId());
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setFocusable(true);
        item.setFocusableInTouchMode(true);
        item.setClickable(true);
        item.setContentDescription(name);
        item.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) v.requestFocus();
            return false;
        });
        ImageView icon = new ImageView(a);
        icon.setImageDrawable(new AppGlyph(glyph));
        icon.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        icon.setPadding(dp(12), dp(12), dp(12), dp(12));
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_selected}, circle(0xFFF5F7FA, 0xFFFFFFFF));
        bg.addState(new int[]{}, circle(0x1FFFFFFF, 0x35FFFFFF));
        icon.setBackground(bg);
        item.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));
        TextView label = GlassDialog.text(a, name, 9);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(5);
        item.addView(label, lp);
        item.setOnFocusChangeListener((v, focused) -> {
            icon.setSelected(focused);
            icon.setImageTintList(ColorStateList.valueOf(focused ? 0xFF14202B : Color.WHITE));
            float scale = focused && Config.load(a).animations ? 1.08f : 1;
            icon.animate().scaleX(scale).scaleY(scale).setDuration(Config.load(a).reducedMotion ? 0 : 150).start();
        });
        item.setOnClickListener(v -> action.run());
        return item;
    }

    private GradientDrawable circle(int fill, int edge) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(fill);
        d.setStroke(dp(.7f), edge);
        return d;
    }

    private void group(String title) {
        TextView label = GlassDialog.text(a, title, 9);
        label.setTextColor(0xFF9AAABD);
        label.setLetterSpacing(.08f);
        label.setPadding(dp(6), dp(12), 0, dp(5));
        list.addView(label);
    }

    private void pair(String icon, String title, String hint, Runnable action,
                      String otherIcon, String otherTitle, String otherHint, Runnable otherAction) {
        LinearLayout row = new LinearLayout(a);
        View first = card(icon, title, hint, action), second = card(otherIcon, otherTitle, otherHint, otherAction);
        LinearLayout.LayoutParams left = weight(59);
        left.setMarginEnd(dp(6));
        row.addView(first, left);
        row.addView(second, weight(59));
        add(row, 59);
    }

    private View card(String icon, String title, String hint, Runnable action) {
        LinearLayout card = SettingsSheet.row(a, icon, title, hint, "");
        card.setPadding(dp(9), dp(7), dp(8), dp(7));
        LinearLayout texts = (LinearLayout) card.getChildAt(1);
        ((TextView) texts.getChildAt(0)).setTextSize(11);
        ((TextView) texts.getChildAt(0)).setMaxLines(2);
        if (texts.getChildCount() > 1) {
            TextView subtitle = (TextView) texts.getChildAt(1);
            subtitle.setTextSize(8);
            subtitle.setMaxLines(2);
        }
        card.setOnClickListener(v -> action.run());
        return card;
    }

    private void add(View view, int height) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(height));
        lp.bottomMargin = dp(5);
        list.addView(view, lp);
    }

    private void homeAction(int id) {
        View button = a.findViewById(id);
        SettingsSheet.dismissAll(a);
        if (button != null) button.post(button::performClick);
    }

    private void system(String action) {
        try {
            a.startActivity(SystemSettings.intent(a, action));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(a, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
    }

    private String version() {
        try { return a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { return ""; }
    }
}
