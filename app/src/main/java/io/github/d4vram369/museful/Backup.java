package io.github.d4vram369.museful;
import android.content.*;
import org.json.*;
import java.util.*;

/** Qué entra en la copia y cómo se suma a lo que ya hay. Leer y escribir notas exige haberse autenticado hace menos de 60 s. */
final class Backup {
    static boolean locked(Context c){return new SealedFile(c,"notes",true).exists();}
    static JSONObject collect(Context c) throws Exception {
        JSONObject settings=new JSONObject();
        for(Map.Entry<String,?> e:Actions.prefs(c).getAll().entrySet())if(allowed(e.getKey(),e.getValue()))settings.put(e.getKey(),e.getValue());
        return new JSONObject().put("version",1).put("notes",new JSONArray(notes(c))).put("reminders",Reminders.read(c))
            .put("phrases",new JSONArray(Phrases.read(c))).put("settings",settings);
    }
    /** Comprueba la copia entera antes de tocar nada. */
    static JSONObject check(String raw) throws JSONException {
        JSONObject copy=new JSONObject(raw);
        if(copy.getInt("version")!=1)throw new JSONException("Versión desconocida");
        strings(copy.getJSONArray("notes"));strings(copy.getJSONArray("phrases"));copy.getJSONObject("settings");
        JSONArray reminders=copy.getJSONArray("reminders");
        for(int i=0;i<reminders.length();i++){reminders.getJSONObject(i).getString("title");reminders.getJSONObject(i).getLong("when");}
        return copy;
    }
    static void restore(Context c,JSONObject copy) throws Exception {
        // Se lee todo antes de escribir: si algo no se puede abrir, no cambia nada.
        List<String> incoming=strings(copy.getJSONArray("notes")),old=incoming.isEmpty()?List.of():notes(c),saved=strings(copy.getJSONArray("phrases"));
        List<String> all=BackupBox.merge(old,incoming,Integer.MAX_VALUE);
        List<String> phrases=BackupBox.merge(Phrases.custom(c)?Phrases.read(c):List.of(),saved,Phrases.MAX);
        Reminders.read(c);
        if(all.size()>old.size())new SealedFile(c,"notes",true).write(new JSONArray(all).toString());
        Reminders.merge(c,copy.getJSONArray("reminders"));
        Phrases.write(c,phrases);
        SharedPreferences.Editor edit=Actions.prefs(c).edit();JSONObject settings=copy.getJSONObject("settings");
        for(Iterator<String> keys=settings.keys();keys.hasNext();){
            String key=keys.next();Object value=settings.get(key);
            if(!allowed(key,value))continue;
            if(value instanceof Integer)edit.putInt(key,(Integer)value);
            else if(value instanceof Boolean)edit.putBoolean(key,(Boolean)value);
            else edit.putString(key,(String)value);
        }
        if(!edit.commit())throw new java.io.IOException();
    }
    /** Solo ajustes conocidos y con valores válidos: las posiciones de los botones dependen de cada móvil y no se copian. */
    private static boolean allowed(String key,Object value){
        if("enabled".equals(key))return value instanceof Boolean;
        if("profile".equals(key)||"theme".equals(key)||"look".equals(key))return value instanceof Integer&&(Integer)value>=0&&(Integer)value<=2;
        if(key.matches("action\\.[0-2]\\.[01]"))return value instanceof String&&Arrays.asList(Actions.IDS).contains(value);
        return key.matches("app\\.[0-2]\\.[01]")&&value instanceof String;
    }
    private static List<String> notes(Context c) throws Exception {
        String raw=new SealedFile(c,"notes",true).read();
        return raw.isEmpty()?new ArrayList<>():strings(new JSONArray(raw));
    }
    private static List<String> strings(JSONArray from) throws JSONException {
        List<String> list=new ArrayList<>();for(int i=0;i<from.length();i++)list.add(from.getString(i));return list;
    }
}
