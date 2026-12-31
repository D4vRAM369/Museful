package io.github.d4vram369.museful;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

final class Ui {
    // Recursos, no colores: cada pantalla los resuelve en claro o en oscuro.
    static final int TEXT = R.color.text, MUTED = R.color.muted, ACCENT = R.color.primary;
    static int dp(Context c, float n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }
    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    /** Pantalla vacía, con desplazamiento y márgenes para las barras del sistema. */
    static LinearLayout shell(Activity a) {
        ScrollView scroll = new ScrollView(a); scroll.setFillViewport(true); scroll.setBackgroundColor(a.getColor(R.color.bg));
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a,22),dp(a,18),dp(a,22),dp(a,32));
        scroll.addView(box); a.setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
        });
        return box;
    }
    static LinearLayout page(Activity a, String title, String subtitle) {
        LinearLayout box = shell(a); title(box, title); text(box, subtitle, 15, MUTED); return box;
    }
    static void title(LinearLayout p, String s) {
        TextView v = text(p, s, 28, TEXT); v.setTypeface(MEDIUM); v.setAccessibilityHeading(true);
    }
    static TextView text(LinearLayout p, String s, int size, int color) {
        TextView v = new TextView(p.getContext()); v.setText(s); v.setTextSize(size); v.setTextColor(p.getContext().getColor(color));
        v.setPadding(0,dp(p.getContext(),8),0,dp(p.getContext(),8)); p.addView(v); return v;
    }
    static void section(LinearLayout p, String s) { TextView v = text(p,s,19,ACCENT); v.setTypeface(MEDIUM); v.setAccessibilityHeading(true); v.setPadding(0,dp(p.getContext(),18),0,dp(p.getContext(),6)); }
    static GradientDrawable shape(Context c, int color, int radius, boolean border) {
        GradientDrawable g = new GradientDrawable(); g.setColor(c.getColor(color)); g.setCornerRadius(dp(c,radius));
        if (border) g.setStroke(Math.max(1,dp(c,1)),c.getColor(R.color.line)); return g;
    }
    private static Drawable touch(Context c, GradientDrawable shape) {
        return new RippleDrawable(ColorStateList.valueOf(c.getColor(R.color.muted)&0x33ffffff),shape,shape(c,R.color.card,14,false));
    }
    static ImageView icon(Context c, int image, int back, int front, int size, int radius) {
        ImageView v = new ImageView(c); v.setImageResource(image); v.setImageTintList(ColorStateList.valueOf(c.getColor(front)));
        v.setBackground(shape(c,back,radius,false)); int pad = dp(c,size*.24f); v.setPadding(pad,pad,pad,pad); return v;
    }
    /** Acción principal de la pantalla. */
    static Button primary(LinearLayout p, String s, Runnable click) {
        Button b = button(p,s,click); b.setTextColor(p.getContext().getColor(R.color.on_primary)); b.setTypeface(MEDIUM);
        b.setBackground(touch(p.getContext(),shape(p.getContext(),R.color.primary,14,false))); return b;
    }
    /** Acción secundaria, sin caja. */
    static Button plain(LinearLayout p, String s, Runnable click) {
        Button b = button(p,s,click); b.setBackground(touch(p.getContext(),shape(p.getContext(),R.color.bg,14,false))); return b;
    }
    /** Fila informativa: icono, nombre y explicación. */
    static LinearLayout item(LinearLayout p, View icon, String over, String name, String detail) {
        Context c = p.getContext(); LinearLayout row = new LinearLayout(c); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,dp(c,9),0,dp(c,9));
        if (icon != null) {
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c,42),dp(c,42)); lp.setMarginEnd(dp(c,14)); row.addView(icon,lp);
        }
        LinearLayout words = new LinearLayout(c); words.setOrientation(LinearLayout.VERTICAL);
        if (over != null) text(words,over,13,MUTED).setPadding(0,0,0,0);
        TextView title = text(words,name,16,TEXT); title.setTypeface(MEDIUM); title.setPadding(0,0,0,0);
        if (detail != null) text(words,detail,14,MUTED).setPadding(0,dp(c,2),0,0);
        row.addView(words,new LinearLayout.LayoutParams(0,-2,1)); p.addView(row); return row;
    }
    /** La misma fila como tarjeta que se puede tocar. */
    static void card(LinearLayout p, View icon, String over, String name, String detail, boolean choice, Runnable click) {
        Context c = p.getContext(); LinearLayout row = item(p,icon,over,name,detail); int pad = dp(c,13); row.setPadding(pad,pad,pad,pad);
        row.setBackground(touch(c,shape(c,R.color.card,14,true)));
        if (choice) {
            ImageView down = new ImageView(c); down.setImageResource(R.drawable.ic_down); down.setImageTintList(ColorStateList.valueOf(c.getColor(MUTED)));
            row.addView(down,new LinearLayout.LayoutParams(dp(c,24),dp(c,24)));
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) row.getLayoutParams(); lp.width = -1; lp.setMargins(0,dp(c,5),0,dp(c,5));
        row.setOnClickListener(v->click.run());
        // Para que TalkBack la anuncie como botón y no como un grupo.
        row.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(v,info); info.setClassName(Button.class.getName());
            }
        });
    }
    static Button button(LinearLayout p, String s, Runnable click) {
        Context c = p.getContext(); Button b = new Button(c); b.setText(s); b.setTextColor(c.getColor(TEXT)); b.setAllCaps(false);
        b.setMinHeight(dp(c,52)); b.setStateListAnimator(null);
        b.setBackground(touch(c,shape(c,R.color.card,14,true))); b.setPadding(dp(c,14),dp(c,8),dp(c,14),dp(c,8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(p.getContext(),6),0,dp(p.getContext(),6));
        p.addView(b,lp); b.setOnClickListener(v->click.run()); return b;
    }
    static EditText input(LinearLayout p, String hint, boolean multi) {
        EditText e = new EditText(p.getContext()); e.setHint(hint); e.setTextColor(p.getContext().getColor(TEXT)); e.setHintTextColor(p.getContext().getColor(MUTED));
        e.setSingleLine(!multi);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | (multi ? android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        e.setSaveEnabled(false); e.setAutofillHints((String[]) null); e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        p.addView(e); return e;
    }
    static void toast(Context c, String text) { Toast.makeText(c,text,Toast.LENGTH_LONG).show(); }
    static void launch(Context c, Intent i) {
        try { c.startActivity(i); } catch (ActivityNotFoundException | SecurityException e) { toast(c,"No hay una aplicación disponible para este acceso."); }
    }
    static void error(Activity a, String text) {
        new AlertDialog.Builder(a).setTitle("No se pudo completar").setMessage(text).setPositiveButton("Cerrar",null).show();
    }
}
