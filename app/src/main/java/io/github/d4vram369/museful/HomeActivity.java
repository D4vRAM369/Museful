package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;

public final class HomeActivity extends Activity {
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        // Se cierra al abrir la introducción para que «atrás» salga de la app y no vuelva a lanzarla.
        if(!Actions.prefs(this).getBoolean("onboarded",false)){startActivity(new Intent(this,OnboardingActivity.class));finish();}
    }
    @Override protected void onResume(){super.onResume();if(!isFinishing())show();}
    private void show(){
        boolean layer=Layer.included(this);
        LinearLayout box=Ui.page(this,"Haz tuyos los botones.","Museful · 0.2.4 alpha"+(layer?"":" · sin capa"));
        if(layer&&!Layer.authorized(this)){
            Ui.section(box,"Falta un permiso");
            Ui.text(box,"Sin Accesibilidad, Museful no puede tapar los botones de WhatsApp.",15,Ui.TEXT);
            Ui.button(box,"Dar permiso de Accesibilidad",()->Layer.request(this));
        }
        Ui.section(box,"Tus herramientas");
        Ui.button(box,"✎  Secure Notes",()->startActivity(new Intent(this,NotesActivity.class)));
        Ui.button(box,"◷  RemindMe",()->startActivity(new Intent(this,RemindersActivity.class)));
        Ui.section(box,"Los dos botones");
        Slots.show(this,box,this::show);
        for(int i=0;i<2;i++){
            final int slot=i;String id=Actions.get(this,i);
            if(Actions.opens(id))Ui.button(box,"Probar "+Actions.label(id),()->Actions.launch(this,slot));
        }
        if(layer)layerSection(box);
        Ui.button(box,"Ver la introducción",()->startActivity(new Intent(this,OnboardingActivity.class)));
        Ui.text(box,"Sin conexión a Internet ni copias de seguridad. Las notas se pierden al desinstalar o perder las claves del dispositivo. Esta alpha necesita pruebas físicas antes de guardar información importante.",13,Ui.MUTED);
    }
    private void layerSection(LinearLayout box){
        Ui.section(box,"Capa sobre WhatsApp");
        Switch enabled=new Switch(this);enabled.setText(R.string.show_buttons);enabled.setTextColor(Ui.TEXT);
        enabled.setPadding(0,Ui.dp(this,10),0,Ui.dp(this,10));enabled.setChecked(Actions.prefs(this).getBoolean("enabled",true));
        enabled.setOnCheckedChangeListener((b,v)->Actions.prefs(this).edit().putBoolean("enabled",v).apply());box.addView(enabled);
        if(Layer.authorized(this)){
            Ui.text(box,"Permiso de Accesibilidad activado.",14,Ui.MUTED);
            Ui.button(box,"Abrir ajustes de Accesibilidad",()->Ui.launch(this,new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
        String[] themes={"Como el sistema","Claro","Oscuro"};
        Ui.button(box,"Tema de WhatsApp: "+themes[Actions.theme(this)]+"  ▾",()->new AlertDialog.Builder(this).setTitle("Tema de WhatsApp")
            .setSingleChoiceItems(themes,Actions.theme(this),(d,which)->{
                Actions.prefs(this).edit().putInt("theme",which).apply();d.dismiss();show();
            }).setNegativeButton("Cancelar",null).show());
        Ui.text(box,"«Quitar» tapa el botón con el color de fondo de WhatsApp. No desplaza los chats, así que puede cubrir la hora de alguno. Tampoco desactiva la IA.",14,Ui.MUTED);
    }
}
