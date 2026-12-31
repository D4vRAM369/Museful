package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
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
            String over=a.getString(i==0?R.string.slot_top:R.string.slot_bottom);
            ActivityInfo app="app".equals(id)?Actions.app(a,slot):null;
            // Con una aplicación elegida se ve cuál es, no el texto genérico.
            if(app!=null)Ui.card(box,picture(a,app.loadIcon(a.getPackageManager())),over,app.loadLabel(a.getPackageManager()).toString(),a.getString(Actions.LABELS[n]),true,()->choose(a,slot,refresh));
            else Ui.card(box,icon(a,slot,id),over,a.getString(Actions.LABELS[n]),a.getString(Actions.DETAILS[n]),true,()->choose(a,slot,refresh));
        }
        Button swap=Ui.plain(box,a.getString(R.string.swap),()->{Actions.swap(a);refresh.run();});
        android.graphics.drawable.Drawable arrows=a.getDrawable(R.drawable.ic_swap);arrows.setTint(a.getColor(Ui.TEXT));
        swap.setCompoundDrawablesRelativeWithIntrinsicBounds(arrows,null,null,null);swap.setCompoundDrawablePadding(Ui.dp(a,8));
        LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)swap.getLayoutParams();lp.width=-2;lp.gravity=Gravity.CENTER_HORIZONTAL;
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
    /** Una aplicación de la lista. El icono se carga al dibujar su fila, no antes. */
    private static final class App {
        final ResolveInfo info;final String name;boolean repeated;android.graphics.drawable.Drawable icon;
        App(ResolveInfo info,String name){this.info=info;this.name=name;}
        String pkg(){return info.activityInfo.packageName;}
    }
    /** Una por paquete, por orden alfabético. Las que comparten nombre quedan marcadas. */
    private static List<App> apps(PackageManager pm){
        Map<String,App> found=new LinkedHashMap<>();Map<String,Integer> names=new HashMap<>();
        for(ResolveInfo info:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
            // Solo se guarda el paquete: dos accesos de la misma aplicación abrirían lo mismo.
            App app=new App(info,info.loadLabel(pm).toString());
            if(found.putIfAbsent(app.pkg(),app)==null)names.merge(app.name,1,Integer::sum);
        }
        List<App> list=new ArrayList<>(found.values());
        for(App app:list)app.repeated=names.get(app.name)>1;
        java.text.Collator order=java.text.Collator.getInstance();
        list.sort((x,y)->order.compare(x.name,y.name));
        return list;
    }
    private static ImageView picture(Context c,android.graphics.drawable.Drawable icon){
        ImageView v=new ImageView(c);v.setImageDrawable(icon);return v;
    }
    private static void chooseApp(Activity a,int slot,Runnable refresh){
        PackageManager pm=a.getPackageManager();
        List<App> all=apps(pm);
        ArrayAdapter<App> rows=new ArrayAdapter<>(a,0,new ArrayList<>(all)){
            @Override public View getView(int position,View old,ViewGroup parent){
                App app=getItem(position);
                if(app.icon==null)app.icon=app.info.loadIcon(pm);
                LinearLayout row=new LinearLayout(a);row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(Ui.dp(a,24),0,Ui.dp(a,24),0);
                Ui.item(row,picture(a,app.icon),null,app.name,app.repeated?app.pkg():null);
                return row;
            }
        };
        LinearLayout box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);
        EditText search=Ui.input(box,a.getString(R.string.app_search),false);
        LinearLayout.LayoutParams margins=(LinearLayout.LayoutParams)search.getLayoutParams();
        margins.setMargins(Ui.dp(a,20),Ui.dp(a,8),Ui.dp(a,20),Ui.dp(a,4));
        ListView list=new ListView(a);list.setDivider(null);list.setAdapter(rows);
        box.addView(list,new LinearLayout.LayoutParams(-1,-1,1));
        TextView none=Ui.text(box,a.getString(R.string.app_none),15,Ui.MUTED);
        none.setPadding(Ui.dp(a,24),Ui.dp(a,16),Ui.dp(a,24),0);
        none.setLayoutParams(new LinearLayout.LayoutParams(-1,-1,1));
        list.setEmptyView(none);
        search.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count){}
            @Override public void afterTextChanged(Editable s){
                List<App> shown=new ArrayList<>(all);shown.removeIf(app->!Search.matches(app.name,s.toString()));
                rows.setNotifyOnChange(false);rows.clear();rows.addAll(shown);rows.notifyDataSetChanged();list.setSelection(0);
            }
        });
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(R.string.app_choose).setView(box).setNegativeButton(R.string.cancel,null).create();
        list.setOnItemClickListener((parent,row,position,id)->{
            Actions.prefs(a).edit().putString("app."+Actions.profile(a)+"."+slot,rows.getItem(position).pkg()).apply();
            Actions.set(a,slot,"app");dialog.dismiss();refresh.run();
        });
        list.setOnScrollListener(new AbsListView.OnScrollListener(){
            // El teclado tapa el final de la lista: al desplazarla se esconde y se ve entera.
            @Override public void onScrollStateChanged(AbsListView v,int state){
                if(state!=SCROLL_STATE_IDLE)a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(v.getWindowToken(),0);
            }
            @Override public void onScroll(AbsListView v,int first,int visible,int total){}
        });
        // Quieto al salir el teclado y con todo el alto libre, para que no salte al filtrar.
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        dialog.show();
        dialog.getWindow().setLayout(-2,-1);
    }
}
