package com.gathin.tvhome;
import android.app.Activity;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.TextView;
import java.util.*;
/** Applies only paint. App adapters, D-pad focus, icon sizing and header positions are untouched. */
final class SurfaceThemeController {
    private final Activity a;private final SharedPreferences prefs;private final Runnable widgets;
    private final Map<TextView,Original> originals=new LinkedHashMap<>();
    private final List<View> appButtons;
    private static final class Original{final Drawable background;final ColorStateList ink,tint;Original(TextView v){background=v.getBackground();ink=v.getTextColors();tint=v.getCompoundDrawableTintList();}}
    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(p,key)->{if(key!=null&&key.startsWith(SurfaceThemes.P)){changed();}};
    SurfaceThemeController(Activity a,List<View> appButtons,Runnable widgets){
        this.a=a;this.widgets=widgets;this.appButtons=appButtons;
        prefs=a.getSharedPreferences(Config.SETTINGS_NAME,0);
        ViewGroup bar=a.findViewById(R.id.topButtons);
        for(int i=0;i<bar.getChildCount();i++){
            if(bar.getChildAt(i) instanceof TextView){
                TextView button=(TextView)bar.getChildAt(i);
                originals.put(button,new Original(button));
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener);
        apply();
    }
    private void changed(){apply();widgets.run();}
    void apply(){
        String id=SurfaceThemes.resolve(prefs,SurfaceThemes.BUTTON);
        boolean minimal=prefs.getBoolean(TopBarStyle.MINIMAL,false);
        for(Map.Entry<TextView,Original> entry:originals.entrySet()){
            TextView button=entry.getKey();
            Original original=entry.getValue();
            if(minimal){
                button.setBackgroundResource(R.drawable.top_bar_minimal_bg);
                button.setTextColor(TopBarStyle.INK);
                if(button.getId()!=R.id.btnVpn){
                    button.setCompoundDrawableTintList(original.tint==null?null:TopBarStyle.INK);
                }
            }else if("original".equals(id)||appButtons.contains(button)){
                button.setBackground(original.background);
                button.setTextColor(original.ink);
                button.setCompoundDrawableTintList(original.tint);
            }else{
                SurfaceStyle style=SurfaceStyle.of(id,true);
                button.setBackground(SurfaceThemes.background(a,id,true));
                button.setTextColor(SurfaceThemes.ink(style));
                button.setCompoundDrawableTintList(SurfaceThemes.ink(style));
            }
        }
        applySleep();
    }
    void applySleep(){
        TextView button=a.findViewById(R.id.btnSleep);
        if(button==null)return;
        int active=SleepPolicy.color(android.os.SystemClock.elapsedRealtime(),SleepTimer.end(a));
        if(active==0){
            button.setCompoundDrawableTintList(button.getTextColors());
        }else if(prefs.getBoolean(TopBarStyle.MINIMAL,false)){
            button.setCompoundDrawableTintList(TopBarStyle.statusInk(active));
        }else{
            SurfaceStyle style=SurfaceStyle.of(SurfaceThemes.resolve(prefs,SurfaceThemes.BUTTON),true);
            button.setCompoundDrawableTintList(new ColorStateList(
                    new int[][]{{android.R.attr.state_focused},{}},new int[]{style.focusInk,active}));
        }
    }
    void close(){prefs.unregisterOnSharedPreferenceChangeListener(listener);}
}
