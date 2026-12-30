package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.provider.Settings;

/** Estado y permiso de la capa sobre WhatsApp. */
final class Layer {
    // Por nombre y no por clase: la variante basic no compila MuseService.
    private static ComponentName service(Context c){return new ComponentName(c,"io.github.d4vram369.museful.MuseService");}
    static boolean included(Context c){
        try{c.getPackageManager().getServiceInfo(service(c),0);return true;}
        catch(PackageManager.NameNotFoundException e){return false;}
    }
    static boolean authorized(Context c){
        String services=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if(services!=null)for(String name:services.split(":"))
            if(service(c).equals(ComponentName.unflattenFromString(name)))return true;
        return false;
    }
    // Android no deja conceder accesibilidad desde un diálogo: se explica y se abre Ajustes.
    static void request(Activity a){
        new AlertDialog.Builder(a).setTitle("Permiso de Accesibilidad")
            .setMessage("Con este permiso, Museful puede consultar el contenido de la ventana activa, también conversaciones. "
                +"Solo lo usa para localizar los dos botones de IA de WhatsApp y tapar su posición. "
                +"No guarda ni envía nada: la app no tiene acceso a Internet.\n\n"
                +"En la pantalla siguiente toca Museful y activa el servicio. Puedes retirarlo allí cuando quieras.")
            .setPositiveButton("Aceptar y abrir Ajustes",(d,w)->Ui.launch(a,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .setNegativeButton("Ahora no",null).show();
    }
}
