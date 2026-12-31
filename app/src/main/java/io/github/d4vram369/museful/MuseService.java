package io.github.d4vram369.museful;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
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
        @Override public void onReceive(Context c,Intent i){handler.removeCallbacks(refresh);handler.removeCallbacks(gone);outside=true;lift();rest();}
    };
    private boolean screenReceiver;
    private final Runnable refresh=this::refresh;
    private final Runnable gone=this::refresh; // aparte, para que otros avisos no aplacen la comprobación de salida
    private int[][] last;       // última posición conocida: asistente, Muse y botón principal
    private FrameLayout mask;   // columna por la que se deslizan los originales al cambiar de panel
    private View strip;         // lo que se dibuja dentro de la máscara; se mueve con la lista al abrir o cerrar un chat
    private static final int GREEN=0xff174b3e;
    private boolean pair;       // hay dos atajos puestos: en reposo no se tapa nada más que los dos botones
    private View veil;          // fundido de todo el contenido mientras se cambia de panel, por debajo de los botones
    private AccessibilityNodeInfo pager; // paginador que se está arrastrando desde Novedades
    private long touched,titled; // último dedo apoyado fuera de la barra y último cambio de panel
    private AccessibilityNodeInfo target; // pestaña sobre la que ha bajado el dedo
    private View bar;           // recibe los toques de la barra de pestañas
    private int[] nav;          // dónde está esa barra
    private final List<AccessibilityNodeInfo> tabs=new ArrayList<>();
    private long pressed;       // cuándo bajó el dedo en la barra
    private SurfaceControl[] glued; // copias de los atajos enganchadas a la ventana de WhatsApp
    private View back;          // fondo de la columna, solo con la lista quieta
    private View[] halo;        // cerco de cada botón mientras se desliza: absorbe el desfase de unos milisegundos
    private boolean away;       // dentro de un chat u otra pantalla de WhatsApp
    private boolean sliding,entering; // animación en curso, y si es la de volver al inicio
    private long start,begun;   // cuándo empezó la de Android (estimado) y cuándo se supo
    private int home=-1;        // ventana del inicio de WhatsApp
    private long used;          // último toque en un botón de Museful
    private long added;         // último aviso de ventana nueva
    private android.view.animation.Interpolator curve; // la curva de Android para abrir y cerrar pantallas
    private float pace=1;       // «Escala de animación de transición» de Android
    private int[][] seen;       // posición nueva a la espera de confirmarse
    private long since;
    private View second,pencil,cap,floor; // dentro de la máscara: atajo inferior, lápiz de Novedades y borde del botón verde
    private boolean chats=true; // si el último panel visto era «Chats»
    private boolean news;       // si era Novedades, con su lápiz en el lugar de Muse
    private long hold;          // hasta cuándo conservar la capa mientras WhatsApp vuelve
    private View curtain;       // telón mientras WhatsApp se abre
    private boolean stale;      // WhatsApp ha podido estrenar superficie: hay que volver a enganchar las copias
    private long raise;         // límite para levantarlo pase lo que pase
    private boolean outside=true;
    private long leaving;       // cuándo dejaron de verse los botones dentro de WhatsApp
    private boolean asleep;     // pantalla bloqueada con el inicio de WhatsApp debajo: las copias siguen pegadas a él
    private long changed=-5000; // último giro o cambio de tema: WhatsApp rehace su ventana, no abre un chat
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
        curve=android.view.animation.AnimationUtils.loadInterpolator(this,android.R.interpolator.fast_out_extra_slow_in);
        refresh();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        // No event text or source content is retained.
        // No borrar según el paquete del evento: nuestras propias ventanas también lo emiten y
        // provocaban un bucle de parpadeo. refresh() comprueba qué aplicación está activa.
        boolean state=event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        String name=event.getClassName()==null?"":event.getClassName().toString();
        String source=event.getPackageName()==null?"":event.getPackageName().toString();
        boolean whatsapp="com.whatsapp".equals(source),other=state&&!whatsapp&&!getPackageName().equals(source);
        if(whatsapp&&veil!=null&&!sliding&&mask!=null&&mask.getAlpha()==1){
            // Al soltar el dedo tras deslizar entre paneles, o al volver con «atrás», WhatsApp cambia el título del panel
            // a la vez que mueve los originales.
            if(state&&(event.getContentChangeTypes()&AccessibilityEvent.CONTENT_CHANGE_TYPE_PANE_TITLE)!=0){
                titled=event.getEventTime();pager=null;
                veil.animate().cancel();veil.setAlpha(1);
                handler.removeCallbacks(unveil);handler.postDelayed(unveil,Math.max(130,changed+400-SystemClock.uptimeMillis()));
                handler.removeCallbacks(refresh);handler.postDelayed(refresh,30); // consultar ahora retrasaría el fundido
                return;
            }
            // Desde Novedades, los originales aparecen en el mismo fotograma en que se suelta el dedo: hay que fundir
            // desde que empieza el arrastre. El dedo recién apoyado descarta cambios de contenido que no lo son.
            if(pager!=null)return; // nada de consultas mientras se arrastra
            if(event.getEventType()==AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED&&name.endsWith("ViewPager")
                    &&touched>titled&&SystemClock.uptimeMillis()-touched<3000){
                handler.removeCallbacks(refresh);
                if(!chats&&news){
                    handler.removeCallbacks(unveil);veil.animate().cancel();veil.setAlpha(1); // sin transición: en un gesto rápido no da tiempo
                    pager=event.getSource();handler.postDelayed(unveil,250);
                }else handler.postDelayed(refresh,400); // una consulta a medias retrasaría el aviso de que se ha soltado
                return;
            }
        }
        if(asleep){
            // WhatsApp vuelve a dibujarse antes de que se vaya la pantalla de bloqueo, a veces con otra superficie.
            glue();
            if(locked())return;
            asleep=false;hold=SystemClock.uptimeMillis()+600; // la de bloqueo aún puede figurar como activa: no es haber salido
        }
        // Sin botones propios en pantalla, la ventana nueva es de WhatsApp: su hora marca el inicio de la animación.
        if(event.getEventType()==AccessibilityEvent.TYPE_WINDOWS_CHANGED&&buttons[0]==null
                &&(event.getWindowChanges()&AccessibilityEvent.WINDOWS_CHANGE_ADDED)!=0){
            added=event.getEventTime();
            if(sliding&&entering&&added<=begun+8)start=added-15;
        }
        // Al abrir un chat, la ventana del inicio se da por cerrada justo cuando empieza a deslizarse. El aviso del
        // chat llega unos 100 ms después, demasiado tarde.
        if(event.getEventType()==AccessibilityEvent.TYPE_WINDOWS_CHANGED&&event.getWindowId()==home&&home!=-1
                &&(event.getWindowChanges()&AccessibilityEvent.WINDOWS_CHANGE_REMOVED)!=0&&curtain==null&&!sliding
                &&mask!=null&&mask.getAlpha()==1&&SystemClock.uptimeMillis()-used>1000&&SystemClock.uptimeMillis()-changed>1200&&!locked()&&alone())slide(false,event.getEventTime()+27); // retraso medido en el Pixel: entre 23 y 31 ms
        if(state&&"com.whatsapp.home.ui.HomeActivity".equals(name))opening();
        else if(state&&name.startsWith("com.whatsapp.")){
            outside=false;
            if(curtain==null&&!sliding){
                if(mask==null||mask.getAlpha()==0){
                    // Se ha llegado al chat sin pasar por la animación. Hay que anotarlo, o la vuelta tampoco se animaría.
                    away=true;if(settings.getBoolean("enabled",true))prepare();
                }else if(mask.getAlpha()==1&&SystemClock.uptimeMillis()-used>1000)slide(false,SystemClock.uptimeMillis()-97);
            }
        }
        if(sliding){
            // Consultar la pantalla ahora frenaría la animación, salvo que otra aplicación haya ocupado el lugar de WhatsApp.
            if(other&&SystemClock.uptimeMillis()-event.getEventTime()<200&&front(event.getWindowId())){hold=0;clear();handler.removeCallbacks(refresh);refresh();}
            return;
        }
        if(away){
            // Dentro de un chat no hay nada que tapar. Consultar aquí bloqueaba el servicio justo al volver, y el
            // aviso del inicio se atendía tarde.
            if(other){handler.removeCallbacks(gone);handler.postDelayed(gone,50);} // puede haberse salido de WhatsApp
            else if(state||event.getEventType()==AccessibilityEvent.TYPE_WINDOWS_CHANGED){handler.removeCallbacks(refresh);handler.postDelayed(refresh,1000);}
            return;
        }
        // Fuera de WhatsApp no se consulta nada: esas consultas retrasaban el telón justo al abrirlo.
        if(outside&&curtain==null&&!whatsapp)return;
        // Los botones propios también avisan al aparecer. No dicen nada nuevo, y consultar por cada uno retrasaba el
        // aviso de que se está abriendo un chat. Las pantallas de Museful sí cuentan: tapan WhatsApp.
        if(getPackageName().equals(source)&&!name.startsWith(getPackageName()))return;
        // Al volver de Museful la capa ya está puesta: basta la consulta que cover() deja para el final.
        if(whatsapp&&curtain==null&&SystemClock.uptimeMillis()<hold&&mask!=null&&mask.getAlpha()==1){
            if(stale)glue(); // sin esperar a esa consulta: se puede abrir un chat antes
            if(!handler.hasCallbacks(refresh))handler.postDelayed(refresh,hold-SystemClock.uptimeMillis()+10);
            return;
        }
        // Al abrirse, WhatsApp avisa primero con un nombre genérico. Consultar en ese momento retrasaba unos 100 ms el
        // aviso con el nombre de la pantalla, que es el que baja el telón.
        if(state&&!outside){handler.removeCallbacks(refresh);refresh();}
        // Agrupa avisos sin aplazarse: durante una animación llegan sin pausa.
        else if(!handler.hasCallbacks(refresh))handler.postDelayed(refresh,50);
    }
    @Override public void onInterrupt(){leave();}
    @Override public void onSharedPreferenceChanged(SharedPreferences p,String key){if(key!=null&&key.startsWith("last"))return;leave();handler.removeCallbacks(refresh);handler.post(refresh);}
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
        if(windows==null||!settings.getBoolean("enabled",true)||locked())return;
        if("original".equals(Actions.get(this,0))&&"original".equals(Actions.get(this,1)))return;
        if(curtain!=null)return;
        if(!outside){if(mask==null||mask.getAlpha()==0||sliding&&!entering)slide(true,arrival());return;}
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
        outside=false;stale=true;hold=SystemClock.uptimeMillis()+time;
        prepare();show();
        handler.postDelayed(refresh,time+50);
    }
    /**
     * Abrir o cerrar un chat: Android desliza el inicio 96 dp en 450 ms y lo funde con el chat. La columna hace lo
     * mismo a la vez, así los originales siguen tapados y no queda nada encima del chat.
     */
    private void slide(boolean in,long from){
        if(last==null||!settings.getBoolean("enabled",true))return;
        prepare();if(mask==null)return;
        stop();handler.removeCallbacks(refresh);
        pace=android.provider.Settings.Global.getFloat(getContentResolver(),android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,1);
        if(pace<=0){if(in)show();else clear();handler.postDelayed(refresh,50);return;}
        begun=SystemClock.uptimeMillis();start=from;leaving=0; // una espera anterior a la animación ya no cuenta
        away=false;column(false);
        if(!in&&glued!=null){
            loose();away=true;handler.postDelayed(refresh,300);return;
        }
        if(in){glue();handler.postDelayed(paste,60);} // por si WhatsApp aún no tenía lista su superficie
        entering=in;sliding=true;hold=begun+(long)(450*pace);
        faces();
        if(!in)unbar();
        if(!in)for(int i=0;i<2;i++)clear(i); // la máscara ya dibuja sus copias debajo
        step(begun);
        Choreographer.getInstance().postFrameCallback(frame);
    }
    private long arrival(){long now=SystemClock.uptimeMillis();return now-added<80?added-15:now-10;}
    /** Sin otra aplicación a la vista: no se está yendo al escritorio ni a otra app. */
    private boolean alone(){
        for(AccessibilityWindowInfo w:getWindows())if(w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION&&w.getId()!=home)return false;
        return true;
    }
    /** Si esa ventana es la de la aplicación que está delante. */
    private boolean front(int id){
        for(AccessibilityWindowInfo w:getWindows())if(w.getId()==id)return w.getType()==AccessibilityWindowInfo.TYPE_APPLICATION&&w.isActive();
        return false;
    }
    private final Choreographer.FrameCallback frame=this::frame;
    private void frame(long nanos){
        if(!sliding)return;
        float time=step(nanos/1000000);
        if(entering&&time>=130&&buttons[0]==null&&buttons[1]==null){
            // Ya reciben toques, pero hasta el final se ve la copia que se mueve con la lista.
            tools();for(Button b:buttons)if(b!=null)b.setAlpha(0);
        }
        if(time<(entering?450:145)){Choreographer.getInstance().postFrameCallback(frame);return;}
        if(entering){stop();glue();show();}else{clear();away=true;}
        handler.removeCallbacks(refresh);handler.postDelayed(refresh,entering?50:300);
    }
    private float step(long now){
        float time=Math.max(0,(now-start)/pace);
        float path=curve.getInterpolation(Math.min(1,time/450));
        if(time>180)for(View v:halo)v.setVisibility(View.INVISIBLE);
        strip.setTranslationX(-Ui.dp(this,96)*(entering?1-path:path));
        // Parte del chat que ya se ve; el doble de opacidad evita que el original se transparente a mitad del fundido.
        float mix=Math.max(0,Math.min(1,(time-(entering?35:50))/83));
        mask.setAlpha(glued!=null?0:Math.min(1,2*(entering?mix:1-mix))); // las copias enganchadas ya van con la lista
        return time;
    }
    /** Quieta, la columna lleva fondo; en movimiento, solo los botones, para no dejar una franja sobre el chat. */
    private void column(boolean still){
        back.setVisibility(still?View.VISIBLE:View.INVISIBLE);
        for(View v:halo)v.setVisibility(still?View.INVISIBLE:View.VISIBLE);
        if(!still){cap.setVisibility(View.INVISIBLE);floor.setVisibility(View.INVISIBLE);}
    }
    /**
     * Al cambiar de panel, los originales recorren la columna durante unos 100 ms y ningún aviso llega antes. Por eso
     * Museful recibe el toque en la barra, funde todo el contenido con el color del fondo y solo entonces pulsa la
     * pestaña. Los dos botones quedan por encima, quietos y separados. En reposo no tapa nada.
     */
    private void veil(boolean on){
        handler.removeCallbacks(unveil);
        if(veil!=null)veil.animate().alpha(on?1:0).setDuration(on?60:120);
    }
    private final Runnable unveil=this::unveil;
    private void unveil(){
        // Con el dedo quieto a medio arrastre no llegan avisos, pero los originales saldrían al soltarlo.
        if(pager!=null&&dragged()){handler.postDelayed(unveil,150);return;}
        if(pager!=null){pager=null;handler.postDelayed(refresh,50);}
        veil(false);
    }
    private boolean dragged(){
        if(!pager.refresh())return false;
        int wide=windows.getCurrentWindowMetrics().getBounds().width();
        for(int i=0;i<pager.getChildCount();i++){
            AccessibilityNodeInfo page=pager.getChild(i);if(page==null||!page.isVisibleToUser())continue;
            Rect r=new Rect();page.getBoundsInScreen(r);if(r.left>2||r.right<wide-2)return true;
        }
        return false;
    }
    /**
     * Desde Android 14 una capa puede pertenecer a la ventana de otra app. Android la mueve y la funde con ella, así que
     * al abrir un chat los originales siguen tapados sin tener que imitar la animación. WhatsApp crea una superficie
     * nueva cada vez que vuelve al inicio: hay que enganchar otra vez las mismas copias. Con copias nuevas cada vez,
     * las viejas se acumulaban en memoria.
     */
    private void glue(){
        if(Build.VERSION.SDK_INT<34||!pair||home==-1)return;
        if(glued!=null){for(SurfaceControl s:glued)attachAccessibilityOverlayToWindow(home,s);copies(true);return;}
        SurfaceControl[] fresh=new SurfaceControl[2];
        int wide=windows.getCurrentWindowMetrics().getBounds().width();
        try(SurfaceControl.Transaction t=new SurfaceControl.Transaction()){
            for(int i=0;i<2;i++){
                int[] box=last[i];int w=box[2]-box[0],h=box[3]-box[1];
                fresh[i]=new SurfaceControl.Builder().setName("Museful copia").setBufferSize(wide,h).setFormat(PixelFormat.RGBA_8888).build();
                View copy=drawn(i);
                copy.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                copy.layout(0,0,w,h);
                Surface surface=new Surface(fresh[i]);
                Canvas canvas=surface.lockCanvas(null);canvas.drawColor(0,PorterDuff.Mode.CLEAR);
                // A todo el ancho: al animar, Android estira los bordes de cada capa, y así estira algo transparente.
                canvas.translate(box[0],0);copy.draw(canvas);
                surface.unlockCanvasAndPost(canvas);surface.release();
                t.setPosition(fresh[i],0,box[1]).setLayer(fresh[i],1).setVisibility(fresh[i],i==0||!news);
            }
            t.apply();
        }catch(RuntimeException e){return;}
        for(SurfaceControl s:fresh)attachAccessibilityOverlayToWindow(home,s);
        glued=fresh;
    }
    private final Runnable paste=()->{if(sliding&&entering)glue();};
    private void unglue(){
        SurfaceControl[] old=glued;glued=null;if(old==null)return;
        try(SurfaceControl.Transaction t=new SurfaceControl.Transaction()){for(SurfaceControl s:old)t.reparent(s,null);t.apply();}
        for(SurfaceControl s:old)s.release();
    }
    /** Las copias se ocultan si WhatsApp enseña en la misma ventana otra cosa, como el buscador. */
    private void copies(boolean on){
        if(glued==null)return;
        try(SurfaceControl.Transaction t=new SurfaceControl.Transaction()){
            for(int i=0;i<2;i++)t.setVisibility(glued[i],on&&(i==0||!news));
            t.apply();
        }
    }
    private void bar(AccessibilityNodeInfo root){
        if(bar!=null||!pair)return;
        if(root!=null){
            for(AccessibilityNodeInfo n:tabs)n.recycle();
            tabs.clear();Rect all=new Rect();
            for(AccessibilityNodeInfo n:root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/navigation_bar_item_icon_container")){
                AccessibilityNodeInfo item=n.getParent(); // la pestaña se puede pulsar, salvo la que ya está elegida
                for(int i=0;i<3&&item!=null&&!item.isClickable()&&!item.isSelected();i++)item=item.getParent();
                if(item==null){tabs.clear();nav=null;return;}
                Rect r=new Rect();item.getBoundsInScreen(r);
                tabs.add(item);all.union(r);
            }
            nav=tabs.isEmpty()?null:new int[]{all.left,all.top,all.right,all.bottom};
            if(nav!=null&&veil!=null)try{windows.updateViewLayout(veil,sheet());}catch(RuntimeException ignored){}
        }
        // Con TalkBack la barra debe seguir siendo la de WhatsApp: se explora con el dedo.
        if(nav==null||getSystemService(android.view.accessibility.AccessibilityManager.class).isTouchExplorationEnabled())return;
        View view=new View(this);view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        view.setOnTouchListener((v,e)->{
            int action=e.getActionMasked();
            if(action==android.view.MotionEvent.ACTION_OUTSIDE){touched=e.getEventTime();return true;}
            if(action==android.view.MotionEvent.ACTION_DOWN){
                pressed=SystemClock.uptimeMillis();target=under(e.getRawX());
                if(target!=null){target.refresh();if(!target.isSelected())veil(true);} // la elegida solo sube la lista
            }else if(action==android.view.MotionEvent.ACTION_CANCEL)veil(false);
            else if(action==android.view.MotionEvent.ACTION_UP){
                AccessibilityNodeInfo item=target;
                if(item!=null&&item==under(e.getRawX())&&e.getY()>=0&&e.getY()<v.getHeight())
                    handler.postDelayed(()->press(item),Math.max(0,80-(SystemClock.uptimeMillis()-pressed))); // con el fundido ya dibujado
                else veil(false);
            }
            return true;
        });
        WindowManager.LayoutParams lp=params(nav);lp.flags|=WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH; // solo dice que se ha tocado, no dónde
        try{windows.addView(view,lp);bar=view;}catch(RuntimeException ignored){}
    }
    private AccessibilityNodeInfo under(float x){
        for(AccessibilityNodeInfo item:tabs){
            Rect r=new Rect();item.getBoundsInScreen(r);
            if(x>=r.left&&x<r.right)return item;
        }
        return null;
    }
    private void press(AccessibilityNodeInfo item){
        // Si la pestaña ya no responde, la barra se retira y el siguiente toque va directo a WhatsApp.
        if(!item.performAction(AccessibilityNodeInfo.ACTION_CLICK)){unbar();nav=null;handler.post(refresh);veil(false);return;}
        // En Chats vuelve a haber dos botones: el segundo se pone ya, antes de que se levante el fundido.
        if(!tabs.isEmpty()&&item==tabs.get(0)){chats=true;show();}
        handler.postDelayed(unveil,130);
    }
    private void unbar(){if(bar!=null){drop(bar);bar=null;}}
    private void stop(){
        sliding=false;Choreographer.getInstance().removeFrameCallback(frame);
        if(strip!=null){strip.setTranslationX(0);column(true);}
        for(Button b:buttons)if(b!=null)b.setAlpha(1);
    }
    private void left(){
        stale=true; // al volver, las copias se habrían quedado en la superficie vieja y abrir un chat enseñaría los originales
        // Descartar la consulta dejaba a Museful creyendo que WhatsApp seguía delante: se repite al acabar la espera.
        if(SystemClock.uptimeMillis()<hold){handler.removeCallbacks(refresh);handler.postDelayed(refresh,hold-SystemClock.uptimeMillis()+10);return;}
        // Con el telón bajado, WhatsApp aún puede no figurar como aplicación activa.
        if(curtain!=null&&SystemClock.uptimeMillis()<raise){handler.postDelayed(refresh,50);return;}
        outside=true;loose();seen=null;leaving=0;away=false;unmask();
    }
    /** Guarda las posiciones para poder tapar desde el primer cambio, aunque WhatsApp se abra en otro panel. */
    private void remember(int[] a,int[] b,int[] chat){
        if(last!=null&&Arrays.equals(last[0],a)&&Arrays.equals(last[1],b)&&Arrays.equals(last[2],chat))return;
        last=new int[][]{a,b,chat};unmask();unglue();
        Rect screen=windows.getCurrentWindowMetrics().getBounds();
        StringBuilder text=new StringBuilder();
        for(int[] box:last)for(int v:box)text.append(text.length()==0?"":",").append(v);
        settings.edit().putString(spot(screen),text.toString()).apply();
    }
    /** Una posición guardada por cada orientación: al girar, los botones van directos a su sitio. */
    private static String spot(Rect screen){return "last."+screen.width()+"x"+screen.height();}
    private void recall(){
        last=null;
        String[] v=settings.getString(spot(windows.getCurrentWindowMetrics().getBounds()),"").split(",");
        if(v.length!=12)return;
        int[][] boxes=new int[3][4];
        for(int i=0;i<12;i++)boxes[i/4][i%4]=Integer.parseInt(v[i]);
        last=boxes;
    }
    /** La ventana se crea antes de necesitarla y se deja transparente: crearla tarda más que el cambio de panel. */
    @android.annotation.SuppressLint("RtlHardcoded")
    private void prepare(){
        if(mask!=null||last==null)return;
        if("original".equals(Actions.get(this,0))&&"original".equals(Actions.get(this,1)))return;
        int pad=Ui.dp(this,3),left=Math.min(last[0][0],last[1][0])-pad,top=last[0][1]-pad;
        int room=Math.min(left,Ui.dp(this,96)),right=Math.max(last[0][2],last[1][2])+pad;
        FrameLayout view=new FrameLayout(this);
        // Con dos atajos la columna solo se tapa al cambiar de panel. Si alguno está quitado, sigue siempre lisa.
        pair=!plain(0)&&!plain(1);
        back=new View(this);
        back.setBackgroundColor(background());
        FrameLayout.LayoutParams wall=new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,last[2][1]-top);
        if(!pair)view.addView(back,wall);
        // En Comunidades no hay botón verde: ese borde se tapa con el color del fondo.
        floor=new View(this);if(!pair)floor.setBackgroundColor(background());floor.setVisibility(View.INVISIBLE);
        FrameLayout.LayoutParams low=new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,Ui.dp(this,13));
        low.topMargin=last[2][1]-top;view.addView(floor,low);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        halo=new View[2];int ring=Ui.dp(this,8);view.setClipChildren(false);
        for(int i=0;i<2;i++){
            int[] box=last[i];halo[i]=new View(this);halo[i].setBackground(round(background(),16));halo[i].setVisibility(View.INVISIBLE);
            FrameLayout.LayoutParams at=new FrameLayout.LayoutParams(box[2]-box[0]+2*ring,box[3]-box[1]+2*ring,Gravity.TOP|Gravity.LEFT);
            at.leftMargin=box[0]-ring-left;at.topMargin=box[1]-ring-top;view.addView(halo[i],at);
        }
        second=drawn(1);
        ImageView edit=new ImageView(this);edit.setImageResource(R.drawable.ic_pencil);edit.setScaleType(ImageView.ScaleType.CENTER);
        if(!pair)edit.setBackground(round(0xff20262a,13));edit.setVisibility(View.INVISIBLE);pencil=edit;
        // Los originales nacen sobre el borde superior del botón verde: la máscara continúa dibujando ese borde.
        cap=new View(this);cap.setBackground(round(dark()?0xff20bf64:0xff1daa61,16));cap.setVisibility(View.INVISIBLE);if(pair){cap.setAlpha(0);pencil.setAlpha(0);} // sin fondo en la columna se ven los de WhatsApp
        View[] parts={drawn(0),second,pencil,cap};int[][] boxes={last[0],last[1],last[1],last[2]};
        for(int i=0;i<4;i++){
            int[] box=boxes[i];
            FrameLayout.LayoutParams at=new FrameLayout.LayoutParams(box[2]-box[0],box[3]-box[1],Gravity.TOP|Gravity.LEFT);
            at.leftMargin=box[0]-left;at.topMargin=box[1]-top;view.addView(parts[i],at);
        }
        FrameLayout.LayoutParams column=new FrameLayout.LayoutParams(right-left,FrameLayout.LayoutParams.MATCH_PARENT);
        column.leftMargin=room;FrameLayout all=new FrameLayout(this);all.setClipChildren(false);all.setAlpha(0);
        all.addView(view,column);
        all.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        WindowManager.LayoutParams lp=params(new int[]{left-room,top,right,last[2][1]+Ui.dp(this,13)});
        lp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;lp.setTitle("Museful máscara");
        if(pair&&veil==null){ // antes que la máscara y los botones, para quedar debajo
            View sheet=new View(this);sheet.setBackgroundColor(background());sheet.setAlpha(0);
            sheet.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            try{windows.addView(sheet,sheet());veil=sheet;}catch(RuntimeException ignored){}
        }
        try{windows.addView(all,lp);mask=all;strip=view;}catch(RuntimeException ignored){}
    }
    private void unmask(){
        if(mask!=null){drop(mask);mask=null;strip=null;}
        handler.removeCallbacks(unveil);pager=null;if(veil!=null){drop(veil);veil=null;}
    }
    /** De la barra de estado a la de pestañas. */
    private WindowManager.LayoutParams sheet(){
        WindowMetrics screen=windows.getCurrentWindowMetrics();
        int top=screen.getWindowInsets().getInsets(WindowInsets.Type.statusBars()).top;
        WindowManager.LayoutParams lp=params(new int[]{0,top,screen.getBounds().width(),nav==null?last[2][3]:nav[1]});
        lp.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;lp.setTitle("Museful fundido");return lp;
    }
    private boolean plain(int slot){String id=Actions.get(this,slot);return "original".equals(id)||"hide".equals(id);}
    private View drawn(int slot){
        if(plain(slot))return new View(this);
        Button button=shortcut(slot,Actions.get(this,slot));button.setStateListAnimator(null);return button;
    }
    private GradientDrawable round(int color,int radius){
        GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(Ui.dp(this,radius));return shape;
    }
    /**
     * Con dos atajos se ven solo los botones, y las fechas entre ellos. Si alguno está quitado, la columna sigue lisa,
     * y el lápiz de Novedades se dibuja aquí: la máscara deja pasar los toques, así que sigue siendo el de WhatsApp.
     */
    private void show(){
        if(last==null||sliding)return;
        if(mask!=null){faces();mask.setAlpha(1);} // antes que los botones, que tardan más
        tools();
    }
    /** En Novedades, el lápiz de WhatsApp ocupa el lugar de Muse. */
    private void faces(){
        boolean pen=!chats&&news;
        second.setVisibility(pen?View.INVISIBLE:View.VISIBLE);pencil.setVisibility(pen?View.VISIBLE:View.INVISIBLE);
    }
    private void tools(){bar(null);place(0,last[0]);if(!chats&&news)clear(1);else place(1,last[1]);}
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
        if(glued==null?chats&&same(read,last)&&curtain==null:stale){stale=false;glue();}else copies(true);
        show();lift();
    }
    /** «Chats» es la primera pestaña de la barra inferior; null si la barra no está. */
    private static AccessibilityNodeInfo tab(AccessibilityNodeInfo root){
        List<AccessibilityNodeInfo> icons=root.findAccessibilityNodeInfosByViewId("com.whatsapp:id/navigation_bar_item_icon_container");
        return icons.isEmpty()||!icons.get(0).isVisibleToUser()?null:icons.get(0).getParent();
    }
    private static boolean list(AccessibilityNodeInfo root){
        AccessibilityNodeInfo tab=tab(root);if(tab==null)return false;
        tab.recycle();return true;
    }
    /** También con la pantalla apagada: Android puede tardar en dar el bloqueo por puesto. */
    private boolean locked(){
        return getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()||!getSystemService(PowerManager.class).isInteractive();
    }
    /**
     * Al bloquear se retira lo que va por encima de todo, o se vería sobre la pantalla de bloqueo. Las copias se quedan:
     * pertenecen a la ventana de WhatsApp, que está debajo, y así los originales ya salen tapados al desbloquear.
     */
    private void rest(){
        if(asleep){outside=false;return;}
        if(glued==null||buttons[0]==null||sliding){leave();return;}
        loose();unmask();seen=null;leaving=0;outside=false;asleep=true;
    }
    private void leave(){
        asleep=false;clear();unglue();seen=null;leaving=0;away=false;unmask();
    }
    /**
     * Otra pantalla de WhatsApp. Suele detectarse antes de que empiece la animación, con el inicio aún a la vista:
     * retirar la capa aquí destaparía los originales. Lo hace slide(); esto es para pantallas que no avisan.
     */
    private void hidden(){
        long now=SystemClock.uptimeMillis();
        if(curtain!=null&&now<raise-400){handler.postDelayed(refresh,30);return;}
        if(leaving==0)leaving=now;
        if(now-leaving>=400&&now>=hold){clear();leaving=0;}else handler.postDelayed(refresh,20);
    }
    private void refresh(){
        if(sliding&&!locked())return;
        if(windows==null||settings==null||!settings.getBoolean("enabled",true)){leave();return;}
        if(locked()){rest();return;}
        List<AccessibilityWindowInfo> all=getWindows();
        for(AccessibilityWindowInfo w:all){
            if(w.getType()==AccessibilityWindowInfo.TYPE_INPUT_METHOD){
                // Al volver de un chat, el teclado aún se está cerrando: retirarse ahora provocaba un parpadeo.
                if(SystemClock.uptimeMillis()<hold)handler.postDelayed(refresh,50);else clear();
                return;
            }
        }
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null){
            // Entre dos pantallas de WhatsApp hay un instante sin ventana activa: no es haber salido.
            if(outside&&curtain==null)return;
            long now=SystemClock.uptimeMillis();if(leaving==0)leaving=now;
            if(now-leaving>=400)left();else handler.postDelayed(refresh,50);
            return;
        }
        try{
            if(!"com.whatsapp".contentEquals(root.getPackageName()==null?"":root.getPackageName())){left();return;}
            if(outside&&curtain==null){
                Rect window=new Rect();root.getBoundsInScreen(window);
                boolean list=list(root);
                // Aún está creciendo: si es el inicio, baja el telón; si no se sabe, lo dirá el aviso de la pantalla.
                if(window.width()<windows.getCurrentWindowMetrics().getBounds().width()-2){if(list){opening();handler.postDelayed(refresh,30);}return;}
                if(!list)return;
            }
            outside=false;
            if(curtain!=null){
                // La ventana crece durante la apertura: hasta que ocupa la pantalla, las posiciones no valen.
                Rect window=new Rect();root.getBoundsInScreen(window);
                if(window.width()<windows.getCurrentWindowMetrics().getBounds().width()-2){handler.postDelayed(refresh,30);return;}
            }
            if(away&&!list(root))return; // en un chat basta una consulta, y corta
            int[] a=rect(root,"fab_third",true),b=rect(root,"extended_mini_fab",true),chat=rect(root,"fab",true);
            AccessibilityNodeInfo tab=tab(root);
            Rect screen=windows.getCurrentWindowMetrics().getBounds();
            // Si la ventana está desplazada, sus botones también: esas posiciones no se guardan.
            Rect whole=new Rect();root.refresh();root.getBoundsInScreen(whole);
            boolean valid=whole.left==0&&whole.width()==screen.width()&&Placement.valid(a,b,chat,screen.width(),screen.height(),getResources().getDisplayMetrics().density);
            boolean known=rect(root,"search_bar_inner_layout",true)!=null;
            if(tab!=null&&last!=null){prepare();if(home!=root.getWindowId()){unbar();nav=null;}home=root.getWindowId();bar(nav==null?root:null);away=false;chats=a!=null||tab.isSelected();
                // A veces la lista aparece antes que su aviso, ya en movimiento.
                if(mask!=null&&mask.getAlpha()==0&&curtain==null&&SystemClock.uptimeMillis()-added<450){news=!chats&&b!=null;slide(true,arrival());return;}
                home(a,b,chat,known,valid);return;}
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
        button.setStateListAnimator(null); // su sombra quedaría cortada por la ventana; la dibuja la máscara
        buttons[slot]=button;placed[slot]=r.clone();actions[slot]=id;
        try{windows.addView(button,params(r));}catch(RuntimeException e){buttons[slot]=null;}
    }
    private Button shortcut(int slot,String id){
        Button button=new Button(this);button.setAllCaps(false);button.setIncludeFontPadding(false);button.setPadding(0,0,0,0);
        button.setMinWidth(0);button.setMinHeight(0);button.setMinimumWidth(0);button.setMinimumHeight(0);
        // Sin clear(): destaparía los botones de WhatsApp antes de abrirse el destino. refresh() la retira después.
        button.setOnClickListener(v->{used=SystemClock.uptimeMillis();Actions.launch(this,slot);});
        Drawable icon=getDrawable(Actions.ICONS[Actions.index(id)]).mutate();icon.setTint(slot==0?0xffdfff9c:0xff17372c);
        LayerDrawable face=new LayerDrawable(new Drawable[]{round(slot==0?GREEN:0xffc5f580,13),icon});
        face.setLayerGravity(1,Gravity.CENTER);face.setLayerSize(1,Ui.dp(this,29),Ui.dp(this,29)); // la proporción del icono de la app
        button.setBackground(face);
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        button.setContentDescription("Museful · "+Actions.label(this,id));
        return button;
    }
    /** Tapa lisa: disimula el botón y absorbe los toques para no abrir la IA sin querer. */
    private Button patch(){
        Button button=new Button(this);button.setClickable(true);
        button.setBackgroundColor(background());
        button.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return button;
    }
    // ponytail: colores fijos, medidos en WhatsApp; leer el píxel real exigiría permiso de captura.
    private int background(){return dark()?0xff0a1014:0xffffffff;}
    private boolean dark(){
        int theme=Actions.theme(this);
        return theme==2||theme==0&&(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
    }
    @Override public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);handler.removeCallbacks(refresh);
        boolean up=(buttons[0]!=null||buttons[1]!=null)&&!sliding;
        changed=SystemClock.uptimeMillis();recall();
        if(!up||last==null){
            leave();
            // Primera vez en esta orientación: sin posiciones guardadas, tapa como al abrir WhatsApp.
            if(up){outside=true;hold=0;opening();}
            handler.postDelayed(refresh,100);return;
        }
        // Al girar o cambiar de tema, los botones no se quitan: se mueven y se rehace lo que lleva color de fondo.
        unmask();unglue();unbar();nav=null;seen=null;leaving=0;hold=changed+600;
        prepare();show();
        // WhatsApp rehace su pantalla y sus botones suben hasta su sitio: asomarían por debajo de los de Museful.
        if(veil!=null){veil.setAlpha(1);handler.removeCallbacks(unveil);handler.postDelayed(unveil,400);}
        handler.postDelayed(refresh,650);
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
    private void clear(){loose();copies(false);}
    /** Retira lo que Museful pone por encima; las copias enganchadas se van con la ventana de WhatsApp. */
    private void loose(){
        stop();
        for(int i=0;i<2;i++)clear(i);
        unbar();if(mask!=null)mask.setAlpha(0);
        handler.removeCallbacks(unveil);pager=null;if(veil!=null){veil.animate().cancel();veil.setAlpha(0);}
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
