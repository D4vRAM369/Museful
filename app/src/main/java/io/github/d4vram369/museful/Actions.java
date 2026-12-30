package io.github.d4vram369.museful;
import android.content.*;
import android.content.pm.*;
import java.util.*;

final class Actions {
    static final String[] IDS={"notes","remind","direct","quick","app"};
    static final String[] LABELS={"Secure Notes","RemindMe","Chat sin guardar","Respuestas rápidas","Abrir aplicación"};
    static final String[] SYMBOLS={"✎","◷","＋","⚡","↗"};
    static String label(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return LABELS[i];return LABELS[0];}
    static String symbol(String id){for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return SYMBOLS[i];return SYMBOLS[0];}
    static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("settings",Context.MODE_PRIVATE);}
    static int profile(Context c){return prefs(c).getInt("profile",0);}
    static String get(Context c,int slot){
        String fallback=profile(c)==1?(slot==0?"direct":"quick"):(slot==0?"notes":"remind");
        return prefs(c).getString("action."+profile(c)+"."+slot,fallback);
    }
    static void set(Context c,int slot,String id){prefs(c).edit().putString("action."+profile(c)+"."+slot,id).apply();}
    static void launch(Context c,int slot){
        String id=get(c,slot);
        Intent intent;
        if("app".equals(id)){
            String pkg=prefs(c).getString("app."+profile(c)+"."+slot,"");
            intent=c.getPackageManager().getLaunchIntentForPackage(pkg);
            if(intent==null){Ui.toast(c,"Configura una aplicación para este botón.");return;}
        }else{
            intent=new Intent(c,"notes".equals(id)?NotesActivity.class:"remind".equals(id)?RemindersActivity.class:ToolsActivity.class);
            intent.putExtra("tool",id);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        Ui.launch(c,intent);
    }
}
