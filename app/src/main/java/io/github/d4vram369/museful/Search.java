package io.github.d4vram369.museful;
import java.text.Normalizer;
import java.util.Locale;

/** Búsqueda por nombre. Sin Android, para probarla en el ordenador. */
final class Search {
    /** Vale cualquier trozo del nombre, sin distinguir mayúsculas ni tildes. */
    static boolean matches(String name,String query){return fold(name).contains(fold(query.trim()));}
    // NFD separa la letra de su tilde; \p{M} son las tildes ya sueltas.
    private static String fold(String s){return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT);}
}
