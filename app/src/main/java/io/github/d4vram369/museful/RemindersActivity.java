package io.github.d4vram369.museful;
import android.app.*;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public final class RemindersActivity extends Activity {
    private Calendar selected;
    @Override public void onCreate(Bundle b){super.onCreate(b);Layer.returnOnBack(this);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);}
    @Override protected void onResume(){super.onResume();show();if(getIntent().getBooleanExtra("from_note",false)){getIntent().removeExtra("from_note");create();}}
    private void show(){
        LinearLayout box=Ui.page(this,"RemindMe",Reminders.exact(this)?"Avisos locales a la hora que elijas.":"Avisos locales de horario aproximado. Android puede retrasarlos unos 10 minutos.");
        boolean notifications=getSystemService(NotificationManager.class).areNotificationsEnabled();
        Ui.text(box,notifications?"Notificaciones activadas. El aviso no mostrará el título.":"Activa las notificaciones para recibir avisos.",14,Ui.MUTED);
        if(!notifications)Ui.button(box,"Permitir notificaciones",()->{
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7);
            else Ui.launch(this,new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));
        });
        Ui.button(box,"＋ Nuevo recordatorio",this::create);
        try{
            JSONArray list=Reminders.read(this);
            if(list.length()==0)Ui.text(box,"No hay recordatorios.",16,Ui.MUTED);
            for(int i=0;i<list.length();i++){
                JSONObject item=list.getJSONObject(i);
                String id=item.getString("id"), title=item.getString("title");
                String time=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(item.getLong("when")));
                Ui.button(box,title+"\n"+time,()->new AlertDialog.Builder(this).setTitle("Completar o cancelar")
                    .setMessage(title).setPositiveButton("Completar",(d,w)->{
                        try{Reminders.remove(this,id);show();}catch(Exception e){Ui.error(this,"No se pudo guardar el cambio.");}
                    }).setNegativeButton("Volver",null).show());
            }
        }catch(Exception e){Ui.text(box,"No se pueden abrir los recordatorios. No se ha borrado ningún dato.",16,Ui.MUTED);}
    }
    private void create(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);int pad=Ui.dp(this,18);box.setPadding(pad,pad,pad,pad);
        EditText title=Ui.input(box,"Título privado",false);
        title.setText(R.string.review_note);
        title.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});
        selected=Calendar.getInstance();selected.add(Calendar.HOUR,1);selected.set(Calendar.SECOND,0);
        Button date=Ui.button(box,"Elegir fecha y hora",()->new DatePickerDialog(this,(view,y,m,day)->{
            selected.set(Calendar.YEAR,y);selected.set(Calendar.MONTH,m);selected.set(Calendar.DAY_OF_MONTH,day);
            new TimePickerDialog(this,(v,h,min)->{
                selected.set(Calendar.HOUR_OF_DAY,h);selected.set(Calendar.MINUTE,min);
                Ui.toast(this,java.text.DateFormat.getDateTimeInstance().format(selected.getTime()));
            },selected.get(Calendar.HOUR_OF_DAY),selected.get(Calendar.MINUTE),true).show();
        },selected.get(Calendar.YEAR),selected.get(Calendar.MONTH),selected.get(Calendar.DAY_OF_MONTH)).show());
        Ui.text(box,"Si no eliges otra hora, se programará dentro de una hora.",13,Ui.MUTED);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Nuevo recordatorio").setView(box)
            .setPositiveButton("Crear",null).setNegativeButton("Cancelar",null).create();
        dialog.show();dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(title.getText().toString().trim().isEmpty()){title.setError("Escribe un título");return;}
            if(selected.getTimeInMillis()<=System.currentTimeMillis()){title.setError("La fecha debe ser futura");return;}
            try{
                Reminders.add(this,title.getText().toString(),selected.getTimeInMillis());
                dialog.dismiss();show();
            }catch(Exception e){Ui.error(this,"No se pudo crear el recordatorio.");}
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] r){super.onRequestPermissionsResult(code,p,r);show();}
}
