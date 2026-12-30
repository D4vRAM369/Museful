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
        System.out.println("PASS "+total+" host checks");
    }
}
