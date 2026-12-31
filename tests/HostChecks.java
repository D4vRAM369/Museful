package io.github.d4vram369.museful;
import java.util.*;
import javax.crypto.*;
import java.security.*;
import java.nio.charset.StandardCharsets;

public final class HostChecks {
    private static int total;
    private static void check(boolean value){total++;if(!value)throw new AssertionError("Check "+total);}
    public static void main(String[] args)throws Exception{
        KeyGenerator g=KeyGenerator.getInstance("AES");g.init(256);var key=g.generateKey();
        byte[] plain="Nota privada: café".getBytes(StandardCharsets.UTF_8);
        byte[] a=CipherBox.seal(plain,key),b=CipherBox.seal(plain,key);
        check(Arrays.equals(CipherBox.open(a,key),plain));
        check(!Arrays.equals(a,b));
        check(!new String(a,StandardCharsets.ISO_8859_1).contains("Nota privada"));
        byte[] broken=a.clone();broken[broken.length-1]^=1;
        try{CipherBox.open(broken,key);throw new AssertionError();}catch(GeneralSecurityException expected){total++;}
        try{CipherBox.open(a,g.generateKey());throw new AssertionError();}catch(GeneralSecurityException expected){total++;}
        for(byte[] malformed:new byte[][]{new byte[0],new byte[31],new byte[40]}){
            try{CipherBox.open(malformed,key);throw new AssertionError();}catch(GeneralSecurityException expected){total++;}
        }
        check(CipherBox.open(CipherBox.seal(new byte[0],key),key).length==0);
        int[] one={912,1646,1017,1751},two={912,1803,1017,1908},chat={891,1961,1038,2108};
        check(Placement.valid(one,two,chat,1080,2400,2.625f));
        check(!Placement.valid(null,two,chat,1080,2400,2.625f));
        check(!Placement.valid(two,one,chat,1080,2400,2.625f));
        check(!Placement.valid(one,chat,chat,1080,2400,2.625f));
        check(!Placement.valid(one,two,chat,900,2400,2.625f));
        check(!Placement.valid(new int[]{0,0,1000,1000},two,chat,1080,2400,2.625f));
        check(!Placement.valid(one,two,chat,1080,1000,2.625f));
        char[] password="contraseña larga".toCharArray();
        byte[] copy=BackupBox.seal(plain,password),again=BackupBox.seal(plain,password);
        check(Arrays.equals(BackupBox.open(copy,password),plain));
        check(!Arrays.equals(copy,again)&&!new String(copy,StandardCharsets.ISO_8859_1).contains("Nota privada"));
        check(BackupBox.mine(copy)&&!BackupBox.mine(plain)&&!BackupBox.mine(new byte[0]));
        byte[] salt=copy.clone();salt[10]^=1;byte[] body=copy.clone();body[body.length-1]^=1;
        for(byte[] bad:new byte[][]{salt,body,Arrays.copyOf(copy,copy.length-1),Arrays.copyOf(copy,30),plain}){
            try{BackupBox.open(bad,password);throw new AssertionError();}catch(GeneralSecurityException expected){total++;}
        }
        try{BackupBox.open(copy,"contraseña Larga".toCharArray());throw new AssertionError();}catch(GeneralSecurityException expected){total++;}
        // Importar nunca quita ni repite, y hacerlo dos veces da lo mismo.
        List<String> mine=List.of("a","b"),incoming=List.of("b","c","d");
        List<String> joined=BackupBox.merge(mine,incoming,9);
        check(joined.equals(List.of("a","b","c","d"))&&BackupBox.merge(joined,incoming,9).equals(joined));
        check(BackupBox.merge(mine,incoming,3).equals(List.of("a","b","c"))&&BackupBox.merge(mine,incoming,1).equals(mine));
        check(Search.matches("Cámara","camara")&&Search.matches("camara","CÁMARA")&&Search.matches("Google Maps"," maps "));
        check(Search.matches("Spotify","")&&!Search.matches("Spotify","maps"));
        System.out.println("PASS "+total+" host checks");
    }
}
