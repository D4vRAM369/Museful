package io.github.d4vram369.museful;
import android.content.*;
public final class ReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        String id=i.getStringExtra("id");if(id==null)return;
        try{Reminders.fire(c,id);}catch(Exception e){android.util.Log.w("Museful","No se pudo procesar un aviso.");}
    }
}
