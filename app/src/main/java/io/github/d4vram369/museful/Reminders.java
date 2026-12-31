package io.github.d4vram369.museful;

import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.*;
import java.util.UUID;

final class Reminders {
    static final String CHANNEL="private-reminders";
    static synchronized JSONArray read(Context c) throws Exception {
        String raw=new SealedFile(c,"reminders",false).read();
        return raw.isEmpty()?new JSONArray():new JSONArray(raw);
    }
    static synchronized void add(Context c,String title,long when) throws Exception {
        if(title.trim().isEmpty() || when<=System.currentTimeMillis())throw new IllegalArgumentException();
        JSONArray list=read(c);
        String id=UUID.randomUUID().toString();
        list.put(new JSONObject().put("id",id).put("title",title.trim()).put("when",when));
        schedule(c,id,when);
        try { new SealedFile(c,"reminders",false).write(list.toString()); }
        catch(Exception e) {
            c.getSystemService(AlarmManager.class).cancel(pending(c,id));
            throw e;
        }
    }
    /** Suma los de una copia. Los que ya pasaron quedan en la lista, sin avisar de golpe. */
    static synchronized void merge(Context c,JSONArray copy) throws Exception {
        JSONArray list=read(c),fresh=new JSONArray();
        java.util.Set<String> known=new java.util.HashSet<>();
        for(int i=0;i<list.length();i++)known.add(list.getJSONObject(i).getLong("when")+list.getJSONObject(i).getString("title"));
        for(int i=0;i<copy.length();i++){
            String title=copy.getJSONObject(i).getString("title");long when=copy.getJSONObject(i).getLong("when");
            if(!known.add(when+title))continue;
            JSONObject item=new JSONObject().put("id",UUID.randomUUID().toString()).put("title",title).put("when",when);
            list.put(item);fresh.put(item);
        }
        if(fresh.length()==0)return;
        new SealedFile(c,"reminders",false).write(list.toString());
        for(int i=0;i<fresh.length();i++){
            JSONObject item=fresh.getJSONObject(i);
            if(item.getLong("when")>System.currentTimeMillis())schedule(c,item.getString("id"),item.getLong("when"));
        }
    }
    static synchronized void remove(Context c,String id) throws Exception {
        JSONArray list=read(c),copy=new JSONArray();
        for(int i=0;i<list.length();i++)if(!id.equals(list.getJSONObject(i).getString("id")))copy.put(list.get(i));
        new SealedFile(c,"reminders",false).write(copy.toString());
        c.getSystemService(AlarmManager.class).cancel(pending(c,id));
        c.getSystemService(NotificationManager.class).cancel(id,1);
    }
    static PendingIntent pending(Context c,String id) {
        Intent i=new Intent(c,ReminderReceiver.class).setAction("museful.reminder."+id).putExtra("id",id);
        return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    private static void schedule(Context c,String id,long when) {
        AlarmManager alarms=c.getSystemService(AlarmManager.class);
        long at=Math.max(when,System.currentTimeMillis()+1000);
        // Una alarma aproximada puede llegar 10 minutos tarde. Solo se usa si Android 12 niega el permiso.
        if(exact(c))alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pending(c,id));
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pending(c,id));
    }
    static boolean exact(Context c) {
        return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static synchronized void reschedule(Context c) throws Exception {
        JSONArray list=read(c);
        for(int i=0;i<list.length();i++) {
            JSONObject item=list.getJSONObject(i);schedule(c,item.getString("id"),item.getLong("when"));
        }
    }
    static void channel(Context c) {
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Recordatorios privados",NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("Avisos sin el texto de tus recordatorios");
        channel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
        c.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
    static synchronized void fire(Context c,String id) throws Exception {
        JSONArray list=read(c);
        boolean found=false;
        for(int i=0;i<list.length();i++)if(id.equals(list.getJSONObject(i).getString("id"))) {
            long when=list.getJSONObject(i).getLong("when");
            if(when>System.currentTimeMillis()+1000){schedule(c,id,when);return;}
            found=true;
        }
        if(!found)return;
        channel(c);
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        if(!manager.areNotificationsEnabled())return;
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                !=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        Intent intent=new Intent(c,RemindersActivity.class);
        PendingIntent open=PendingIntent.getActivity(c,0,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("Museful").setContentText("Tienes un recordatorio pendiente.")
            .setCategory(Notification.CATEGORY_REMINDER) // sin esto, Android lo silencia si llega recién arrancado el móvil
            .setVisibility(Notification.VISIBILITY_SECRET).setContentIntent(open).setAutoCancel(true).build();
        manager.notify(id,1,n);
        // Keep the entry until the user completes it, even if they dismiss the notification.
    }
}
