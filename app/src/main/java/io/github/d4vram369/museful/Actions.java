package io.github.d4vram369.museful;
import android.content.*;
import android.content.pm.*;
import java.util.*;

final class Actions {
    static final String[] IDS={"notes","remind","direct","quick","app","hide","original"};
    // Las primeras TOOLS abren algo. Las demás solo cambian lo que hace la capa.
    static final int TOOLS=5;
    static final int[] LABELS={R.string.tool_notes,R.string.tool_remind,R.string.tool_direct,R.string.tool_quick,R.string.tool_app,R.string.tool_hide,R.string.tool_original};
    // Los mismos en la app y sobre WhatsApp.
    static final int[] ICONS={R.drawable.ic_write,R.drawable.ic_clock,R.drawable.ic_chat,R.drawable.ic_bolt,R.drawable.ic_open,R.drawable.ic_off,R.drawable.ic_ring};
    static final int[] DETAILS={R.string.detail_notes,R.string.detail_remind,
        R.string.detail_direct,R.string.detail_quick,R.string.detail_app,
        R.string.detail_hide,R.string.detail_original};
    static int index(String id){return Math.max(0,Arrays.asList(IDS).indexOf(id));}
    static String label(Context c,String id){return c.getString(LABELS[index(id)]);}
    static String[] labels(Context c){return Arrays.stream(LABELS).mapToObj(c::getString).toArray(String[]::new);}
    static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("settings",Context.MODE_PRIVATE);}
    static boolean opens(String id){return Arrays.asList(IDS).indexOf(id)<TOOLS;}
    static int theme(Context c){return prefs(c).getInt("theme",0);}
    static int profile(Context c){return prefs(c).getInt("profile",0);}
    static String get(Context c,int slot){
        String fallback=profile(c)==1?(slot==0?"direct":"quick"):(slot==0?"notes":"remind");
        return prefs(c).getString("action."+profile(c)+"."+slot,fallback);
    }
    static void set(Context c,int slot,String id){prefs(c).edit().putString("action."+profile(c)+"."+slot,id).apply();}
    /** Intercambia también la aplicación elegida para cada botón. */
    static void swap(Context c){
        String action="action."+profile(c)+".",app="app."+profile(c)+".";
        String[] ids={get(c,0),get(c,1)},apps={prefs(c).getString(app+0,""),prefs(c).getString(app+1,"")};
        prefs(c).edit().putString(action+0,ids[1]).putString(action+1,ids[0]).putString(app+0,apps[1]).putString(app+1,apps[0]).apply();
    }
    static void reset(Context c){
        SharedPreferences.Editor edit=prefs(c).edit();
        for(int slot=0;slot<2;slot++)edit.remove("action."+profile(c)+"."+slot).remove("app."+profile(c)+"."+slot);
        edit.apply();
    }
    static Intent tool(Context c,String id){
        return new Intent(c,"notes".equals(id)?NotesActivity.class:"remind".equals(id)?RemindersActivity.class:ToolsActivity.class).putExtra("tool",id);
    }
    private static Intent appIntent(Context c,int slot){
        return c.getPackageManager().getLaunchIntentForPackage(prefs(c).getString("app."+profile(c)+"."+slot,""));
    }
    /** La aplicación elegida para un botón; null si no hay o ya no está instalada. */
    static ActivityInfo app(Context c,int slot){
        Intent intent=appIntent(c,slot);
        return intent==null?null:intent.resolveActivityInfo(c.getPackageManager(),0);
    }
    static void launch(Context c,int slot){
        String id=get(c,slot);
        if(!opens(id))return;
        Intent intent;
        if("app".equals(id)){
            intent=appIntent(c,slot);
            if(intent==null){Ui.toast(c,c.getString(R.string.app_missing));return;}
        }else{
            intent=tool(c,id);
        }
        if(!(c instanceof android.app.Activity)){
            // Desde la capa: sin animación, para que WhatsApp no se deslice y asome lo tapado.
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
            // Solo en pantallas propias: así «atrás» vuelve a WhatsApp y no a la portada de Museful.
            if(!"app".equals(id))intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK).putExtra("layer",true);
        }
        Ui.launch(c,intent);
    }
}
