package io.github.d4vram369.museful;
import android.app.Activity;
import android.content.Context;
import android.content.res.*;
import android.graphics.drawable.ColorDrawable;
import android.view.*;

/** Pantalla de Museful con el aspecto elegido: 0 sistema, 1 claro, 2 oscuro. */
abstract class Screen extends Activity {
    private Context skin; // de aquí salen siempre los colores y el tema, para que no se mezclen dos aspectos
    static int look(Context c){return Actions.prefs(c).getInt("look",0);}
    @Override protected void attachBaseContext(Context base){super.attachBaseContext(base);dress();}
    @Override public Resources getResources(){return skin==null?super.getResources():skin.getResources();}
    @Override public Resources.Theme getTheme(){return skin==null?super.getTheme():skin.getTheme();}
    private void dress(){
        int look=look(getBaseContext());
        ContextThemeWrapper themed=new ContextThemeWrapper(getBaseContext(),R.style.Screen);
        skin=themed;
        if(look==0)return;
        // Solo esta pantalla: si cambiara la app entera, MuseService creería que WhatsApp cambió de tema.
        Configuration c=new Configuration();
        c.fontScale=0; // 0 = no tocar; el valor por defecto anularía el tamaño de letra del usuario
        c.uiMode=look==1?Configuration.UI_MODE_NIGHT_NO:Configuration.UI_MODE_NIGHT_YES;
        themed.applyOverrideConfiguration(c);
    }
    /** Cambia el aspecto sin reiniciar la pantalla, que parpadearía. Después hay que volver a dibujar el contenido. */
    void look(int look){
        Actions.prefs(this).edit().putInt("look",look).apply();dress();
        Window w=getWindow();int bg=getColor(R.color.bg);
        w.setBackgroundDrawable(new ColorDrawable(bg));w.setStatusBarColor(bg);w.setNavigationBarColor(bg);
        boolean light=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_YES;
        int bars=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        w.getInsetsController().setSystemBarsAppearance(light?bars:0,bars);
    }
}
