package io.github.d4vram369.museful;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.Button;
import java.util.*;

public final class MuseService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Button[] buttons=new Button[2];
    private final int[][] placed=new int[2][];
    private final String[] actions=new String[2];
    private WindowManager windows;
    private SharedPreferences settings;
    private final BroadcastReceiver screenOff=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){handler.removeCallbacks(refresh);clear();}
    };
    private boolean screenReceiver;
    private final Runnable refresh=this::refresh;
    private int[][] last;       // última posición conocida de los dos botones
    private long hold;          // hasta cuándo conservar la capa mientras WhatsApp vuelve
    private long leaving;       // cuándo dejaron de verse los botones dentro de WhatsApp
    @Override protected void onServiceConnected(){
        windows=getSystemService(WindowManager.class);settings=Actions.prefs(this);
        settings.registerOnSharedPreferenceChangeListener(this);
        if(!screenReceiver){
            IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
            if(Build.VERSION.SDK_INT>=33)registerReceiver(screenOff,filter,Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(screenOff,filter);
            screenReceiver=true;
        }
        Layer.cover=this::cover;
        refresh();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        // No event text or source content is retained.
        // No borrar según el paquete del evento: nuestras propias ventanas también lo emiten y
        // provocaban un bucle de parpadeo. refresh() comprueba qué aplicación está activa.
        if(event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED){handler.removeCallbacks(refresh);refresh();}
        // Agrupa avisos sin aplazarse: durante una animación llegan sin pausa.
        else if(!handler.hasCallbacks(refresh))handler.postDelayed(refresh,50);
    }
    @Override public void onInterrupt(){clear();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key){clear();handler.removeCallbacks(refresh);handler.post(refresh);}
    private static int[] rect(AccessibilityNodeInfo root,String id,boolean clickable){
        List<AccessibilityNodeInfo> nodes=root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/"+id);
        int[] found=null;
        for(AccessibilityNodeInfo n:nodes){
            if(n.isVisibleToUser()&&(!clickable||n.isClickable())){
                if(found!=null){for(AccessibilityNodeInfo v:nodes)v.recycle();return null;}
                Rect r=new Rect();n.getBoundsInScreen(r);found=new int[]{r.left,r.top,r.right,r.bottom};
            }
        }
        for(AccessibilityNodeInfo n:nodes)n.recycle();return found;
    }
    private void cover(){
        if(last==null||windows==null||!settings.getBoolean("enabled",true))return;
        hold=SystemClock.uptimeMillis()+600;
        place(0,last[0]);place(1,last[1]);
        handler.postDelayed(refresh,650);
    }
    private void left(){if(SystemClock.uptimeMillis()>=hold)clear();}
    /** Los originales tardan en ocultarse al cambiar de pestaña: la capa espera a que terminen. */
    private void hidden(){
        long now=SystemClock.uptimeMillis();
        if(leaving==0)leaving=now;
        if(now-leaving>=150)left();else handler.postDelayed(refresh,50);
    }
    private void refresh(){
        if(windows==null||settings==null||getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()||!settings.getBoolean("enabled",true)){clear();return;}
        List<AccessibilityWindowInfo> all=getWindows();
        for(AccessibilityWindowInfo w:all){
            if(w.getType()==AccessibilityWindowInfo.TYPE_INPUT_METHOD){clear();return;}
        }
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null){left();return;}
        try{
            if(!"com.whatsapp".contentEquals(root.getPackageName()==null?"":root.getPackageName())){left();return;}
            int[] a=rect(root,"fab_third",true),b=rect(root,"extended_mini_fab",true),chat=rect(root,"fab",true);
            // The search control plus three independent FABs identify the known home layout.
            if(rect(root,"search_bar_inner_layout",true)==null){hidden();return;}
            Rect screen=windows.getCurrentWindowMetrics().getBounds();
            float density=getResources().getDisplayMetrics().density;
            if(!Placement.valid(a,b,chat,screen.width(),screen.height(),density)){hidden();return;}
            leaving=0;last=new int[][]{a,b};
            place(0,a);place(1,b);
        }catch(RuntimeException e){clear();}
        finally{root.recycle();}
    }
    private void place(int slot,int[] r){
        String id=Actions.get(this,slot);
        if("original".equals(id)){clear(slot);return;}
        if(buttons[slot]!=null && id.equals(actions[slot])){
            if(Arrays.equals(placed[slot],r))return;
            placed[slot]=r.clone();
            try{windows.updateViewLayout(buttons[slot],params(r));}catch(RuntimeException e){clear();}
            return;
        }
        clear(slot);
        Button button="hide".equals(id)?patch():shortcut(slot,id);
        buttons[slot]=button;placed[slot]=r.clone();actions[slot]=id;
        try{windows.addView(button,params(r));}catch(RuntimeException e){buttons[slot]=null;}
    }
    private Button shortcut(int slot,String id){
        Button button=new Button(this);button.setAllCaps(false);button.setIncludeFontPadding(false);button.setPadding(0,0,0,0);
        button.setMinWidth(0);button.setMinHeight(0);button.setMinimumWidth(0);button.setMinimumHeight(0);
        // Sin clear(): destaparía los botones de WhatsApp antes de abrirse el destino. refresh() la retira después.
        button.setOnClickListener(v->Actions.launch(this,slot));
        GradientDrawable bg=new GradientDrawable();bg.setColor(slot==0?0xff174b3e:0xffc5f580);bg.setCornerRadius(Ui.dp(this,13));
        button.setBackground(bg);button.setTextSize(22);button.setTextColor(slot==0?0xffdfff9c:0xff17372c);
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        button.setText(Actions.symbol(id));button.setContentDescription("Museful · "+Actions.label(id));
        return button;
    }
    /** Tapa lisa: disimula el botón y absorbe los toques para no abrir la IA sin querer. */
    private Button patch(){
        Button button=new Button(this);button.setStateListAnimator(null);button.setClickable(true);
        // ponytail: colores fijos de la lista de chats; leer el píxel real exigiría permiso de captura.
        int theme=Actions.theme(this);
        boolean dark=theme==2||theme==0&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        button.setBackgroundColor(dark?0xff0a1014:0xffffffff);
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return button;
    }
    @Override public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);last=null;clear();handler.removeCallbacks(refresh);handler.postDelayed(refresh,100);
    }
    // Accessibility bounds are physical screen coordinates, including in RTL layouts.
    @android.annotation.SuppressLint("RtlHardcoded")
    private WindowManager.LayoutParams params(int[] r){
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(r[2]-r[0],r[3]-r[1],
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=r[0];lp.y=r[1];lp.setFitInsetsTypes(0);
        lp.setTitle("Museful");return lp;
    }
    private void clear(){
        for(int i=0;i<2;i++)clear(i);
    }
    private void clear(int slot){
        if(buttons[slot]==null)return;
        try{windows.removeViewImmediate(buttons[slot]);}catch(RuntimeException ignored){}
        buttons[slot]=null;placed[slot]=null;actions[slot]=null;
    }
    @Override public boolean onUnbind(Intent i){handler.removeCallbacksAndMessages(null);clear();return super.onUnbind(i);}
    @Override public void onDestroy(){
        Layer.cover=null;
        handler.removeCallbacksAndMessages(null);clear();
        if(settings!=null)settings.unregisterOnSharedPreferenceChangeListener(this);
        if(screenReceiver){unregisterReceiver(screenOff);screenReceiver=false;}
        super.onDestroy();
    }
}
