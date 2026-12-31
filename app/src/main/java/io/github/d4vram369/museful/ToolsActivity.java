package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.graphics.Rect;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.List;

public final class ToolsActivity extends Screen {
    private EditText message; // estos dos, solo en Respuestas rápidas
    private Button send;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);Layer.returnOnBack(this);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if("direct".equals(getIntent().getStringExtra("tool")))direct();
        else quick((String)getLastNonConfigurationInstance());
    }
    // Conserva lo escrito al girar sin sacarlo de la memoria de la app.
    @Override public Object onRetainNonConfigurationInstance(){return message==null?null:message.getText().toString();}
    private void direct(){
        LinearLayout box=Ui.page(this,getString(R.string.tool_direct),getString(R.string.direct_text));
        EditText input=Ui.input(box,"+34 600 000 000",false);
        input.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        Ui.primary(box,getString(R.string.direct_open),()->{
            String number=input.getText().toString().replaceAll("[- +()]","");
            if(!number.matches("[1-9][0-9]{6,14}")){input.setError(getString(R.string.direct_wrong));return;}
            Ui.launch(this,new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+number)).setPackage("com.whatsapp"));
        });
    }
    private void quick(String draft){
        LinearLayout box=Ui.page(this,getString(R.string.tool_quick),getString(R.string.quick_text));
        List<String> phrases=null;
        try{phrases=Phrases.read(this);}catch(Exception e){Ui.text(box,getString(R.string.quick_failed),16,Ui.MUTED);}
        boolean readable=phrases!=null; // si no se leen, tampoco se escribe encima
        if(readable){
            Ui.section(box,getString(R.string.quick_step1));
            if(phrases.isEmpty())Ui.text(box,getString(R.string.quick_empty),16,Ui.MUTED);
            for(String phrase:phrases)Ui.card(box,null,null,phrase,null,false,()->pick(phrase));
            List<String> all=phrases;
            if(!all.isEmpty())Ui.plain(box,getString(R.string.quick_remove),()->remove(all));
        }
        Ui.section(box,readable?getString(R.string.quick_step2):getString(R.string.quick_only));
        message=Ui.input(box,getString(R.string.quick_message),true);message.setMinLines(2);
        message.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(Phrases.LENGTH)});
        if(draft!=null)message.setText(draft);
        send=Ui.primary(box,getString(R.string.quick_send),()->{
            String text=text();
            if(text!=null)Ui.launch(this,new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text).setPackage("com.whatsapp"));
        });
        if(readable)Ui.plain(box,getString(R.string.quick_save),()->{
            String text=text();if(text==null)return;
            try{Phrases.add(this,text);quick(text);Ui.toast(this,getString(R.string.quick_saved));}
            catch(IllegalStateException e){Ui.error(this,getString(R.string.quick_full,Phrases.MAX));}
            catch(Exception e){Ui.error(this,getString(R.string.quick_save_failed));}
        });
    }
    /** Copia la frase en el mensaje y enseña el botón que falta por pulsar. */
    private void pick(String phrase){
        message.setText(phrase);message.setSelection(message.length());message.setError(null);
        send.post(()->send.requestRectangleOnScreen(new Rect(0,0,send.getWidth(),send.getHeight())));
        send.announceForAccessibility(getString(R.string.quick_copied));
    }
    /** El mensaje sin espacios sobrantes, o null y un aviso si está vacío. */
    private String text(){
        String text=message.getText().toString().trim();
        if(text.isEmpty()){message.setError(getString(R.string.quick_blank));message.requestFocus();return null;}
        return text;
    }
    private void remove(List<String> phrases){
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(R.string.quick_which).setItems(phrases.toArray(new String[0]),(d,i)->{
            try{Phrases.remove(this,phrases.get(i));quick(message.getText().toString());Ui.toast(this,getString(R.string.quick_removed));}
            catch(Exception e){Ui.error(this,getString(R.string.quick_remove_failed));}
        }).setNegativeButton(R.string.cancel,null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
    }
}
