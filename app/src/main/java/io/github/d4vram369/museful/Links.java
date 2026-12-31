package io.github.d4vram369.museful;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;

/** Páginas de GitHub. Las abre el navegador: Museful no tiene permiso de Internet. */
final class Links {
    private static final String REPO="https://github.com/D4vRAM369/Museful";
    static String version(Context c){
        try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}
        catch(PackageManager.NameNotFoundException e){throw new IllegalStateException(e);} // es la propia app
    }
    static void updates(Context c){open(c,Uri.parse(REPO+"/releases/latest"));}
    /** Issue ya empezado. Solo lleva la versión de Museful; no se envía hasta que la persona lo publica. */
    static void suggest(Context c){
        // Sin «labels»: GitHub responde 404 a quien no puede poner etiquetas en el repositorio.
        open(c,Uri.parse(REPO+"/issues/new").buildUpon().appendQueryParameter("title",c.getString(R.string.idea_issue_title)+" ")
            .appendQueryParameter("body",c.getString(R.string.idea_issue_body,version(c))).build());
    }
    private static void open(Context c,Uri page){Ui.launch(c,new Intent(Intent.ACTION_VIEW,page));}
}
