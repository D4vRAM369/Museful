package io.github.d4vram369.museful;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;

public final class HomeActivity extends Screen {
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        // Se cierra al abrir la introducción para que «atrás» salga de la app y no vuelva a lanzarla.
        if(!Actions.prefs(this).getBoolean("onboarded",false)){startActivity(new Intent(this,OnboardingActivity.class));finish();}
    }
    private ScrollView scroll;
    private int position; // altura a la que estaba la pantalla, para no saltar arriba al redibujar o cambiar de aspecto
    @Override protected void onRestoreInstanceState(Bundle b){super.onRestoreInstanceState(b);position=b.getInt("position");}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(scroll!=null)b.putInt("position",scroll.getScrollY());}
    @Override protected void onResume(){super.onResume();if(!isFinishing())show();}
    private void show(){
        if(scroll!=null)position=scroll.getScrollY();
        LinearLayout box=Ui.page(this,getString(R.string.home_title),"Museful "+Links.version(this));
        scroll=(ScrollView)box.getParent();
        // Antes del primer dibujo: con post() se vería un fotograma desde arriba.
        ScrollView fresh=scroll;
        fresh.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){fresh.getViewTreeObserver().removeOnPreDrawListener(this);fresh.scrollTo(0,position);return true;}
        });
        if(!Layer.authorized(this)){
            Ui.section(box,getString(R.string.access_needed));
            Ui.text(box,getString(R.string.access_needed_text),15,Ui.TEXT);
            Ui.primary(box,getString(R.string.give_access),()->Layer.request(this));
        }
        Ui.section(box,getString(R.string.your_tools));
        // Todas menos «Abrir aplicación», que depende de la que se elija en cada botón.
        for(int i=0;i<Actions.TOOLS-1;i++){
            String id=Actions.IDS[i];boolean dark=i%2==0;
            Ui.card(box,Ui.icon(this,Actions.ICONS[i],dark?R.color.slot_top:R.color.slot_bottom,dark?R.color.on_slot_top:R.color.on_slot_bottom,42,13),
                null,getString(Actions.LABELS[i]),getString(Actions.DETAILS[i]),false,()->Ui.launch(this,Actions.tool(this,id)));
        }
        Ui.section(box,getString(R.string.two_buttons));
        Slots.show(this,box,this::show);
        for(int i=0;i<2;i++){
            final int slot=i;String id=Actions.get(this,i);
            if("app".equals(id))Ui.button(box,getString(i==0?R.string.try_top:R.string.try_bottom),()->Actions.launch(this,slot));
        }
        layerSection(box);
        lookSection(box);
        Ui.section(box,getString(R.string.backup));
        Ui.text(box,getString(R.string.backup_text),14,Ui.MUTED);
        Ui.button(box,getString(R.string.backup_open),()->startActivity(new Intent(this,BackupActivity.class)));
        Ui.section(box,getString(R.string.updates));
        Ui.text(box,getString(R.string.updates_text,Links.version(this)),14,Ui.MUTED);
        Ui.button(box,getString(R.string.updates_open),()->Links.updates(this));
        Ui.section(box,getString(R.string.idea));
        Ui.text(box,getString(R.string.idea_text),14,Ui.MUTED);
        Ui.button(box,getString(R.string.idea_open),()->Links.suggest(this));
        Ui.section(box,getString(R.string.about));
        Ui.button(box,getString(R.string.intro_open),()->startActivity(new Intent(this,OnboardingActivity.class)));
        Ui.text(box,getString(R.string.offline_note),13,Ui.MUTED);
    }
    private void lookSection(LinearLayout box){
        Ui.section(box,getString(R.string.look));
        Ui.text(box,getString(R.string.look_text),14,Ui.MUTED);
        LinearLayout options=new LinearLayout(this);options.setBackground(Ui.shape(this,R.color.card,18,true));
        int pad=Ui.dp(this,4);options.setPadding(pad,pad,pad,pad);box.addView(options);
        String[] names={getString(R.string.look_system),getString(R.string.light),getString(R.string.dark)};
        for(int i=0;i<names.length;i++){
            final int which=i;boolean on=look(this)==i;
            Runnable pick=()->{if(!on){look(which);show();}};
            Button b=on?Ui.primary(options,names[i],pick):Ui.button(options,names[i],pick);
            if(!on)b.setBackground(Ui.shape(this,R.color.card,14,false));
            b.setSelected(on);b.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        }
    }
    private void layerSection(LinearLayout box){
        Ui.section(box,getString(R.string.over_whatsapp));
        Switch enabled=new Switch(this);enabled.setText(R.string.show_buttons);enabled.setTextColor(getColor(Ui.TEXT));
        enabled.setPadding(0,Ui.dp(this,10),0,Ui.dp(this,10));enabled.setChecked(Actions.prefs(this).getBoolean("enabled",true));
        enabled.setOnCheckedChangeListener((b,v)->Actions.prefs(this).edit().putBoolean("enabled",v).apply());box.addView(enabled);
        if(Layer.authorized(this)){
            Ui.text(box,getString(R.string.access_on),14,Ui.MUTED);
            Ui.button(box,getString(R.string.access_settings),()->Ui.launch(this,new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
        String[] themes={getString(R.string.theme_system),getString(R.string.light),getString(R.string.dark)};
        Ui.card(box,null,getString(R.string.theme),themes[Actions.theme(this)],null,true,()->new AlertDialog.Builder(this).setTitle(R.string.theme)
            .setSingleChoiceItems(themes,Actions.theme(this),(d,which)->{
                Actions.prefs(this).edit().putInt("theme",which).apply();d.dismiss();show();
            }).setNegativeButton(R.string.cancel,null).show());
        Ui.text(box,getString(R.string.hide_note),14,Ui.MUTED);
    }
}
