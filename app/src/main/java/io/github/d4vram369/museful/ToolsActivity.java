package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.widget.*;

public final class ToolsActivity extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);Layer.returnOnBack(this);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        String tool=getIntent().getStringExtra("tool");
        if("direct".equals(tool)){
            LinearLayout box=Ui.page(this,"Chat sin guardar","Introduce el prefijo internacional. WhatsApp confirmará el destino.");
            EditText input=Ui.input(box,"+34 600 000 000",false);
            input.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
            Ui.button(box,"Abrir en WhatsApp",()->{
                String number=input.getText().toString().replaceAll("[- +()]","");
                if(!number.matches("[1-9][0-9]{6,14}")){input.setError("Revisa el número y su prefijo internacional");return;}
                Ui.launch(this,new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/"+number)).setPackage("com.whatsapp"));
            });
        }else{
            LinearLayout box=Ui.page(this,"Respuestas rápidas","Edita un borrador y compártelo. Tú eliges el chat y confirmas el envío.");
            EditText input=Ui.input(box,"Tu respuesta",true);
            for(String text:new String[]{"Voy de camino.","Te respondo esta tarde.","¡Gracias! Lo reviso."})
                Ui.button(box,text,()->input.setText(text));
            Ui.button(box,"Compartir borrador",()->{
                String text=input.getText().toString().trim();if(text.isEmpty()){input.setError("Escribe una respuesta");return;}
                Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text).setPackage("com.whatsapp");
                Ui.launch(this,Intent.createChooser(send,"Elegir destino"));
            });
        }
    }
}
