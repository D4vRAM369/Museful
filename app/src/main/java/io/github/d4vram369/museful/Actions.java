package io.github.d4vram369.museful;
import android.content.*;
import android.content.pm.*;
import java.util.*;

final class Actions {
    static final String[] IDS={"notes","remind","direct","quick","app","hide","original"};
    // Las primeras TOOLS abren algo. Las demás solo cambian lo que hace la capa.
    static final int TOOLS=5;
    static final String[] LABELS={"Secure Notes","RemindMe","Chat sin guardar","Respuestas rápidas","Abrir aplicación","Quitar botón","Dejar el de WhatsApp"};
    static final String[] SYMBOLS={"✎","◷","＋","⚡","↗","⊘","○"};
    static String label(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return LABELS[i];return LABELS[0];}
    static String symbol(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return SYMBOLS[i];return SYMBOLS[0];}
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
    static void launch(Context c,int slot){
        String id=get(c,slot);
        if(!opens(id))return;
        Intent intent;
        if("app".equals(id)){
            String pkg=prefs(c).getString("app."+profile(c)+"."+slot,"");
            intent=c.getPackageManager().getLaunchIntentForPackage(pkg);
            if(intent==null){Ui.toast(c,"Configura una aplicación para este botón.");return;}
        }else{
            intent=new Intent(c,"notes".equals(id)?NotesActivity.class:"remind".equals(id)?RemindersActivity.class:ToolsActivity.class);
            intent.putExtra("tool",id);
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
