package io.github.d4vram369.museful;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;

/** Introducción: el problema, la idea, todo lo que hace, tus botones, las actualizaciones y el permiso para taparlos. */
public final class OnboardingActivity extends Screen {
    private static final int LAST=5;
    private int step;
    private boolean entering=true; // los botones solo giran al llegar al paso, no al redibujarlo
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(b!=null){step=b.getInt("step");entering=false;}}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("step",step);}
    // Se redibuja al volver de Ajustes para mostrar si el permiso ya está activo.
    @Override protected void onResume(){super.onResume();show();}
    private void show(){
        LinearLayout box=Ui.shell(this);
        progress(box);
        if(step==0)problem(box);
        else if(step==1)idea(box);
        else if(step==2)everything(box);
        else if(step==3){
            Ui.title(box,getString(R.string.intro_pick_title));
            Ui.text(box,getString(R.string.intro_pick_text),16,Ui.TEXT);
            Slots.show(this,box,this::show);
        }else if(step==4)updates(box);
        else permission(box);
        entering=false;
        // Empuja los botones al final si sobra pantalla; si falta, se llega desplazando.
        box.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,1));
        if(step<LAST){
            Ui.primary(box,step==1?getString(R.string.intro_all):step==2?getString(R.string.intro_mine):getString(R.string.next),()->go(1));
        }else if(!Layer.authorized(this)){
            Ui.primary(box,getString(R.string.give_access),()->Layer.request(this));
            Ui.plain(box,getString(R.string.not_now),this::done);
        }else Ui.primary(box,getString(R.string.start),this::done);
        if(step>0)Ui.plain(box,getString(R.string.back),()->go(-1));
    }
    private void go(int by){step+=by;entering=true;show();}
    private void progress(LinearLayout box){
        LinearLayout bar=new LinearLayout(this);bar.setContentDescription(getString(R.string.intro_step,step+1,LAST+1));
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        for(int i=0;i<=LAST;i++){
            View part=new View(this);part.setBackground(Ui.shape(this,i<=step?R.color.primary:R.color.line,3,false));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,Ui.dp(this,5),1);if(i>0)lp.setMarginStart(Ui.dp(this,6));bar.addView(part,lp);
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=Ui.dp(this,10);box.addView(bar,lp);
    }
    private void problem(LinearLayout box){
        Ui.title(box,getString(R.string.intro_problem));
        Ui.text(box,getString(R.string.intro_problem_text),16,Ui.TEXT);
        TextView[] hint=new TextView[1];
        box.addView(new Scene(this,()->hint[0].setText(R.string.stuck),false));
        hint[0]=Ui.text(box,getString(R.string.intro_try),14,Ui.MUTED);
        hint[0].setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }
    private void idea(LinearLayout box){
        Ui.title(box,getString(R.string.intro_idea));
        Ui.text(box,getString(R.string.intro_idea_text),16,Ui.TEXT);
        box.addView(new Scene(this,null,entering));
        Ui.text(box,getString(R.string.intro_name),14,Ui.MUTED);
    }
    private void everything(LinearLayout box){
        Ui.title(box,getString(R.string.intro_everything));
        for(int i=0;i<Actions.TOOLS;i++)item(box,Actions.ICONS[i],getString(Actions.LABELS[i]),getString(Actions.DETAILS[i]));
        item(box,R.drawable.ic_off,getString(R.string.intro_nothing),getString(R.string.intro_nothing_text));
        LinearLayout profiles=new LinearLayout(this);profiles.setOrientation(LinearLayout.VERTICAL);
        profiles.setBackground(Ui.shape(this,R.color.card,18,true));int pad=Ui.dp(this,14);profiles.setPadding(pad,pad/2,pad,pad/2);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,Ui.dp(this,8),0,Ui.dp(this,14));box.addView(profiles,lp);
        Ui.text(profiles,getString(R.string.intro_profiles),15,Ui.TEXT).setTypeface(Ui.MEDIUM);
        Ui.text(profiles,getString(R.string.intro_profiles_text),14,Ui.MUTED).setLineSpacing(Ui.dp(this,4),1);
    }
    private void updates(LinearLayout box){
        Ui.title(box,getString(R.string.intro_updates));
        Ui.text(box,getString(R.string.intro_updates_text),16,Ui.TEXT);
        item(box,R.drawable.ic_lock,getString(R.string.intro_updates_why),getString(R.string.intro_updates_why_text));
        item(box,R.drawable.ic_open,getString(R.string.intro_updates_how),getString(R.string.intro_updates_how_text));
        item(box,R.drawable.ic_bell,getString(R.string.intro_updates_alert),getString(R.string.intro_updates_alert_text));
    }
    private void permission(LinearLayout box){
        boolean ready=Layer.authorized(this);
        Ui.title(box,ready?getString(R.string.access_ready):getString(R.string.access_missing));
        Ui.text(box,getString(R.string.access_why),16,Ui.TEXT);
        item(box,R.drawable.ic_eye,getString(R.string.access_allows),getString(R.string.access_allows_text));
        item(box,R.drawable.ic_aim,getString(R.string.access_use),getString(R.string.access_use_text));
        item(box,R.drawable.ic_lock,getString(R.string.access_leaves),getString(R.string.access_leaves_text));
        if(!ready)Ui.text(box,getString(R.string.access_optional),14,Ui.MUTED);
    }
    private void item(LinearLayout box,int icon,String name,String detail){
        ImageView v=Ui.icon(this,icon,R.color.bg,Ui.TEXT,24,0);v.setPadding(0,0,0,0);
        Ui.item(box,v,null,name,detail);
        v.getLayoutParams().width=v.getLayoutParams().height=Ui.dp(this,24); // sin caja, alineado con el título
    }
    private void done(){
        Actions.prefs(this).edit().putBoolean("onboarded",true).apply();
        startActivity(new Intent(this,HomeActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));finish();
    }
}
