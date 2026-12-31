package io.github.d4vram369.museful;
import java.io.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Archivo de copia: cifrado con una contraseña, para poder abrirlo en otro móvil. Sin clases de Android: se prueba en el equipo. */
final class BackupBox {
    private static final byte[] HEAD={'M','U','S','C','O','P','I',1};
    // La contraseña es lo único que protege el archivo: cada intento de adivinarla debe costar caro.
    private static final int SALT=16,ROUNDS=600_000;
    static boolean mine(byte[] all){return all.length>HEAD.length+SALT&&Arrays.equals(Arrays.copyOf(all,HEAD.length),HEAD);}
    static byte[] seal(byte[] plain,char[] password) throws GeneralSecurityException,IOException {
        byte[] salt=new byte[SALT];new SecureRandom().nextBytes(salt);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(HEAD);out.write(salt);out.write(CipherBox.seal(plain,key(password,salt)));
        return out.toByteArray();
    }
    /** Con otra contraseña o un solo byte cambiado, falla: nunca devuelve datos a medias. */
    static byte[] open(byte[] all,char[] password) throws GeneralSecurityException {
        if(!mine(all))throw new GeneralSecurityException("No es una copia de Museful");
        int body=HEAD.length+SALT;
        return CipherBox.open(Arrays.copyOfRange(all,body,all.length),key(password,Arrays.copyOfRange(all,HEAD.length,body)));
    }
    private static SecretKey key(char[] password,byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec=new PBEKeySpec(password,salt,ROUNDS,256);
        try{return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),"AES");}
        finally{spec.clearPassword();}
    }
    /** Lo que ya había, seguido de lo nuevo sin repetir. Nunca quita nada; si no cabe todo, sobra lo último de la copia. */
    static List<String> merge(List<String> mine,List<String> copy,int max){
        List<String> all=new ArrayList<>(mine);
        for(String s:copy)if(all.size()<max&&!all.contains(s))all.add(s);
        return all;
    }
}
