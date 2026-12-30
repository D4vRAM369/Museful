package io.github.d4vram369.museful;
import android.content.*;
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
        try{Reminders.reschedule(c);}catch(Exception e){android.util.Log.w("Museful","No se pudieron reprogramar los avisos.");}
    }
}
