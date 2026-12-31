package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.widget.*;
import java.util.*;

/** Editor de los dos botones. Lo comparten la introducción y la pantalla principal. */
final class Slots {
    static void show(Activity a,LinearLayout box,Runnable refresh){
        String[] profiles={"Personal","WhatsApp",a.getString(R.string.profile_own)};
        Ui.card(box,null,a.getString(R.string.profile),profiles[Actions.profile(a)],null,true,()->new AlertDialog.Builder(a).setTitle(R.string.profile_choose)
            .setSingleChoiceItems(profiles,Actions.profile(a),(d,which)->{
                Actions.prefs(a).edit().putInt("profile",which).apply();d.dismiss();refresh.run();
            }).setNegativeButton(R.string.cancel,null).show());
        for(int i=0;i<2;i++){
            final int slot=i;String id=Actions.get(a,i);
            int n=Actions.index(id);
            Ui.card(box,icon(a,slot,id),i==0?a.getString(R.string.slot_top):a.getString(R.string.slot_bottom),a.getString(Actions.LABELS[n]),a.getString(Actions.DETAILS[n]),true,()->choose(a,slot,refresh));
        }
        Button swap=Ui.plain(box,a.getString(R.string.swap),()->{Actions.swap(a);refresh.run();});
        android.graphics.drawable.Drawable arrows=a.getDrawable(R.drawable.ic_swap);arrows.setTint(a.getColor(Ui.TEXT));
        swap.setCompoundDrawablesRelativeWithIntrinsicBounds(arrows,null,null,null);swap.setCompoundDrawablePadding(Ui.dp(a,8));
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)swap.getLayoutParams();lp.width=-2;lp.gravity=android.view.Gravity.CENTER_HORIZONTAL;
        Ui.plain(box,a.getString(R.string.reset_profile),()->{Actions.reset(a);refresh.run();});
    }
    /** Con los colores que tendrá en WhatsApp; en gris si no pone ninguna herramienta. */
    private static ImageView icon(Context c,int slot,String id){
        boolean tool=Actions.opens(id);
        return Ui.icon(c,Actions.ICONS[Actions.index(id)],!tool?R.color.line:slot==0?R.color.slot_top:R.color.slot_bottom,
            !tool?R.color.text:slot==0?R.color.on_slot_top:R.color.on_slot_bottom,42,13);
    }
    private static void choose(Activity a,int slot,Runnable refresh){
        new AlertDialog.Builder(a).setTitle(slot==0?a.getString(R.string.slot_top_title):a.getString(R.string.slot_bottom_title)).setItems(Actions.labels(a),(d,index)->{
            if("app".equals(Actions.IDS[index]))chooseApp(a,slot,refresh);
            else{Actions.set(a,slot,Actions.IDS[index]);refresh.run();}
        }).setNegativeButton(R.string.cancel,null).show();
    }
    private static void chooseApp(Activity a,int slot,Runnable refresh){
        PackageManager pm=a.getPackageManager();
        List<ResolveInfo> list=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        list.sort(Comparator.comparing(x->x.loadLabel(pm).toString(),String.CASE_INSENSITIVE_ORDER));
        String[] names=new String[list.size()];
        for(int i=0;i<names.length;i++)names[i]=list.get(i).loadLabel(pm)+" · "+list.get(i).activityInfo.packageName;
        new AlertDialog.Builder(a).setTitle(R.string.app_choose).setItems(names,(d,index)->{
            Actions.prefs(a).edit().putString("app."+Actions.profile(a)+"."+slot,list.get(index).activityInfo.packageName).apply();
            Actions.set(a,slot,"app");refresh.run();
        }).setNegativeButton(R.string.cancel,null).show();
    }
}
