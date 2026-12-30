package io.github.d4vram369.museful;
import java.io.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
final class CipherBox {
    static byte[] seal(byte[] plain, SecretKey key) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] iv = cipher.getIV();
        if (iv.length != 12) throw new GeneralSecurityException("IV inesperado");
        byte[] tag = new byte[] {'M', 'U', 'S', 1};
        cipher.updateAAD(tag);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(tag); bytes.write(iv); bytes.write(cipher.doFinal(plain));
        return bytes.toByteArray();
    }
    static byte[] open(byte[] all, SecretKey key) throws GeneralSecurityException {
        if (all.length < 32 || all[0] != 'M' || all[1] != 'U' || all[2] != 'S' || all[3] != 1)
            throw new GeneralSecurityException("Formato de fichero no válido");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, all, 4, 12));
        cipher.updateAAD(new byte[] {'M', 'U', 'S', 1});
        return cipher.doFinal(all, 16, all.length - 16);
    }
}
