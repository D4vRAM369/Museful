package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;

/** Introducción en tres pasos: qué hace, qué quieres en cada botón y permiso para taparlos. */
public final class OnboardingActivity extends Activity {
    private static final int LAST=2;
    private int step;
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(b!=null)step=b.getInt("step");}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("step",step);}
    // Se redibuja al volver de Ajustes para mostrar si el permiso ya está activo.
    @Override protected void onResume(){super.onResume();show();}
    private void show(){
        String progress="Paso "+(step+1)+" de "+(LAST+1);
        boolean layer=Layer.included(this);
        LinearLayout box;
        if(step==0){
            box=Ui.page(this,"Haz útil a Muse.",progress);
            Ui.text(box,"WhatsApp muestra dos botones de IA sobre el de Nuevo chat. Museful los tapa y pone en su sitio lo que tú elijas.",17,Ui.TEXT);
            Ui.section(box,"✎  Secure Notes");
            Ui.text(box,"Notas cifradas en tu móvil, con huella o PIN.",15,Ui.MUTED);
            Ui.section(box,"◷  RemindMe");
            Ui.text(box,"Avisos que no muestran su contenido en la notificación.",15,Ui.MUTED);
            Ui.text(box,"No modifica WhatsApp ni desactiva su IA: coloca una capa encima.",14,Ui.MUTED);
        }else if(step==1){
            box=Ui.page(this,"Elige qué hace cada botón.",progress);
            Ui.text(box,layer?"Toca un botón para reemplazarlo, quitarlo de la vista o dejar el original."
                :"Toca un botón para elegir su herramienta.",16,Ui.TEXT);
            Slots.show(this,box,this::show);
        }else{
            box=Ui.page(this,layer?"Un permiso para tapar los botones.":"Esta versión no tapa botones.",progress);
            if(!layer)Ui.text(box,"La variante basic incluye notas, avisos y herramientas. Para actuar sobre WhatsApp, instala encima la versión completa: conserva tus datos.",16,Ui.TEXT);
            else{
                Ui.text(box,"Museful necesita Accesibilidad para saber dónde están los dos botones y poner algo encima.",17,Ui.TEXT);
                Ui.text(box,"El permiso permite consultar el contenido de la ventana activa, también conversaciones. Museful solo busca esos botones. No guarda ni envía nada y no tiene acceso a Internet.",15,Ui.MUTED);
                if(Layer.authorized(this))Ui.section(box,"✓  Permiso activado");
                else Ui.button(box,"Dar permiso de Accesibilidad",()->Layer.request(this));
                Ui.text(box,"Sin el permiso, las notas y los avisos funcionan igual.",14,Ui.MUTED);
            }
        }
        boolean pending=step==LAST&&layer&&!Layer.authorized(this);
        Ui.button(box,step<LAST?"Siguiente":pending?"Terminar sin tapar los botones":"Empezar",()->{if(step<LAST){step++;show();}else done();});
        if(step>0)Ui.button(box,"Atrás",()->{step--;show();});
    }
    private void done(){
        Actions.prefs(this).edit().putBoolean("onboarded",true).apply();
        startActivity(new Intent(this,HomeActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));finish();
    }
}
