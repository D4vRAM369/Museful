package io.github.d4vram369.museful;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;

/** Introducción: el problema, la idea, todo lo que hace, tus botones y el permiso para taparlos. */
public final class OnboardingActivity extends Screen {
    private static final int LAST=4;
    private int step;
    private boolean entering=true; // los botones solo giran al llegar al paso, no al redibujarlo
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(b!=null){step=b.getInt("step");entering=false;}}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("step",step);}
    // Se redibuja al volver de Ajustes para mostrar si el permiso ya está activo.
    @Override protected void onResume(){super.onResume();show();}
    private void show(){
        boolean layer=Layer.included(this);
        LinearLayout box=Ui.shell(this);
        progress(box);
        if(step==0)problem(box);
        else if(step==1)idea(box,layer);
        else if(step==2)everything(box,layer);
        else if(step==3){
            Ui.title(box,"¿Qué quieres en cada uno?");
            Ui.text(box,"Toca un botón para cambiarlo. Podrás volver a hacerlo cuando quieras.",16,Ui.TEXT);
            Slots.show(this,box,this::show);
        }else permission(box,layer);
        entering=false;
        // Empuja los botones al final si sobra pantalla; si falta, se llega desplazando.
        box.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,1));
        if(step<LAST){
            Ui.primary(box,step==1?"Ver todo lo que hace":step==2?"Elegir mis botones":"Siguiente",()->go(1));
        }else if(layer&&!Layer.authorized(this)){
            Ui.primary(box,"Dar permiso de Accesibilidad",()->Layer.request(this));
            Ui.plain(box,"Ahora no",this::done);
        }else Ui.primary(box,"Empezar",this::done);
        if(step>0)Ui.plain(box,"Atrás",()->go(-1));
    }
    private void go(int by){step+=by;entering=true;show();}
    private void progress(LinearLayout box){
        LinearLayout bar=new LinearLayout(this);bar.setContentDescription("Paso "+(step+1)+" de "+(LAST+1));
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        for(int i=0;i<=LAST;i++){
            View part=new View(this);part.setBackground(Ui.shape(this,i<=step?R.color.primary:R.color.line,3,false));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,Ui.dp(this,5),1);if(i>0)lp.setMarginStart(Ui.dp(this,6));bar.addView(part,lp);
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=Ui.dp(this,10);box.addView(bar,lp);
    }
    private void problem(LinearLayout box){
        Ui.title(box,"Dos botones que no puedes quitar.");
        Ui.text(box,"Meta AI y Muse ocupan la esquina de tus chats. WhatsApp no te deja quitarlos y, sin root, Android tampoco.",16,Ui.TEXT);
        TextView[] hint=new TextView[1];
        box.addView(new Scene(this,()->hint[0].setText(R.string.stuck),false));
        hint[0]=Ui.text(box,"Toca uno e intenta quitarlo.",14,Ui.MUTED);
        hint[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }
    private void idea(LinearLayout box,boolean layer){
        Ui.title(box,"Si se quedan, que sirvan.");
        Ui.text(box,layer?"Museful pone encima dos botones tuyos: una nota, un recordatorio o la app que elijas."
            :"La versión completa de Museful pone encima dos botones tuyos. Esta incluye las herramientas, sin tapar nada.",16,Ui.TEXT);
        box.addView(new Scene(this,null,entering));
        Ui.text(box,"Muse + useful, «útil» en inglés. De ahí el nombre. No modifica WhatsApp ni desactiva su IA.",14,Ui.MUTED);
    }
    private void everything(LinearLayout box,boolean layer){
        Ui.title(box,"Todo lo que cabe en dos botones.");
        for(int i=0;i<Actions.TOOLS;i++)item(box,Actions.ICONS[i],Actions.LABELS[i],Actions.DETAILS[i]);
        if(layer)item(box,R.drawable.ic_off,"O nada","Quita el botón de la vista o deja el original.");
        LinearLayout profiles=new LinearLayout(this);profiles.setOrientation(LinearLayout.VERTICAL);
        profiles.setBackground(Ui.shape(this,R.color.card,18,true));int pad=Ui.dp(this,14);profiles.setPadding(pad,pad/2,pad,pad/2);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,Ui.dp(this,8),0,Ui.dp(this,14));box.addView(profiles,lp);
        Ui.text(profiles,"Tres perfiles, una pareja en cada uno",15,Ui.TEXT).setTypeface(Ui.MEDIUM);
        Ui.text(profiles,"Personal: notas y avisos.\nWhatsApp: chat y respuestas.\nA tu gusto: lo que tú pongas.",14,Ui.MUTED).setLineSpacing(Ui.dp(this,4),1);
    }
    private void permission(LinearLayout box,boolean layer){
        if(!layer){
            Ui.title(box,"Esta versión no tapa botones.");
            Ui.text(box,"La variante basic incluye notas, avisos y herramientas. Para actuar sobre WhatsApp, instala encima la versión completa: conserva tus datos.",16,Ui.TEXT);
            return;
        }
        boolean ready=Layer.authorized(this);
        Ui.title(box,ready?"Permiso activado.":"Falta un permiso.");
        Ui.text(box,"Museful necesita Accesibilidad para saber dónde están los dos botones y ponerse encima.",16,Ui.TEXT);
        item(box,R.drawable.ic_eye,"Qué permite","Consultar la ventana activa, también tus conversaciones.");
        item(box,R.drawable.ic_aim,"Para qué lo usa","Solo para localizar esos dos botones.");
        item(box,R.drawable.ic_lock,"Qué sale del móvil","Nada: la app no tiene acceso a Internet.");
        if(!ready)Ui.text(box,"Sin el permiso, las herramientas funcionan igual desde la app.",14,Ui.MUTED);
    }
    private void item(LinearLayout box,int icon,String name,String detail){
        ImageView v=Ui.icon(this,icon,R.color.bg,Ui.TEXT,24,0);v.setPadding(0,0,0,0);
        Ui.item(box,v,null,name,detail);
        v.getLayoutParams().width=v.getLayoutParams().height=Ui.dp(this,24); // sin caja, alineado con el título
    }
    private void done(){
        Actions.prefs(this).edit().putBoolean("onboarded",true).apply();
        startActivity(new Intent(this,HomeActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));finish();
    }
}
