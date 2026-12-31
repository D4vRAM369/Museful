package io.github.d4vram369.museful;
import android.app.Instrumentation;
import android.os.Bundle;
import android.content.Context;

public final class DeviceChecks extends Instrumentation {
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            String before=Reminders.read(c).toString();
            Context unavailable=new android.content.ContextWrapper(c){
                @Override public Object getSystemService(String name){
                    return android.content.Context.ALARM_SERVICE.equals(name)?null:super.getSystemService(name);
                }
            };
            boolean schedulerFailed=false;
            try{Reminders.add(unavailable,"Prueba de fallo",System.currentTimeMillis()+3600000);}
            catch(NullPointerException expected){schedulerFailed=true;}
            if(!schedulerFailed||!before.equals(Reminders.read(c).toString()))throw new AssertionError("Unscheduled entry persisted");
            // Preferencias aparte: la prueba no toca la configuración del usuario.
            Context isolated=new android.content.ContextWrapper(c){
                @Override public android.content.SharedPreferences getSharedPreferences(String n,int mode){return super.getSharedPreferences("instrumentation",mode);}
            };
            Actions.prefs(isolated).edit().clear().commit();
            Actions.set(isolated,0,"app");Actions.set(isolated,1,"hide");
            Actions.prefs(isolated).edit().putString("app.0.0","demo").commit();
            Actions.swap(isolated);
            if(!"hide".equals(Actions.get(isolated,0))||!"app".equals(Actions.get(isolated,1))
                ||!"demo".equals(Actions.prefs(isolated).getString("app.0.1","")))throw new AssertionError("Swap");
            if(Actions.opens("hide")||Actions.opens("original")||!Actions.opens("app"))throw new AssertionError("Opens");
            Actions.reset(isolated);
            if(!"notes".equals(Actions.get(isolated,0))||!"remind".equals(Actions.get(isolated,1)))throw new AssertionError("Reset");
            c.deleteSharedPreferences("instrumentation");
            String name="instrumentation-"+System.nanoTime();
            SealedFile file=new SealedFile(c,name,false);
            if(!file.read().isEmpty())throw new AssertionError("New file");
            file.write("Texto de prueba");
            if(!"Texto de prueba".equals(new SealedFile(c,name,false).read()))throw new AssertionError("Persistence");
            // El borrador de Secure Notes se borra y se vuelve a crear con la misma clave.
            file.delete();
            if(file.exists()||!file.read().isEmpty())throw new AssertionError("Delete");
            file.write("Texto de prueba");
            java.io.File disk=new java.io.File(c.getFilesDir(),name+".sealed");
            byte[] raw=java.nio.file.Files.readAllBytes(disk.toPath());raw[raw.length-1]^=1;
            java.nio.file.Files.write(disk.toPath(),raw);
            try{file.read();throw new AssertionError("Tampered data accepted");}
            catch(java.security.GeneralSecurityException expected){}
            if(!java.util.Arrays.equals(raw,java.nio.file.Files.readAllBytes(disk.toPath())))throw new AssertionError("Corruption overwritten");
            java.security.KeyStore store=java.security.KeyStore.getInstance("AndroidKeyStore");store.load(null);
            store.deleteEntry("museful."+name+".v1");disk.delete();
            result.putString("stream","PASS Keystore persistence, corruption rejection and scheduling failure preservation");
            finish(android.app.Activity.RESULT_OK,result);
        }catch(Exception|AssertionError e){
            result.putString("stream","FAIL "+e.getClass().getSimpleName());finish(android.app.Activity.RESULT_CANCELED,result);
        }
    }
}
