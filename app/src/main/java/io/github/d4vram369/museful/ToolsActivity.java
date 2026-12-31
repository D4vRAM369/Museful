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
        LinearLayout box=Ui.page(this,"Chat sin guardar","Introduce el prefijo internacional. WhatsApp confirmará el destino.");
        EditText input=Ui.input(box,"+34 600 000 000",false);
        input.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        Ui.primary(box,"Abrir en WhatsApp",()->{
            String number=input.getText().toString().replaceAll("[- +()]","");
            if(!number.matches("[1-9][0-9]{6,14}")){input.setError("Revisa el número y su prefijo internacional");return;}
            Ui.launch(this,new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+number)).setPackage("com.whatsapp"));
        });
    }
    private void quick(String draft){
        LinearLayout box=Ui.page(this,"Respuestas rápidas","WhatsApp se abre con tu texto ya escrito. No se envía nada hasta que tú lo hagas.");
        List<String> phrases=null;
        try{phrases=Phrases.read(this);}catch(Exception e){Ui.text(box,"No se pueden abrir tus frases. No se ha borrado ningún dato.",16,Ui.MUTED);}
        boolean readable=phrases!=null; // si no se leen, tampoco se escribe encima
        if(readable){
            Ui.section(box,"1. Elige una frase");
            if(phrases.isEmpty())Ui.text(box,"No tienes frases. Escribe una abajo y guárdala.",16,Ui.MUTED);
            for(String phrase:phrases)Ui.card(box,null,null,phrase,null,false,()->pick(phrase));
            List<String> all=phrases;
            if(!all.isEmpty())Ui.plain(box,"Quitar una frase",()->remove(all));
        }
        Ui.section(box,readable?"2. Retócala y elige el chat":"Escribe tu mensaje y elige el chat");
        message=Ui.input(box,"Tu mensaje",true);message.setMinLines(2);
        message.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(Phrases.LENGTH)});
        if(draft!=null)message.setText(draft);
        send=Ui.primary(box,"Elegir chat en WhatsApp",()->{
            String text=text();
            if(text!=null)Ui.launch(this,new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text).setPackage("com.whatsapp"));
        });
        if(readable)Ui.plain(box,"Guardar como frase",()->{
            String text=text();if(text==null)return;
            try{Phrases.add(this,text);quick(text);Ui.toast(this,"Frase guardada.");}
            catch(IllegalStateException e){Ui.error(this,"Ya tienes "+Phrases.MAX+" frases. Quita una para guardar otra.");}
            catch(Exception e){Ui.error(this,"No se pudo guardar la frase.");}
        });
    }
    /** Copia la frase en el mensaje y enseña el botón que falta por pulsar. */
    private void pick(String phrase){
        message.setText(phrase);message.setSelection(message.length());message.setError(null);
        send.post(()->send.requestRectangleOnScreen(new Rect(0,0,send.getWidth(),send.getHeight())));
        send.announceForAccessibility("Frase copiada en tu mensaje");
    }
    /** El mensaje sin espacios sobrantes, o null y un aviso si está vacío. */
    private String text(){
        String text=message.getText().toString().trim();
        if(text.isEmpty()){message.setError("Elige una frase o escribe un mensaje");message.requestFocus();return null;}
        return text;
    }
    private void remove(List<String> phrases){
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("¿Qué frase quieres quitar?").setItems(phrases.toArray(new String[0]),(d,i)->{
            try{Phrases.remove(this,phrases.get(i));quick(message.getText().toString());Ui.toast(this,"Frase quitada.");}
            catch(Exception e){Ui.error(this,"No se pudo quitar la frase.");}
        }).setNegativeButton("Cancelar",null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialog.show();
    }
}
