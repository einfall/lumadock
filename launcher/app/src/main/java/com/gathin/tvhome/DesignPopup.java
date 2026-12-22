package com.gathin.tvhome;
import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
/** Category navigation with independent live settings; editing one page never overwrites another. */
final class DesignPopup {
    private final Activity a;private final Runnable applied;private final android.content.SharedPreferences prefs;
    static void show(Activity a,Runnable applied){if(a instanceof MainActivity)DesignStudio.show((MainActivity)a,applied);else new DesignPopup(a,applied).system();}
    static void openCategory(Activity a,Runnable changed,String id){DesignPopup d=new DesignPopup(a,changed);switch(id){case "apps":d.apps();break;case "status":d.status();break;case "weather":d.weather();break;case "audio":d.audio();break;case "rest":d.rest();break;default:d.system();}}
    static void openLayout(Activity a,Runnable changed){DockLayoutEditor.show(a,changed);}
    static void openFocus(Activity a,Runnable changed){new DesignPopup(a,changed).focus();}
    private DesignPopup(Activity a,Runnable applied){this.a=a;this.applied=applied;prefs=a.getSharedPreferences(Config.SETTINGS_NAME,0);}
    private String s(int id){return a.getString(id);}
    private void changed(android.content.SharedPreferences.Editor e){e.putLong(Config.SETTINGS_REVISION_KEY,prefs.getLong(Config.SETTINGS_REVISION_KEY,0)+1).apply();applied.run();}
    private void system(){SettingsSheet p=new SettingsSheet(a,s(R.string.menu_system));if(a instanceof MainActivity)p.row("tune","Launcher-Verhalten","Animationen, Theme und Start-App",()->LauncherBehaviorPopup.show((MainActivity)a));p.row("settings",s(R.string.launcher_settings),s(R.string.menu_launcher_hint),()->a.startActivity(new Intent(a,HomeSettingsActivity.class)));p.row("settings",s(R.string.menu_android),s(R.string.menu_android_hint),()->{try{a.startActivity(SystemSettings.intent(a,android.provider.Settings.ACTION_SETTINGS));}catch(android.content.ActivityNotFoundException ignored){Toast.makeText(a,R.string.not_available,Toast.LENGTH_SHORT).show();}});p.show();}
    private void apps(){AppAppearance apps=new AppAppearance(a,Config.load(a));AppManagerPopup.show(a,apps,()->{Config cfg=Config.load(a);if(!apps.saveOrder(prefs.getInt("dock_columns",cfg.columns))){Toast.makeText(a,R.string.apps_save_failed,Toast.LENGTH_SHORT).show();return;}android.content.SharedPreferences.Editor e=prefs.edit();apps.save(e);changed(e);});}
    private void layout(){Config cfg=Config.load(a);SettingsSheet p=new SettingsSheet(a,s(R.string.menu_layout));p.info(s(R.string.menu_slider_hint));p.group(s(R.string.menu_dock));p.add(new GridSlider(a,s(R.string.design_dock_columns),4,8,prefs.getInt("dock_columns",cfg.columns),n->changed(prefs.edit().putInt("dock_columns",n))));p.group(s(R.string.menu_grid));p.add(new GridSlider(a,s(R.string.design_grid_columns),4,8,cfg.columns,n->changed(prefs.edit().putInt("columns",n))));p.add(new GridSlider(a,s(R.string.design_rows),0,3,cfg.rowsBelowDock,n->changed(prefs.edit().putInt(Config.ROWS_BELOW_DOCK_KEY,n))));p.info(s(R.string.dock_rows_hint));
        p.group("Positionieren");
        p.toggle("Hilfslinien", "Bildschirmmitte, Kanten und sichtbare Elemente",
                prefs.getBoolean(PlacementGuides.SHOW, true),
                on -> prefs.edit().putBoolean(PlacementGuides.SHOW, on).apply());
        p.toggle("Einrasten", "Dock, Widgets und Texte beim Verschieben ausrichten",
                prefs.getBoolean(PlacementGuides.SNAP, false),
                on -> prefs.edit().putBoolean(PlacementGuides.SNAP, on).apply());
        p.group(s(R.string.menu_dock));
        String[] sortIds={"custom","name","installed","frequent"};p.options("move",s(R.string.dock_sort),java.util.Arrays.stream(sortIds).map(this::sortName).toArray(String[]::new),i->sortIds[i].equals(DockPolicy.mode(prefs.getString("dock_sort","custom"))),i->changed(prefs.edit().putString("dock_sort",sortIds[i])));
        p.toggle(s(R.string.dock_only),s(R.string.dock_only_hint),cfg.singleRow,on->changed(prefs.edit().putBoolean("dock_only",on)));
        DockBrowsePopup.append(a,applied,p);
        DockPlacementPopup.append(a,p,applied);
        p.toggle(s(R.string.dock_wrap),s(R.string.dock_wrap_hint),prefs.getBoolean("dock_wrap",false),on->changed(prefs.edit().putBoolean("dock_wrap",on)));
        p.toggle(s(R.string.dock_counter),s(R.string.dock_counter_hint),prefs.getBoolean("dock_counter",false),on->changed(prefs.edit().putBoolean("dock_counter",on)));
        if (a instanceof MainActivity) {
            MainActivity home = (MainActivity) a;
            p.row("move", s(R.string.dock_counter_move), s(R.string.dock_counter_move_hint), home::moveDockCounter);
            p.row("refresh", s(R.string.dock_counter_reset), null, home::resetDockCounter);
        }
        DockStylePopup.append(a,()->{if(a instanceof MainActivity)((MainActivity)a).refreshDockStyle();},p);p.show();}
    private String sortName(String id){switch(DockPolicy.mode(id)){case "name":return s(R.string.dock_sort_name);case "installed":return s(R.string.dock_sort_installed);case "frequent":return s(R.string.dock_sort_frequent);default:return s(R.string.dock_sort_custom);}}
    private void sort(){SettingsSheet p=new SettingsSheet(a,s(R.string.dock_sort));for(String id:new String[]{"custom","name","installed","frequent"}){p.choice("move",sortName(id),null,()->id.equals(DockPolicy.mode(prefs.getString("dock_sort","custom"))),()->changed(prefs.edit().putString("dock_sort",id)));}p.info(s(R.string.dock_sort_hint));p.show();}
    private void focus(){SettingsSheet p=new SettingsSheet(a,s(R.string.focus_title));p.row("move",s(R.string.motion_title),s(R.string.menu_motion_hint),()->FocusMotionPopup.show(a,applied));p.row("grid",s(R.string.effects_idle_title),s(R.string.menu_idle_hint),()->TileEffectsPopup.show(a,false,applied));p.show();}
    private void status() {
        Config cfg = Config.load(a);
        SettingsSheet p = new SettingsSheet(a, "Uhr, Wetter & Kopfzeile");
        p.toggle(s(R.string.top_bar_minimal), s(R.string.top_bar_minimal_hint),
                prefs.getBoolean(TopBarStyle.MINIMAL, false),
                on -> changed(prefs.edit().putBoolean(TopBarStyle.MINIMAL, on)));
        p.toggle(s(R.string.top_bar_minimal_date), s(R.string.top_bar_minimal_date_hint),
                prefs.getBoolean(CompactHeader.SHOW_DATE, false),
                on -> changed(prefs.edit().putBoolean(CompactHeader.SHOW_DATE, on)));
        TypographyPopup.appendFont(a, p, Typography.HOME_CLOCK, s(R.string.typography_clock), applied);
        p.row("cloud", "OpenWeather", "Stadt, Wetteranzeige und Aktualisierung", this::weather);
        p.row("move", s(R.string.header_title), s(R.string.header_menu_hint), () -> {
            if (a instanceof MainActivity) {
                MainActivity home = (MainActivity) a;
                HeaderLayoutPopup.show(a, home.headerLayout(), home::refreshHeaderLayout);
            }
        });
        p.group(s(R.string.menu_labels));
        p.toggle(s(R.string.menu_sources), s(R.string.menu_icon_text),
                prefs.getBoolean("pill_text_inputs", !cfg.iconOnlyInputs),
                on -> changed(prefs.edit().putBoolean("pill_text_inputs", on)));
        p.toggle(s(R.string.menu_network), s(R.string.menu_icon_text),
                prefs.getBoolean("pill_text_network", !cfg.iconOnlyButtons || cfg.wifiLabelWidth > 0),
                on -> changed(prefs.edit().putBoolean("pill_text_network", on)));
        p.toggle(s(R.string.settings), s(R.string.menu_icon_text),
                prefs.getBoolean("pill_text_settings", !cfg.iconOnlyButtons && !cfg.topMenu),
                on -> changed(prefs.edit().putBoolean("pill_text_settings", on)));
        p.group(s(R.string.menu_icons));
        p.toggle(s(R.string.sleep_show_icon), s(R.string.menu_sleep_icon_hint),
                prefs.getBoolean(SleepTimer.SHOW, false),
                on -> changed(prefs.edit().putBoolean(SleepTimer.SHOW, on)));
        p.show();
    }
    private void audio(){SettingsSheet p=new SettingsSheet(a,s(R.string.menu_audio));NavigationSoundSettings.append(a,p);p.toggle(s(R.string.cec_volume_enable),s(R.string.menu_cec_hint),prefs.getBoolean(CecVolumeOverlay.KEY,false),on->{boolean connect=on&&!prefs.getBoolean(CecVolumeOverlay.KEY,false)&&!SonosSettings.enabled(a);changed(prefs.edit().putBoolean(CecVolumeOverlay.KEY,on));if(connect)HomeKeyService.connectLocalCec();});SonosSettings.append(a,p);VolumeStyle[] styles=VolumeStyle.values();p.options("volume",s(R.string.menu_volume_style),java.util.Arrays.stream(styles).map(v->s(v.label())).toArray(String[]::new),i->styles[i].id.equals(prefs.getString(VolumeStyle.KEY,"glass")),i->changed(prefs.edit().putString(VolumeStyle.KEY,styles[i].id)));VolumeAppearanceSettings.append(a,p);p.show();}
    private void weather(){SettingsSheet p=new SettingsSheet(a,s(R.string.weather_tab));WeatherPanel weather=new WeatherPanel(a);weather.setOnChanged(()->{if(weather.validQuiet()){weather.save();applied.run();}});p.content(weather.view);p.dialog.setOnDismissListener(d->{if(weather.validQuiet()&&weather.changed()){weather.save();applied.run();}weather.close();});p.show();}
    private void rest(){SettingsSheet p=new SettingsSheet(a,s(R.string.menu_rest));p.group(s(R.string.idle_clock_tab));p.row("photo",s(R.string.saver_title),s(R.string.saver_menu_hint),()->SaverSettings.open(a));int[] times={0,1,2,5,10};p.options("moon",s(R.string.menu_clock_time),new String[]{"Aus","1 min","2 min","5 min","10 min"},i->prefs.getInt(IdleClockPanel.KEY,Config.load(a).homeIdleClockMinutes)==times[i],i->changed(prefs.edit().putInt(IdleClockPanel.KEY,times[i])));p.row("timer",s(R.string.idle_clock_preview),s(R.string.menu_preview_hint),()->{p.dialog.dismiss();a.startActivity(new Intent(a,ClockActivity.class));});p.info(s(R.string.idle_clock_protection));p.group(s(R.string.sleep_title));p.row("timer",s(R.string.sleep_set),s(R.string.menu_sleep_duration),()->SleepTimerPopup.show(a,applied));p.toggle(s(R.string.sleep_show_icon),s(R.string.menu_sleep_icon_hint),prefs.getBoolean(SleepTimer.SHOW,false),on->changed(prefs.edit().putBoolean(SleepTimer.SHOW,on)));p.info(s(R.string.sleep_colors));p.show();}
    private void clockTimes(){SettingsSheet p=new SettingsSheet(a,s(R.string.menu_clock_time));for(int n:new int[]{0,1,2,5,10})p.choice("moon",n==0?s(R.string.idle_clock_off):n+" min",null,()->prefs.getInt(IdleClockPanel.KEY,Config.load(a).homeIdleClockMinutes)==n,()->changed(prefs.edit().putInt(IdleClockPanel.KEY,n)));p.show();}
    // Existing PIN, weather and other custom dialogs use these compact pill controls.
    static ColorStateList colors(){return new ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{0xFF111827,Color.WHITE});}
    static TextView button(Activity a,String text){TextView v=new TextView(a);v.setId(View.generateViewId());v.setText(text);v.setTextSize(14);v.setTextColor(colors());v.setBackgroundResource(R.drawable.pill_bg);v.setGravity(Gravity.CENTER);v.setFocusable(true);v.setFocusableInTouchMode(true);v.setOnTouchListener((view,event)->{if(event.getAction()==android.view.MotionEvent.ACTION_DOWN)view.requestFocus();return false;});v.setClickable(true);return v;}
}
