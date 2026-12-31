package io.github.d4vram369.museful;
import android.app.*;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public final class RemindersActivity extends Screen {
    private Calendar selected;
    @Override public void onCreate(Bundle b){super.onCreate(b);Layer.returnOnBack(this);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);}
    @Override protected void onResume(){super.onResume();show();if(getIntent().getBooleanExtra("from_note",false)){getIntent().removeExtra("from_note");create();}}
    private void show(){
        LinearLayout box=Ui.page(this,"RemindMe",Reminders.exact(this)?getString(R.string.remind_exact):getString(R.string.remind_rough));
        boolean notifications=getSystemService(NotificationManager.class).areNotificationsEnabled();
        Ui.text(box,notifications?getString(R.string.remind_on):getString(R.string.remind_off),14,Ui.MUTED);
        if(!notifications)Ui.button(box,getString(R.string.remind_allow),()->{
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},7);
            else Ui.launch(this,new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));
        });
        Ui.button(box,getString(R.string.remind_new_button),this::create);
        try{
            JSONArray list=Reminders.read(this);
            if(list.length()==0)Ui.text(box,getString(R.string.remind_empty),16,Ui.MUTED);
            for(int i=0;i<list.length();i++){
                JSONObject item=list.getJSONObject(i);
                String id=item.getString("id"), title=item.getString("title");
                String time=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(item.getLong("when")));
                Ui.button(box,title+"\n"+time,()->new AlertDialog.Builder(this).setTitle(R.string.remind_finish)
                    .setMessage(title).setPositiveButton(R.string.remind_complete,(d,w)->{
                        try{Reminders.remove(this,id);show();}catch(Exception e){Ui.error(this,getString(R.string.remind_change_failed));}
                    }).setNegativeButton(R.string.remind_back,null).show());
            }
        }catch(Exception e){Ui.text(box,getString(R.string.remind_failed),16,Ui.MUTED);}
    }
    private void create(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);int pad=Ui.dp(this,18);box.setPadding(pad,pad,pad,pad);
        EditText title=Ui.input(box,getString(R.string.remind_title),false);
        title.setText(R.string.review_note);
        title.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(120)});
        selected=Calendar.getInstance();selected.add(Calendar.HOUR,1);selected.set(Calendar.SECOND,0);
        Button date=Ui.button(box,getString(R.string.remind_when),()->new DatePickerDialog(this,(view,y,m,day)->{
            selected.set(Calendar.YEAR,y);selected.set(Calendar.MONTH,m);selected.set(Calendar.DAY_OF_MONTH,day);
            new TimePickerDialog(this,(v,h,min)->{
                selected.set(Calendar.HOUR_OF_DAY,h);selected.set(Calendar.MINUTE,min);
                Ui.toast(this,java.text.DateFormat.getDateTimeInstance().format(selected.getTime()));
            },selected.get(Calendar.HOUR_OF_DAY),selected.get(Calendar.MINUTE),true).show();
        },selected.get(Calendar.YEAR),selected.get(Calendar.MONTH),selected.get(Calendar.DAY_OF_MONTH)).show());
        Ui.text(box,getString(R.string.remind_default),13,Ui.MUTED);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(R.string.remind_new).setView(box)
            .setPositiveButton(R.string.create,null).setNegativeButton(R.string.cancel,null).create();
        dialog.show();dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            if(title.getText().toString().trim().isEmpty()){title.setError(getString(R.string.remind_blank));return;}
            if(selected.getTimeInMillis()<=System.currentTimeMillis()){title.setError(getString(R.string.remind_past));return;}
            try{
                Reminders.add(this,title.getText().toString(),selected.getTimeInMillis());
                dialog.dismiss();show();
            }catch(Exception e){Ui.error(this,getString(R.string.remind_create_failed));}
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] r){super.onRequestPermissionsResult(code,p,r);show();}
}
