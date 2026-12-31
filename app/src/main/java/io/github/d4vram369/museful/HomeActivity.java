package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;

public final class HomeActivity extends Screen {
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        // Se cierra al abrir la introducción para que «atrás» salga de la app y no vuelva a lanzarla.
        if(!Actions.prefs(this).getBoolean("onboarded",false)){startActivity(new Intent(this,OnboardingActivity.class));finish();}
    }
    private ScrollView scroll;
    private int position; // altura a la que estaba la pantalla, para no saltar arriba al redibujar o cambiar de aspecto
    @Override protected void onRestoreInstanceState(Bundle b){super.onRestoreInstanceState(b);position=b.getInt("position");}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(scroll!=null)b.putInt("position",scroll.getScrollY());}
    @Override protected void onResume(){super.onResume();if(!isFinishing())show();}
    private void show(){
        boolean layer=Layer.included(this);
        if(scroll!=null)position=scroll.getScrollY();
        LinearLayout box=Ui.page(this,"Haz tuyos los botones.","Museful 0.4.0 alpha"+(layer?"":", sin capa"));
        scroll=(ScrollView)box.getParent();
        // Antes del primer dibujo: con post() se vería un fotograma desde arriba.
        ScrollView fresh=scroll;
        fresh.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){fresh.getViewTreeObserver().removeOnPreDrawListener(this);fresh.scrollTo(0,position);return true;}
        });
        if(layer&&!Layer.authorized(this)){
            Ui.section(box,"Falta un permiso");
            Ui.text(box,"Sin Accesibilidad, Museful no puede tapar los botones de WhatsApp.",15,Ui.TEXT);
            Ui.primary(box,"Dar permiso de Accesibilidad",()->Layer.request(this));
        }
        Ui.section(box,"Tus herramientas");
        // Todas menos «Abrir aplicación», que depende de la que se elija en cada botón.
        for(int i=0;i<Actions.TOOLS-1;i++){
            String id=Actions.IDS[i];boolean dark=i%2==0;
            Ui.card(box,Ui.icon(this,Actions.ICONS[i],dark?R.color.slot_top:R.color.slot_bottom,dark?R.color.on_slot_top:R.color.on_slot_bottom,42,13),
                null,Actions.LABELS[i],Actions.DETAILS[i],false,()->Ui.launch(this,Actions.tool(this,id)));
        }
        Ui.section(box,"Los dos botones");
        Slots.show(this,box,this::show);
        for(int i=0;i<2;i++){
            final int slot=i;String id=Actions.get(this,i);
            if("app".equals(id))Ui.button(box,"Probar la aplicación "+(i==0?"de arriba":"de abajo"),()->Actions.launch(this,slot));
        }
        if(layer)layerSection(box);
        lookSection(box);
        Ui.section(box,"Copia de seguridad");
        Ui.text(box,"Guarda tus notas, recordatorios, frases y ajustes en un archivo cifrado, o recupéralos.",14,Ui.MUTED);
        Ui.button(box,"Exportar o importar",()->startActivity(new Intent(this,BackupActivity.class)));
        Ui.button(box,"Ver la introducción",()->startActivity(new Intent(this,OnboardingActivity.class)));
        Ui.text(box,"Sin conexión a Internet. Al desinstalar se pierde todo lo que no esté en una copia exportada. Esta alpha necesita pruebas físicas antes de guardar información importante.",13,Ui.MUTED);
    }
    private void lookSection(LinearLayout box){
        Ui.section(box,"Aspecto de Museful");
        Ui.text(box,"Cambia las pantallas de la app. El tema de WhatsApp se ajusta aparte.",14,Ui.MUTED);
        LinearLayout options=new LinearLayout(this);options.setBackground(Ui.shape(this,R.color.card,18,true));
        int pad=Ui.dp(this,4);options.setPadding(pad,pad,pad,pad);box.addView(options);
        String[] names={"Sistema","Claro","Oscuro"};
        for(int i=0;i<names.length;i++){
            final int which=i;boolean on=look(this)==i;
            Runnable pick=()->{if(!on){look(which);show();}};
            Button b=on?Ui.primary(options,names[i],pick):Ui.button(options,names[i],pick);
            if(!on)b.setBackground(Ui.shape(this,R.color.card,14,false));
            b.setSelected(on);b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        }
    }
    private void layerSection(LinearLayout box){
        Ui.section(box,"Capa sobre WhatsApp");
        Switch enabled=new Switch(this);enabled.setText(R.string.show_buttons);enabled.setTextColor(getColor(Ui.TEXT));
        enabled.setPadding(0,Ui.dp(this,10),0,Ui.dp(this,10));enabled.setChecked(Actions.prefs(this).getBoolean("enabled",true));
        enabled.setOnCheckedChangeListener((b,v)->Actions.prefs(this).edit().putBoolean("enabled",v).apply());box.addView(enabled);
        if(Layer.authorized(this)){
            Ui.text(box,"Permiso de Accesibilidad activado.",14,Ui.MUTED);
            Ui.button(box,"Abrir ajustes de Accesibilidad",()->Ui.launch(this,new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
        String[] themes={"Como el sistema","Claro","Oscuro"};
        Ui.card(box,null,"Tema de WhatsApp",themes[Actions.theme(this)],null,true,()->new AlertDialog.Builder(this).setTitle("Tema de WhatsApp")
            .setSingleChoiceItems(themes,Actions.theme(this),(d,which)->{
                Actions.prefs(this).edit().putInt("theme",which).apply();d.dismiss();show();
            }).setNegativeButton("Cancelar",null).show());
        Ui.text(box,"«Quitar» tapa el botón con el color de fondo de WhatsApp. No desplaza los chats, así que puede cubrir la hora de alguno. Tampoco desactiva la IA.",14,Ui.MUTED);
    }
}
