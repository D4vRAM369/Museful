package io.github.d4vram369.museful;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;

public final class MuseService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Button[] buttons=new Button[2];
    private final int[][] placed=new int[2][];
    private final String[] actions=new String[2];
    private WindowManager windows;
    private SharedPreferences settings;
    private final BroadcastReceiver screenOff=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){handler.removeCallbacks(refresh);outside=true;lift();leave();}
    };
    private boolean screenReceiver;
    private final Runnable refresh=this::refresh;
    private int[][] last;       // última posición conocida: asistente, Muse y botón principal
    private FrameLayout mask;   // columna por la que se deslizan los originales al cambiar de panel
    private int[][] seen;       // posición nueva a la espera de confirmarse
    private long since;
    private View second,pencil,cap,floor; // dentro de la máscara: atajo inferior, lápiz de Novedades y borde del botón verde
    private boolean chats=true; // si el último panel visto era «Chats»
    private boolean news;       // si era Novedades, con su lápiz en el lugar de Muse
    private long hold;          // hasta cuándo conservar la capa mientras WhatsApp vuelve
    private View curtain;       // telón mientras WhatsApp se abre
    private long raise;         // límite para levantarlo pase lo que pase
    private boolean outside=true;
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
        Layer.cover=this::cover;recall();
        refresh();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        // No event text or source content is retained.
        // No borrar según el paquete del evento: nuestras propias ventanas también lo emiten y
        // provocaban un bucle de parpadeo. refresh() comprueba qué aplicación está activa.
        if(event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                &&"com.whatsapp.home.ui.HomeActivity".contentEquals(event.getClassName()==null?"":event.getClassName()))opening();
        // Fuera de WhatsApp no se consulta nada: esas consultas retrasaban el telón justo al abrirlo.
        if(outside&&curtain==null&&!"com.whatsapp".contentEquals(event.getPackageName()==null?"":event.getPackageName()))return;
        if(event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED){handler.removeCallbacks(refresh);refresh();}
        // Agrupa avisos sin aplazarse: durante una animación llegan sin pausa.
        else if(!handler.hasCallbacks(refresh))handler.postDelayed(refresh,50);
    }
    @Override public void onInterrupt(){leave();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key){if("last".equals(key))return;leave();handler.removeCallbacks(refresh);handler.post(refresh);}
    private static int[] rect(AccessibilityNodeInfo root,String id,boolean clickable){
        List<AccessibilityNodeInfo> nodes=root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/"+id);
        int[] found=null;
        for(AccessibilityNodeInfo n:nodes){
            n.refresh(); // sin esto pueden llegar posiciones guardadas a mitad de una animación
            if(n.isVisibleToUser()&&(!clickable||n.isClickable())){
                if(found!=null){for(AccessibilityNodeInfo v:nodes)v.recycle();return null;}
                Rect r=new Rect();n.getBoundsInScreen(r);found=new int[]{r.left,r.top,r.right,r.bottom};
            }
        }
        for(AccessibilityNodeInfo n:nodes)n.recycle();return found;
    }
    /** WhatsApp avisa al empezar a abrirse, mucho antes de que sus botones estén en su sitio. */
    private void opening(){
        if(windows==null||!settings.getBoolean("enabled",true)||getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())return;
        if("original".equals(Actions.get(this,0))&&"original".equals(Actions.get(this,1)))return;
        if(curtain!=null)return;
        if(!outside){if(mask==null||mask.getAlpha()==0)cover(250);return;}
        outside=false;
        if(SystemClock.uptimeMillis()<hold)return;
        View view=new View(this);view.setBackgroundColor(background());
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Rect screen=windows.getCurrentWindowMetrics().getBounds();
        WindowManager.LayoutParams lp=params(new int[]{0,0,screen.width(),screen.height()});
        lp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        try{windows.addView(view,lp);curtain=view;}catch(RuntimeException e){return;}
        raise=SystemClock.uptimeMillis()+900;
        handler.postDelayed(lift,900);
    }
    private final Runnable lift=this::lift;
    private void lift(){
        View view=curtain;curtain=null;handler.removeCallbacks(lift);
        if(view!=null)view.animate().alpha(0).setDuration(120).withEndAction(()->drop(view));
    }
    private void drop(View view){try{windows.removeViewImmediate(view);}catch(RuntimeException ignored){}}
    private void cover(){cover(600);}
    private void cover(int time){
        if(last==null||windows==null||!settings.getBoolean("enabled",true))return;
        outside=false;hold=SystemClock.uptimeMillis()+time;
        prepare();show();
        handler.postDelayed(refresh,time+50);
    }
    private void left(){
        if(SystemClock.uptimeMillis()<hold)return;
        // Con el telón bajado, WhatsApp aún puede no figurar como aplicación activa.
        if(curtain!=null&&SystemClock.uptimeMillis()<raise){handler.postDelayed(refresh,50);return;}
        outside=true;leave();
    }
    /** Guarda las posiciones para poder tapar desde el primer cambio, aunque WhatsApp se abra en otro panel. */
    private void remember(int[] a,int[] b,int[] chat){
        if(last!=null&&Arrays.equals(last[0],a)&&Arrays.equals(last[1],b)&&Arrays.equals(last[2],chat))return;
        last=new int[][]{a,b,chat};unmask();
        Rect screen=windows.getCurrentWindowMetrics().getBounds();
        StringBuilder text=new StringBuilder(screen.width()+","+screen.height());
        for(int[] box:last)for(int v:box)text.append(',').append(v);
        settings.edit().putString("last",text.toString()).apply();
    }
    private void recall(){
        last=null;
        String[] v=settings.getString("last","").split(",");
        Rect screen=windows.getCurrentWindowMetrics().getBounds();
        if(v.length!=14||!v[0].equals(""+screen.width())||!v[1].equals(""+screen.height()))return;
        int[][] boxes=new int[3][4];
        for(int i=0;i<12;i++)boxes[i/4][i%4]=Integer.parseInt(v[i+2]);
        last=boxes;
    }
    /** La ventana se crea antes de necesitarla y se deja transparente: crearla tarda más que el cambio de panel. */
    @android.annotation.SuppressLint("RtlHardcoded")
    private void prepare(){
        if(mask!=null||last==null)return;
        if("original".equals(Actions.get(this,0))&&"original".equals(Actions.get(this,1)))return;
        int pad=Ui.dp(this,3),left=Math.min(last[0][0],last[1][0])-pad,top=last[0][1]-pad;
        FrameLayout view=new FrameLayout(this);view.setAlpha(0);
        View back=new View(this);back.setBackgroundColor(background());
        view.addView(back,new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,last[2][1]-top));
        // En Comunidades no hay botón verde: ese borde se tapa con el color del fondo.
        floor=new View(this);floor.setBackgroundColor(background());floor.setVisibility(View.INVISIBLE);
        FrameLayout.LayoutParams low=new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,Ui.dp(this,13));
        low.topMargin=last[2][1]-top;view.addView(floor,low);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        second=drawn(1);
        ImageView edit=new ImageView(this);edit.setImageResource(R.drawable.ic_pencil);edit.setScaleType(ImageView.ScaleType.CENTER);
        edit.setBackground(round(0xff20262a,13));edit.setVisibility(View.INVISIBLE);pencil=edit;
        // Los originales nacen sobre el borde superior del botón verde: la máscara continúa dibujando ese borde.
        cap=new View(this);cap.setBackground(round(0xff20bf64,16));cap.setVisibility(View.INVISIBLE);
        View[] parts={drawn(0),second,pencil,cap};int[][] boxes={last[0],last[1],last[1],last[2]};
        for(int i=0;i<4;i++){
            int[] box=boxes[i];
            FrameLayout.LayoutParams at=new FrameLayout.LayoutParams(box[2]-box[0],box[3]-box[1],Gravity.TOP|Gravity.LEFT);
            at.leftMargin=box[0]-left;at.topMargin=box[1]-top;view.addView(parts[i],at);
        }
        WindowManager.LayoutParams lp=params(new int[]{left,top,Math.max(last[0][2],last[1][2])+pad,last[2][1]+Ui.dp(this,13)});
        lp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;lp.setTitle("Museful máscara");
        try{windows.addView(view,lp);mask=view;}catch(RuntimeException ignored){}
    }
    private void unmask(){if(mask!=null){drop(mask);mask=null;}}
    private View drawn(int slot){
        String id=Actions.get(this,slot);
        return "original".equals(id)||"hide".equals(id)?new View(this):shortcut(slot,id);
    }
    private GradientDrawable round(int color,int radius){
        GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(Ui.dp(this,radius));return shape;
    }
    /**
     * Con la barra de paneles a la vista, la columna está siempre tapada. Los originales aparecen y se mueven en
     * el primer fotograma de cada cambio y ningún aviso llega antes, así que no se intenta reaccionar a tiempo.
     * La máscara deja pasar los toques: el lápiz de Novedades, dibujado aquí, sigue siendo el de WhatsApp.
     */
    private void show(){
        if(last==null)return;
        boolean pen=!chats&&news;
        if(mask!=null){ // antes que los botones, que tardan más
            second.setVisibility(pen?View.INVISIBLE:View.VISIBLE);pencil.setVisibility(pen?View.VISIBLE:View.INVISIBLE);
            mask.setAlpha(1);
        }
        place(0,last[0]);if(pen)clear(1);else place(1,last[1]);
    }
    private static boolean same(int[][] a,int[][] b){return a!=null&&b!=null&&Arrays.deepEquals(a,b);}
    /** Durante una animación las posiciones no valen; solo se adoptan si se repiten. */
    private void home(int[] a,int[] b,int[] chat,boolean known,boolean valid){
        long now=SystemClock.uptimeMillis();int[][] read={a,b,chat};
        news=!chats&&b!=null;
        if(floor!=null)floor.setVisibility(chat==null?View.VISIBLE:View.INVISIBLE);
        if(cap!=null)cap.setVisibility(Arrays.equals(chat,last[2])?View.VISIBLE:View.INVISIBLE);
        if(!chats||same(read,last)){leaving=0;seen=null;}
        else if(valid&&known){
            leaving=0;
            if(!same(read,seen)){seen=read;since=now;}
            else if(now-since>=700){remember(a,b,chat);prepare();seen=null;}
            handler.postDelayed(refresh,60);
        }else{
            // Sin los botones conocidos durante un rato: WhatsApp los ha quitado o ha cambiado, y no hay nada que tapar.
            if(leaving==0)leaving=now;
            if(now-leaving>=1500){clear();lift();return;}
            handler.postDelayed(refresh,200);
        }
        show();lift();
    }
    /** «Chats» es la primera pestaña de la barra inferior; null si la barra no está. */
    private static AccessibilityNodeInfo tab(AccessibilityNodeInfo root){
        List<AccessibilityNodeInfo> icons=root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/navigation_bar_item_icon_container");
        return icons.isEmpty()||!icons.get(0).isVisibleToUser()?null:icons.get(0).getParent();
    }
    private void leave(){
        clear();seen=null;leaving=0;unmask();
    }
    /** Otra pantalla de WhatsApp, por ejemplo un chat: la capa se retira ya para no taparla. */
    private void hidden(){
        long now=SystemClock.uptimeMillis();
        if(curtain!=null&&now<raise-400){handler.postDelayed(refresh,30);return;}
        if(now>=hold){clear();leaving=0;}else handler.postDelayed(refresh,20);
    }
    private void refresh(){
        if(windows==null||settings==null||getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()||!settings.getBoolean("enabled",true)){leave();return;}
        List<AccessibilityWindowInfo> all=getWindows();
        for(AccessibilityWindowInfo w:all){
            if(w.getType()==AccessibilityWindowInfo.TYPE_INPUT_METHOD){clear();return;}
        }
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null){left();return;}
        try{
            if(!"com.whatsapp".contentEquals(root.getPackageName()==null?"":root.getPackageName())){left();return;}
            outside=false;
            if(curtain!=null){
                // La ventana crece durante la apertura: hasta que ocupa la pantalla, las posiciones no valen.
                Rect window=new Rect();root.getBoundsInScreen(window);
                if(window.width()<windows.getCurrentWindowMetrics().getBounds().width()-2){handler.postDelayed(refresh,30);return;}
            }
            int[] a=rect(root,"fab_third",true),b=rect(root,"extended_mini_fab",true),chat=rect(root,"fab",true);
            AccessibilityNodeInfo tab=tab(root);
            Rect screen=windows.getCurrentWindowMetrics().getBounds();
            // Si la ventana está desplazada, sus botones también: esas posiciones no se guardan.
            Rect whole=new Rect();root.refresh();root.getBoundsInScreen(whole);
            boolean valid=whole.left==0&&whole.width()==screen.width()&&Placement.valid(a,b,chat,screen.width(),screen.height(),getResources().getDisplayMetrics().density);
            boolean known=rect(root,"search_bar_inner_layout",true)!=null;
            if(tab!=null&&last!=null){prepare();chats=a!=null||tab.isSelected();home(a,b,chat,known,valid);return;}
            // The search control plus three independent FABs identify the known home layout.
            if(!known||!valid){hidden();return;}
            leaving=0;remember(a,b,chat);prepare();chats=true;show();lift();
        }catch(RuntimeException e){leave();}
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
        button.setBackground(round(slot==0?0xff174b3e:0xffc5f580,13));button.setTextSize(22);button.setTextColor(slot==0?0xffdfff9c:0xff17372c);
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        button.setText(Actions.symbol(id));button.setContentDescription("Museful · "+Actions.label(id));
        return button;
    }
    /** Tapa lisa: disimula el botón y absorbe los toques para no abrir la IA sin querer. */
    private Button patch(){
        Button button=new Button(this);button.setStateListAnimator(null);button.setClickable(true);
        button.setBackgroundColor(background());
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return button;
    }
    private int background(){
        // ponytail: colores fijos de la lista de chats; leer el píxel real exigiría permiso de captura.
        int theme=Actions.theme(this);
        boolean dark=theme==2||theme==0&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        return dark?0xff0a1014:0xffffffff;
    }
    @Override public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);leave();recall();handler.removeCallbacks(refresh);handler.postDelayed(refresh,100);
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
        if(mask!=null)mask.setAlpha(0);
    }
    private void clear(int slot){
        if(buttons[slot]==null)return;
        try{windows.removeViewImmediate(buttons[slot]);}catch(RuntimeException ignored){}
        buttons[slot]=null;placed[slot]=null;actions[slot]=null;
    }
    @Override public boolean onUnbind(Intent i){handler.removeCallbacksAndMessages(null);if(curtain!=null){drop(curtain);curtain=null;}leave();return super.onUnbind(i);}
    @Override public void onDestroy(){
        Layer.cover=null;
        handler.removeCallbacksAndMessages(null);if(curtain!=null){drop(curtain);curtain=null;}leave();
        if(settings!=null)settings.unregisterOnSharedPreferenceChangeListener(this);
        if(screenReceiver){unregisterReceiver(screenOff);screenReceiver=false;}
        super.onDestroy();
    }
}
