package io.github.d4vram369.museful;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;

/** Dibujo de una lista de chats con los dos botones de IA o con los de Museful. */
@android.annotation.SuppressLint("ViewConstructor") // solo se crea desde código
final class Scene extends FrameLayout {
    private static final int ROW=82;
    private static final String[] TIMES={"20:49","20:35","19:58","19:12"};
    private static final int[] NAMES={92,120,76,104}, LINES={130,96,138,84};
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar=new RectF();
    /** Con stuck, los botones son los de IA y avisan al intentar quitarlos. Sin él, son los de Museful. */
    Scene(Context c,Runnable stuck,boolean animate){
        super(c);setWillNotDraw(false);setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setBackground(Ui.shape(c,R.color.card,18,true));setClipToOutline(true);
        for(int i=0;i<2;i++){
            boolean top=i==0;
            ImageView v;
            if(stuck!=null){
                v=icon(i+1,top?R.drawable.ic_ring:R.drawable.ic_spark,R.color.ai,R.color.on_ai);
                v.setContentDescription(c.getString(R.string.scene_try,top?"Meta AI":"Muse"));
                v.setOnClickListener(b->{
                    // Android acorta estas animaciones a cero si el usuario las desactiva.
                    float d=Ui.dp(c,5);ObjectAnimator.ofFloat(b,"translationX",0,-d,d,-d/2,0).setDuration(300).start();
                    b.performHapticFeedback(HapticFeedbackConstants.REJECT);stuck.run();
                });
            }else{
                v=icon(i+1,top?R.drawable.ic_write:R.drawable.ic_clock,top?R.color.slot_top:R.color.slot_bottom,top?R.color.on_slot_top:R.color.on_slot_bottom);
                v.setContentDescription(top?c.getString(R.string.scene_top):c.getString(R.string.scene_bottom));
                if(animate){
                    v.setRotationY(90);
                    ObjectAnimator turn=ObjectAnimator.ofFloat(v,"rotationY",90,0).setDuration(450);turn.setStartDelay(150+i*150);turn.start();
                }
            }
        }
        icon(3,R.drawable.ic_chat,R.color.chat,R.color.card).setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private ImageView icon(int row,int image,int back,int front){
        Context c=getContext();ImageView v=Ui.icon(c,image,back,front,48,15);
        LayoutParams lp=new LayoutParams(Ui.dp(c,48),Ui.dp(c,48),Gravity.TOP|Gravity.END);
        lp.setMargins(0,Ui.dp(c,row*ROW+26),Ui.dp(c,12),0);addView(v,lp);return v;
    }
    @Override protected void onDraw(Canvas canvas){
        float d=getResources().getDisplayMetrics().density;
        canvas.save();canvas.scale(d,d);
        float right=getWidth()/d-14;
        for(int i=0;i<TIMES.length;i++){
            float y=i*ROW;
            paint.setColor(getContext().getColor(R.color.line));
            canvas.drawCircle(37,y+41,23,paint);
            bar.set(74,y+27,74+NAMES[i],y+37);canvas.drawRoundRect(bar,5,5,paint);
            bar.set(74,y+47,74+LINES[i],y+57);canvas.drawRoundRect(bar,5,5,paint);
            paint.setColor(getContext().getColor(R.color.muted));
            paint.setTextSize(12);paint.setTextAlign(Paint.Align.RIGHT);canvas.drawText(TIMES[i],right,y+19,paint);
        }
        canvas.restore();
    }
    @Override protected void onMeasure(int w,int h){super.onMeasure(w,MeasureSpec.makeMeasureSpec(Ui.dp(getContext(),TIMES.length*ROW+2),MeasureSpec.EXACTLY));}
}
