package io.github.d4vram369.museful;
import android.content.Context;
import org.json.JSONArray;
import java.util.*;

/** Frases de Respuestas rápidas, cifradas como los recordatorios. Las propias van primero. */
final class Phrases {
    static final int MAX=30, LENGTH=1000;
    private static final List<String> INITIAL=List.of("Voy de camino.","Te respondo esta tarde.","¡Gracias! Lo reviso.");
    private static SealedFile file(Context c){return new SealedFile(c,"phrases",false);}
    static List<String> read(Context c) throws Exception {
        List<String> list=new ArrayList<>();
        if(!file(c).exists())list.addAll(INITIAL);
        else{JSONArray saved=new JSONArray(file(c).read());for(int i=0;i<saved.length();i++)list.add(saved.getString(i));}
        return list;
    }
    /** Si ya estaba, sube al principio en lugar de repetirse. */
    static void add(Context c,String text) throws Exception {
        List<String> list=read(c);list.remove(text);
        if(list.size()>=MAX)throw new IllegalStateException();
        list.add(0,text);write(c,list);
    }
    static void remove(Context c,String text) throws Exception {List<String> list=read(c);list.remove(text);write(c,list);}
    /** Si el usuario ha tocado la lista; si no, solo están las de ejemplo. */
    static boolean custom(Context c){return file(c).exists();}
    static void write(Context c,List<String> list) throws Exception {file(c).write(new JSONArray(list).toString());}
}
