package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.util.*;

public final class HomeActivity extends Activity {
    @Override protected void onCreate(Bundle b){super.onCreate(b);}
    @Override protected void onResume(){super.onResume();show();}
    private void show(){
        LinearLayout box=Ui.page(this,"Haz tuyos los botones.","Museful · 0.1.0 alpha");
        Ui.section(box,"Tus herramientas");
        Ui.button(box,"✎  Secure Notes",()->startActivity(new Intent(this,NotesActivity.class)));
        Ui.button(box,"◷  RemindMe",()->startActivity(new Intent(this,RemindersActivity.class)));
        Ui.section(box,"Perfil de los dos accesos");
        String[] profiles={"Personal","WhatsApp","A tu gusto"};
        Ui.button(box,profiles[Actions.profile(this)]+"  ▾",()->new AlertDialog.Builder(this).setTitle("Elegir perfil")
            .setSingleChoiceItems(profiles,Actions.profile(this),(d,which)->{
                Actions.prefs(this).edit().putInt("profile",which).apply();d.dismiss();show();
            }).setNegativeButton("Cancelar",null).show());
        for(int i=0;i<2;i++){
            final int slot=i;String id=Actions.get(this,i);
            Ui.button(box,(i==0?"Superior · ":"Inferior · ")+Actions.label(id),()->choose(slot));
            Ui.button(box,"Probar "+Actions.label(id),()->Actions.launch(this,slot));
        }
        if(hasLayer())layerSection(box);
        Ui.text(box,"Sin conexión a Internet ni copias de seguridad. Las notas se pierden al desinstalar o perder las claves del dispositivo. Esta alpha necesita pruebas físicas antes de guardar información importante.",13,Ui.MUTED);
    }
    // Por nombre y no por clase: la variante basic no compila MuseService.
    private ComponentName layer(){return new ComponentName(this,"io.github.d4vram369.museful.MuseService");}
    private boolean hasLayer(){
        try{getPackageManager().getServiceInfo(layer(),0);return true;}
        catch(PackageManager.NameNotFoundException e){return false;}
    }
    private void layerSection(LinearLayout box){
        Ui.section(box,"Capa de accesibilidad");
        Switch enabled=new Switch(this);enabled.setText(R.string.show_buttons);enabled.setTextColor(Ui.TEXT);
        enabled.setPadding(0,Ui.dp(this,10),0,Ui.dp(this,10));enabled.setChecked(Actions.prefs(this).getBoolean("enabled",true));
        enabled.setOnCheckedChangeListener((b,v)->Actions.prefs(this).edit().putBoolean("enabled",v).apply());box.addView(enabled);
        ComponentName component=layer();
        String services=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean active=false;
        if(services!=null)for(String service:services.split(":"))
            if(component.equals(ComponentName.unflattenFromString(service)))active=true;
        Ui.text(box,active?"Servicio autorizado por Android.":"Servicio pendiente de activación manual.",14,Ui.MUTED);
        Ui.button(box,"Abrir ajustes de accesibilidad",()->Ui.launch(this,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Ui.text(box,"El servicio coloca dos ventanas en el inicio de WhatsApp. Puede consultar la ventana activa, aunque Museful solo busca sus botones. No guarda conversaciones. Desaparece al salir de esa pantalla.",14,Ui.MUTED);
        Ui.text(box,"No reordena los chats ni desactiva la IA. La lista puede pasar por debajo de los nuevos botones. Las notas y los recordatorios también funcionan sin accesibilidad.",14,Ui.MUTED);
        Ui.button(box,"Pausar la capa",()->{Actions.prefs(this).edit().putBoolean("enabled",false).apply();show();});
    }
    private void choose(int slot){
        new AlertDialog.Builder(this).setTitle(slot==0?"Botón superior":"Botón inferior").setItems(Actions.LABELS,(d,index)->{
            if("app".equals(Actions.IDS[index]))chooseApp(slot);else{Actions.set(this,slot,Actions.IDS[index]);show();}
        }).setNegativeButton("Cancelar",null).show();
    }
    private void chooseApp(int slot){
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list=getPackageManager().queryIntentActivities(launcher,0);
        list.sort(Comparator.comparing(x->x.loadLabel(getPackageManager()).toString(),String.CASE_INSENSITIVE_ORDER));
        String[] names=new String[list.size()];
        for(int i=0;i<names.length;i++)names[i]=list.get(i).loadLabel(getPackageManager())+" · "+list.get(i).activityInfo.packageName;
        new AlertDialog.Builder(this).setTitle("Aplicación de destino").setItems(names,(d,index)->{
            String pkg=list.get(index).activityInfo.packageName;
            Actions.prefs(this).edit().putString("app."+Actions.profile(this)+"."+slot,pkg).apply();
            Actions.set(this,slot,"app");show();
        }).setNegativeButton("Cancelar",null).show();
    }
}
