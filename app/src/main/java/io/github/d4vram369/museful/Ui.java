package io.github.d4vram369.museful;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class Ui {
    static final int BG = Color.rgb(17,29,26), CARD = Color.rgb(30,48,41),
            TEXT = Color.rgb(234,242,231), MUTED = Color.rgb(172,193,177), GREEN = Color.rgb(197,245,128);
    static int dp(Context c, float n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }
    static LinearLayout page(Activity a, String title, String subtitle) {
        a.getWindow().setStatusBarColor(BG);
        a.getWindow().setNavigationBarColor(BG);
        ScrollView scroll = new ScrollView(a); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        LinearLayout box = new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a,22),dp(a,18),dp(a,22),dp(a,32));
        scroll.addView(box); a.setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom); return insets;
        });
        text(box, "MUSEFUL · MAKE MUSE USEFUL", 11, GREEN);
        TextView header = text(box, title, 30, TEXT); header.setTypeface(null, Typeface.BOLD);
        text(box, subtitle, 15, MUTED);
        return box;
    }
    static TextView text(LinearLayout p, String s, int size, int color) {
        TextView v = new TextView(p.getContext()); v.setText(s); v.setTextSize(size); v.setTextColor(color);
        v.setPadding(0,dp(p.getContext(),8),0,dp(p.getContext(),8)); p.addView(v); return v;
    }
    static void section(LinearLayout p, String s) { text(p,s,19,GREEN).setTypeface(null,Typeface.BOLD); }
    static Button button(LinearLayout p, String s, Runnable click) {
        Button b = new Button(p.getContext()); b.setText(s); b.setTextColor(TEXT); b.setAllCaps(false);
        b.setMinHeight(dp(p.getContext(),52));
        GradientDrawable bg = new GradientDrawable(); bg.setColor(CARD); bg.setCornerRadius(dp(p.getContext(),14));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(p.getContext(),6),0,dp(p.getContext(),6));
        p.addView(b,lp); b.setOnClickListener(v->click.run()); return b;
    }
    static EditText input(LinearLayout p, String hint, boolean multi) {
        EditText e = new EditText(p.getContext()); e.setHint(hint); e.setTextColor(TEXT); e.setHintTextColor(MUTED);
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
