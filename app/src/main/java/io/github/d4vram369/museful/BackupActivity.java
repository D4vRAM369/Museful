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
        LinearLayout box=Ui.page(this,getString(R.string.backup),getString(R.string.backup_intro));
        state=Ui.text(box,"",16,Ui.ACCENT);state.setVisibility(android.view.View.GONE);
        state.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Ui.section(box,getString(R.string.export_title));
        Ui.text(box,getString(R.string.export_text,SHORTEST),15,Ui.TEXT);
        EditText first=secret(box,getString(R.string.password)),second=secret(box,getString(R.string.password_again));
        Ui.primary(box,getString(R.string.export),()->{
            if(busy)return;
            if(first.length()<SHORTEST){first.setError(getString(R.string.password_short,SHORTEST));first.requestFocus();return;}
            if(!first.getText().toString().equals(second.getText().toString())){second.setError(getString(R.string.password_differs));second.requestFocus();return;}
            char[] password=chars(first);
            unlock(Backup.locked(this),()->{first.setText("");second.setText("");export(password);});
        });
        Ui.section(box,getString(R.string.import_title));
        Ui.text(box,getString(R.string.import_text),15,Ui.TEXT);
        Ui.button(box,getString(R.string.import_choose),()->{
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
        work(getString(R.string.exporting),getString(R.string.export_failed),()->{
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
        catch(ActivityNotFoundException e){sealed=null;Ui.error(this,getString(R.string.no_picker));}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        Uri uri=result==RESULT_OK&&data!=null?data.getData():null;
        if(code==SAVE){
            byte[] bytes=sealed;sealed=null;
            if(uri==null){say(getString(R.string.export_none));return;}
            work(getString(R.string.saving),getString(R.string.export_save_failed),()->{
                try{
                    if(bytes==null)throw new IOException(); // Android cerró Museful mientras se elegía la carpeta
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){out.write(bytes);}
                    if(!Arrays.equals(bytes,read(uri)))throw new IOException(); // una copia rota es peor que ninguna
                }catch(Exception e){
                    try{DocumentsContract.deleteDocument(getContentResolver(),uri);}catch(Exception ignored){}
                    throw e;
                }
                return ()->say(getString(R.string.export_done));
            });
        }else if(code==OPEN&&uri!=null)work(getString(R.string.reading),getString(R.string.read_failed),()->{
            byte[] all=read(uri);
            return ()->{if(BackupBox.mine(all))ask(all);else Ui.error(this,getString(R.string.not_backup));};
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
        EditText field=secret(box,getString(R.string.backup_password));
        show(new AlertDialog.Builder(this).setTitle(R.string.backup_unlock).setView(box).setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.open,(d,w)->{
            char[] password=chars(field);
            work(getString(R.string.backup_opening),getString(R.string.backup_wrong),()->{
                byte[] plain;
                try{plain=BackupBox.open(all,password);}finally{Arrays.fill(password,'\0');}
                JSONObject copy;
                try{copy=Backup.check(new String(plain,StandardCharsets.UTF_8));}finally{Arrays.fill(plain,(byte)0);}
                int notes=copy.getJSONArray("notes").length();
                String text=getString(R.string.import_summary,notes,copy.getJSONArray("reminders").length(),copy.getJSONArray("phrases").length());
                return ()->show(new AlertDialog.Builder(this).setTitle(R.string.import_ask).setMessage(text).setNegativeButton(R.string.cancel,null)
                    .setPositiveButton(R.string.import_title,(x,y)->unlock(notes>0,()->restore(copy))));
            });
        }));
    }
    private void restore(JSONObject copy){
        work(getString(R.string.importing),getString(R.string.import_failed),()->{
            Backup.restore(this,copy);
            return ()->say(getString(R.string.import_done));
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
            Ui.error(this,getString(R.string.backup_no_lock));return;
        }
        signal=new CancellationSignal();
        new BiometricPrompt.Builder(this).setTitle(getString(R.string.confirm_you)).setSubtitle(getString(R.string.confirm_you_text)).setAllowedAuthenticators(methods).build()
            .authenticate(signal,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
                @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){if(!isDestroyed())then.run();}
                @Override public void onAuthenticationError(int code,CharSequence error){if(!isDestroyed())say(getString(R.string.unlock_cancelled));}
            });
    }
    @Override protected void onDestroy(){if(signal!=null)signal.cancel();super.onDestroy();}
}
