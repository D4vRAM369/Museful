package io.github.d4vram369.museful;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** The file name and alias are private constants, never supplied through external Intents. */
final class SealedFile {
    private final AtomicFile file;
    private final String alias;
    private final boolean authentication;
    SealedFile(Context context, String name, boolean authentication) {
        this.file = new AtomicFile(new File(context.getFilesDir(), name + ".sealed"));
        this.alias = "museful." + name + ".v1";
        this.authentication = authentication;
    }
    private SecretKey key(boolean create) throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(alias)) return (SecretKey) store.getKey(alias, null);
        // Existing encrypted data must never be silently replaced after key loss.
        if (!create) throw new KeyStoreException("No se encuentra la clave de esta bóveda.");
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        KeyGenParameterSpec.Builder spec = new KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256);
        if (authentication) spec.setUserAuthenticationRequired(true).setUserAuthenticationParameters(
                60, KeyProperties.AUTH_BIOMETRIC_STRONG | KeyProperties.AUTH_DEVICE_CREDENTIAL);
        generator.init(spec.build());
        return generator.generateKey();
    }
    boolean exists() { return file.getBaseFile().exists() || new File(file.getBaseFile() + ".bak").exists(); }
    void delete() { file.delete(); }
    String read() throws GeneralSecurityException, IOException {
        if (!exists()) return "";
        byte[] all = file.readFully();
        byte[] plain=CipherBox.open(all,key(false));
        try{return new String(plain,StandardCharsets.UTF_8);}
        finally{java.util.Arrays.fill(plain,(byte)0);}
    }
    void write(String value) throws GeneralSecurityException, IOException {
        byte[] plain = value.getBytes(StandardCharsets.UTF_8);
        byte[] bytes;
        try { bytes = CipherBox.seal(plain, key(!exists())); }
        finally { java.util.Arrays.fill(plain, (byte) 0); }
        FileOutputStream stream = null;
        try {
            stream = file.startWrite();
            stream.write(bytes);
            file.finishWrite(stream);
        } catch (IOException e) {
            if (stream != null) file.failWrite(stream);
            throw e;
        }
    }
}
