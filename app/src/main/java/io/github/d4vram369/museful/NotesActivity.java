package io.github.d4vram369.museful;

import android.app.*;
import android.hardware.biometrics.*;
import android.os.*;
import android.view.WindowManager;
import android.widget.*;
import org.json.*;

public final class NotesActivity extends Screen {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CancellationSignal signal;
    private boolean unlocked, authenticating, active, authorized;
    private JSONArray notes;
    private long unlockDeadline;
    private EditText editor;
    private int editing;        // posición de la nota abierta; -1 si es nueva
    private String original;    // su texto guardado, para saber si hay cambios
    private AlertDialog dialog;
    private final Runnable expire = () -> lock(getString(R.string.notes_expired));
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);Layer.returnOnBack(this); getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        showLocked(getString(R.string.notes_intro));
    }
    @Override protected void onResume() { super.onResume(); active=true; if(authorized){authorized=false;if(SystemClock.elapsedRealtime()<unlockDeadline)openVault();} }
    @Override protected void onPause() {
        active=false;
        lock(getString(R.string.notes_locked)); super.onPause();
    }
    private void showLocked(String message) {
        if(draft().exists())message+=" "+getString(R.string.notes_draft);
        LinearLayout box = Ui.page(this,"Secure Notes",message);
        Ui.button(box,getString(R.string.notes_unlock),this::authenticate);
        Ui.button(box,getString(R.string.notes_home),()->{ startActivity(new android.content.Intent(this,HomeActivity.class)); finish(); });
        Ui.text(box,getString(R.string.notes_requires),13,Ui.MUTED);
    }
    private void authenticate() {
        if (authenticating) return;
        int methods = BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
        BiometricManager manager = getSystemService(BiometricManager.class);
        if (manager.canAuthenticate(methods) != BiometricManager.BIOMETRIC_SUCCESS) {
            Ui.error(this,getString(R.string.notes_no_lock)); return;
        }
        authenticating=true; signal=new CancellationSignal();
        new BiometricPrompt.Builder(this).setTitle(getString(R.string.notes_open))
                .setSubtitle(getString(R.string.notes_open_text))
                .setAllowedAuthenticators(methods).build().authenticate(signal,getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override public void onAuthenticationError(int code, CharSequence error) {
                        authenticating=false;
                        if(active) Ui.toast(NotesActivity.this,getString(R.string.notes_cancelled));
                    }
                    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        authenticating=false; unlockDeadline=SystemClock.elapsedRealtime()+55000; if(!active){authorized=true;return;} openVault();
                    }
                });
    }
    private void openVault() {
        try {
            String raw = new SealedFile(this,"notes",true).read();
            notes=raw.isEmpty()?new JSONArray():new JSONArray(raw);
            unlocked=true; handler.postDelayed(expire,Math.max(1,unlockDeadline-SystemClock.elapsedRealtime())); showNotes(); restore();
        } catch(Exception e) { lock(getString(R.string.notes_open_failed)); }
    }
    private void lock(String message) {
        handler.removeCallbacks(expire);
        if(dialog!=null) {dialog.dismiss();dialog=null;}
        if(editor!=null) {if(!keep())message+=" "+getString(R.string.notes_draft_lost);editor.setText("");editor=null;}
        notes=null; unlocked=false; showLocked(message);
    }
    private SealedFile draft() { return new SealedFile(this,"draft",true); }
    /** Cifra lo que se estaba escribiendo. La clave exige haberse autenticado hace menos de 60 s; el bloqueo llega a los 55. */
    private boolean keep() {
        String text=editor.getText().toString();
        if(text.equals(original)||text.trim().isEmpty()){draft().delete();return true;}
        try {
            draft().write(new JSONObject().put("index",editing).put("original",original).put("text",text).toString());
            return true;
        } catch(Exception e) { return false; }
    }
    /** Reabre el editor con el borrador. El archivo se conserva hasta guardar o cancelar. */
    private void restore() {
        if(!draft().exists())return;
        try {
            JSONObject saved=new JSONObject(draft().read());
            int index=saved.getInt("index");
            // Si la nota ya no es la misma, el borrador se abre como nota nueva para no sustituir otra.
            if(index>=0&&!saved.getString("original").equals(notes.optString(index)))index=-1;
            edit(index); editor.setText(saved.getString("text")); editor.setSelection(editor.length());
        } catch(Exception e) { Ui.toast(this,getString(R.string.notes_draft_failed)); }
    }
    /** El usuario ha guardado, eliminado o cancelado: ya no hay nada que recuperar. */
    private void close() {
        draft().delete(); dialog.dismiss(); editor.setText(""); editor=null;
    }
    private void showNotes() {
        if(!unlocked)return;
        LinearLayout box = Ui.page(this,"Secure Notes",getString(R.string.notes_session));
        Ui.button(box,getString(R.string.notes_new_button),()->edit(-1));
        Ui.button(box,getString(R.string.notes_lock_now),()->lock(getString(R.string.notes_locked)));
        if(notes.length()==0)Ui.text(box,getString(R.string.notes_empty),16,Ui.MUTED);
        for(int i=0;i<notes.length();i++) {
            final int index=i;
            String value=notes.optString(i);
            Ui.button(box,value.length()>72?value.substring(0,72)+"…":value,()->edit(index));
        }
    }
    private void edit(int index) {
        if(!unlocked)return;
        editor=new EditText(this); editor.setSaveEnabled(false); editor.setMinLines(5);
        editor.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        editor.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8000)});
        editing=index; original=index<0?"":notes.optString(index); editor.setText(original);
        dialog=new AlertDialog.Builder(this).setTitle(index<0?getString(R.string.notes_new):getString(R.string.notes_edit)).setView(editor)
            .setPositiveButton(R.string.save,null).setNegativeButton(R.string.cancel,(d,w)->d.cancel())
            .setOnCancelListener(d->{if(editor!=null)close();})
            .setNeutralButton(index<0?getString(R.string.notes_remind):getString(R.string.delete),null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setCanceledOnTouchOutside(false); // un toque fuera no debe descartar lo escrito
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(!unlocked)return;
            String text=editor.getText().toString().trim(); if(text.isEmpty()){editor.setError(getString(R.string.notes_blank));return;}
            try {
                JSONArray copy=new JSONArray(notes.toString());
                if(index<0)copy.put(text);else copy.put(index,text);
                new SealedFile(this,"notes",true).write(copy.toString());
                notes=copy; close(); showNotes();
            } catch(Exception e) { lock(getString(R.string.notes_save_failed)); }
        });
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            if(index<0) {
                if(editor.getText().toString().trim().isEmpty()){editor.setError(getString(R.string.notes_blank));return;}
                try {
                    JSONArray copy=new JSONArray(notes.toString());copy.put(editor.getText().toString().trim());
                    new SealedFile(this,"notes",true).write(copy.toString());
                    close();notes=copy;
                    startActivity(new android.content.Intent(this,RemindersActivity.class).putExtra("from_note",true));
                }catch(Exception e){lock(getString(R.string.notes_new_failed));}
                return;
            }
            new AlertDialog.Builder(this).setTitle(R.string.notes_delete).setPositiveButton(R.string.delete,(d,w)->{
                if(!unlocked)return;
                try {
                    JSONArray copy=new JSONArray(notes.toString());copy.remove(index);
                    new SealedFile(this,"notes",true).write(copy.toString()); notes=copy;
                    close();showNotes();
                } catch(Exception e){lock(getString(R.string.notes_delete_failed));}
            }).setNegativeButton(R.string.cancel,null).show().getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        });
    }
    @Override protected void onDestroy() { handler.removeCallbacksAndMessages(null); if(signal!=null)signal.cancel();super.onDestroy(); }
}
