package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.widget.*;
import java.util.*;

/** Editor de los dos botones. Lo comparten la introducción y la pantalla principal. */
final class Slots {
    static void show(Activity a,LinearLayout box,Runnable refresh){
        String[] profiles={"Personal","WhatsApp","A tu gusto"};
        Ui.card(box,null,"Perfil",profiles[Actions.profile(a)],null,true,()->new AlertDialog.Builder(a).setTitle("Elegir perfil")
            .setSingleChoiceItems(profiles,Actions.profile(a),(d,which)->{
                Actions.prefs(a).edit().putInt("profile",which).apply();d.dismiss();refresh.run();
            }).setNegativeButton("Cancelar",null).show());
        for(int i=0;i<2;i++){
            final int slot=i;String id=Actions.get(a,i);
            int n=Actions.index(id);
            Ui.card(box,icon(a,slot,id),i==0?"Arriba, sobre Meta AI":"Abajo, sobre Muse",Actions.LABELS[n],Actions.DETAILS[n],true,()->choose(a,slot,refresh));
        }
        Button swap=Ui.plain(box,"Intercambiar",()->{Actions.swap(a);refresh.run();});
        android.graphics.drawable.Drawable arrows=a.getDrawable(R.drawable.ic_swap);arrows.setTint(a.getColor(Ui.TEXT));
        swap.setCompoundDrawablesRelativeWithIntrinsicBounds(arrows,null,null,null);swap.setCompoundDrawablePadding(Ui.dp(a,8));
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)swap.getLayoutParams();lp.width=-2;lp.gravity=android.view.Gravity.CENTER_HORIZONTAL;
        Ui.plain(box,"Restablecer perfil",()->{Actions.reset(a);refresh.run();});
    }
    /** Con los colores que tendrá en WhatsApp; en gris si no pone ninguna herramienta. */
    private static ImageView icon(Context c,int slot,String id){
        boolean tool=Actions.opens(id);
        return Ui.icon(c,Actions.ICONS[Actions.index(id)],!tool?R.color.line:slot==0?R.color.slot_top:R.color.slot_bottom,
            !tool?R.color.text:slot==0?R.color.on_slot_top:R.color.on_slot_bottom,42,13);
    }
    private static void choose(Activity a,int slot,Runnable refresh){
        // Quitar o conservar un botón de WhatsApp solo tiene sentido si esta versión incluye la capa.
        String[] labels=Layer.included(a)?Actions.LABELS:Arrays.copyOf(Actions.LABELS,Actions.TOOLS);
        new AlertDialog.Builder(a).setTitle(slot==0?"Botón de Meta AI":"Botón de Muse").setItems(labels,(d,index)->{
            if("app".equals(Actions.IDS[index]))chooseApp(a,slot,refresh);
            else{Actions.set(a,slot,Actions.IDS[index]);refresh.run();}
        }).setNegativeButton("Cancelar",null).show();
    }
    private static void chooseApp(Activity a,int slot,Runnable refresh){
        PackageManager pm=a.getPackageManager();
        List<ResolveInfo> list=pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        list.sort(Comparator.comparing(x->x.loadLabel(pm).toString(),String.CASE_INSENSITIVE_ORDER));
        String[] names=new String[list.size()];
        for(int i=0;i<names.length;i++)names[i]=list.get(i).loadLabel(pm)+" · "+list.get(i).activityInfo.packageName;
        new AlertDialog.Builder(a).setTitle("Aplicación de destino").setItems(names,(d,index)->{
            Actions.prefs(a).edit().putString("app."+Actions.profile(a)+"."+slot,list.get(index).activityInfo.packageName).apply();
            Actions.set(a,slot,"app");refresh.run();
        }).setNegativeButton("Cancelar",null).show();
    }
}
