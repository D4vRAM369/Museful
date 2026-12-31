package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.hardware.biometrics.*;
import android.net.Uri;
import android.os.*;
import android.provider.DocumentsContract;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Exporta e importa la copia. El archivo se elige con el selector de Android: no hace falta permiso de archivos ni Internet. */
public final class BackupActivity extends Screen {
    private static final int SAVE=1,OPEN=2,SHORTEST=8,LARGEST=20<<20;
    private byte[] sealed; // copia ya cifrada, a la espera de que se elija dónde guardarla
    private TextView state;
    private boolean busy;
    private CancellationSignal signal;
    private interface Work{Runnable run() throws Exception;}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout box=Ui.page(this,"Copia de seguridad","Un archivo cifrado con tus notas, recordatorios, frases y ajustes.");
        state=Ui.text(box,"",16,Ui.ACCENT);state.setVisibility(android.view.View.GONE);
        state.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Ui.section(box,"Exportar");
        Ui.text(box,"Elige una contraseña de al menos "+SHORTEST+" caracteres. Sin ella nadie puede abrir la copia, tampoco tú: no se puede recuperar.",15,Ui.TEXT);
        EditText first=secret(box,"Contraseña"),second=secret(box,"Repite la contraseña");
        Ui.primary(box,"Exportar copia",()->{
            if(busy)return;
            if(first.length()<SHORTEST){first.setError("Usa al menos "+SHORTEST+" caracteres");first.requestFocus();return;}
            if(!first.getText().toString().equals(second.getText().toString())){second.setError("No coincide con la anterior");second.requestFocus();return;}
            char[] password=chars(first);
            unlock(Backup.locked(this),()->{first.setText("");second.setText("");export(password);});
        });
        Ui.section(box,"Importar");
        Ui.text(box,"Se suma a lo que ya tienes, sin borrar ni repetir nada. Los ajustes sí se cambian por los de la copia.",15,Ui.TEXT);
        Ui.button(box,"Elegir una copia",()->{
            if(!busy)pick(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"),OPEN);
        });
    }
    private EditText secret(LinearLayout box,String hint){
        EditText e=Ui.input(box,hint,false);
        e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);return e;
    }
    private static char[] chars(EditText e){char[] c=new char[e.length()];e.getText().getChars(0,c.length,c,0);return c;}
    private void export(char[] password){
        work("Cifrando la copia…","No se pudo leer todo lo guardado, así que no se ha creado ninguna copia.",()->{
            byte[] plain=Backup.collect(this).toString().getBytes(StandardCharsets.UTF_8);
            byte[] done;
            try{done=BackupBox.seal(plain,password);}finally{Arrays.fill(plain,(byte)0);Arrays.fill(password,'\0');}
            return ()->{
                sealed=done;
                pick(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_TITLE,"Museful-"+java.time.LocalDate.now()+".museful"),SAVE);
            };
        });
    }
    @SuppressWarnings("deprecation") // la alternativa exige añadir AndroidX
    private void pick(Intent intent,int code){
        try{startActivityForResult(intent.addCategory(Intent.CATEGORY_OPENABLE),code);}
        catch(ActivityNotFoundException e){sealed=null;Ui.error(this,"Este móvil no tiene selector de archivos.");}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
        if(code==SAVE){
            byte[] bytes=sealed;sealed=null;
            if(uri==null){say("No se ha guardado ninguna copia.");return;}
            work("Guardando…","No se pudo guardar la copia. Prueba en otra carpeta.",()->{
                try{
                    if(bytes==null)throw new IOException(); // Android cerró Museful mientras se elegía la carpeta
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(bytes);}
                    if(!Arrays.equals(bytes,read(uri)))throw new IOException(); // una copia rota es peor que ninguna
                }catch(Exception e){
                    try{DocumentsContract.deleteDocument(getContentResolver(),uri);}catch(Exception ignored){}
                    throw e;
                }
                return ()->say("Copia guardada y comprobada.");
            });
        }else if(code==OPEN&&uri!=null)work("Leyendo…","No se pudo leer el archivo.",()->{
            byte[] all=read(uri);
            return ()->{if(BackupBox.mine(all))ask(all);else Ui.error(this,"Ese archivo no es una copia de Museful.");};
        });
    }
    private byte[] read(Uri uri) throws IOException {
        try(InputStream in=getContentResolver().openInputStream(uri)){
            if(in==null)throw new IOException();
            ByteArrayOutputStream all=new ByteArrayOutputStream();byte[] part=new byte[8192]; // readNBytes no existe hasta Android 13
            for(int n;(n=in.read(part))>0;){all.write(part,0,n);if(all.size()>LARGEST)throw new IOException();}
            return all.toByteArray();
        }
    }
    private void ask(byte[] all){
        LinearLayout box=new LinearLayout(this);box.setPadding(Ui.dp(this,22),Ui.dp(this,8),Ui.dp(this,22),0);box.setOrientation(LinearLayout.VERTICAL);
        EditText field=secret(box,"Contraseña de la copia");
        show(new AlertDialog.Builder(this).setTitle("Abrir la copia").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Abrir",(d,w)->{
            char[] password=chars(field);
            work("Abriendo la copia…","La contraseña no es correcta o el archivo está dañado. No se ha cambiado nada.",()->{
                byte[] plain;
                try{plain=BackupBox.open(all,password);}finally{Arrays.fill(password,'\0');}
                JSONObject copy;
                try{copy=Backup.check(new String(plain,StandardCharsets.UTF_8));}finally{Arrays.fill(plain,(byte)0);}
                int notes=copy.getJSONArray("notes").length();
                String text="Notas: "+notes+"\nRecordatorios: "+copy.getJSONArray("reminders").length()+"\nFrases: "+copy.getJSONArray("phrases").length()
                    +"\n\nSe suman a lo que ya tienes. Tus ajustes se cambian por los de la copia.";
                return ()->show(new AlertDialog.Builder(this).setTitle("¿Importar esta copia?").setMessage(text).setNegativeButton("Cancelar",null)
                    .setPositiveButton("Importar",(x,y)->unlock(notes>0,()->restore(copy))));
            });
        }));
    }
    private void restore(JSONObject copy){
        work("Importando…","No se pudo importar todo. No se ha borrado nada: puedes repetirlo sin que se dupliquen datos.",()->{
            Backup.restore(this,copy);
            return ()->say("Copia importada.");
        });
    }
    private void show(AlertDialog.Builder builder){
        AlertDialog dialog=builder.create();dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
    }
    private void say(String text){state.setText(text);state.setVisibility(android.view.View.VISIBLE);state.requestRectangleOnScreen(new android.graphics.Rect(0,0,1,1));}
    /** Cifrar con contraseña tarda a propósito: fuera del hilo principal, para que la pantalla no se congele. */
    private void work(String doing,String failed,Work job){
        busy=true;say(doing);
        new Thread(()->{
            Runnable after;
            try{Runnable done=job.run();after=()->{state.setVisibility(android.view.View.GONE);done.run();};}
            catch(Exception|OutOfMemoryError e){after=()->{state.setVisibility(android.view.View.GONE);Ui.error(this,failed);};}
            Runnable last=after;
            runOnUiThread(()->{busy=false;if(!isDestroyed())last.run();});
        }).start();
    }
    /** Las notas solo se leen o escriben tras la huella o el PIN; sin notas de por medio no hace falta. */
    private void unlock(boolean needed,Runnable then){
        if(!needed){then.run();return;}
        int methods=BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL;
        if(getSystemService(BiometricManager.class).canAuthenticate(methods)!=BiometricManager.BIOMETRIC_SUCCESS){
            Ui.error(this,"Tus notas necesitan un bloqueo de pantalla. Configúralo en Ajustes.");return;
        }
        signal=new CancellationSignal();
        new BiometricPrompt.Builder(this).setTitle("Confirma que eres tú").setSubtitle("La copia incluye tus notas").setAllowedAuthenticators(methods).build()
            .authenticate(signal,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){if(!isDestroyed())then.run();}
                @Override public void onAuthenticationError(int code,CharSequence error){if(!isDestroyed())say("Desbloqueo cancelado. No se ha cambiado nada.");}
            });
    }
    @Override protected void onDestroy(){if(signal!=null)signal.cancel();super.onDestroy();}
}
