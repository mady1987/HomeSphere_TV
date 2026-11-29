package com.homesphere.backend;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.Base64;

/** AES-GCM encrypted-at-rest provider key. The master key must come from the OS secret store/env. */
@Component
public class SecretVault {
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String KEY_FILE_NAME = "anthropic-provider.enc";
    private final String masterKeyBase64;
    private final Path dataDirectory;
    private final SecureRandom random = new SecureRandom();
    private SecretKeySpec masterKey;

    public SecretVault(@Value("${homesphere.master-key-base64:}") String masterKeyBase64,
                       @Value("${homesphere.data-directory:./data}") String dataDirectory) {
        this.masterKeyBase64 = masterKeyBase64;
        this.dataDirectory = Path.of(dataDirectory);
    }

    @PostConstruct
    void initialize() {
        try {
            byte[] bytes = Base64.getDecoder().decode(masterKeyBase64);
            if (bytes.length != 32) throw new IllegalArgumentException();
            masterKey = new SecretKeySpec(bytes, "AES");
        } catch (Exception e) {
            throw new IllegalStateException("HOMESPHERE_MASTER_KEY_B64 must contain a base64-encoded 32-byte secret.");
        }
    }

    public synchronized boolean hasProviderKey() {
        return Files.isRegularFile(providerFile());
    }

    public synchronized void saveProviderKey(String key) {
        byte[] plain = key.getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = encrypt(plain);
        Path target = providerFile();
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(dataDirectory);
            Files.write(temp, encrypted);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            try { Files.deleteIfExists(temp); } catch (Exception ignored) { }
            throw new ApiFailure(500, "Could not save the encrypted provider credential.");
        } finally {
            java.util.Arrays.fill(plain, (byte) 0);
        }
    }

    public synchronized String loadProviderKey() {
        try {
            if (!Files.isRegularFile(providerFile())) return null;
            byte[] encrypted = Files.readAllBytes(providerFile());
            byte[] plain = decrypt(encrypted);
            try {
                return new String(plain, StandardCharsets.UTF_8);
            } finally {
                java.util.Arrays.fill(plain, (byte) 0);
            }
        } catch (Exception e) {
            throw new ApiFailure(500, "Stored provider credential could not be decrypted. Check the backend master key.");
        }
    }

    public synchronized void clearProviderKey() {
        try {
            Files.deleteIfExists(providerFile());
        } catch (Exception e) {
            throw new ApiFailure(500, "Could not remove the stored provider credential.");
        }
    }

    public String encryptPending(String value) {
        byte[] plain = value.getBytes(StandardCharsets.UTF_8);
        try {
            return Base64.getEncoder().encodeToString(encrypt(plain));
        } finally {
            java.util.Arrays.fill(plain, (byte) 0);
        }
    }

    public String decryptPending(String encoded) {
        byte[] plain = null;
        try {
            plain = decrypt(Base64.getDecoder().decode(encoded));
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new ApiFailure(500, "Pending credential could not be decrypted.");
        } finally {
            if (plain != null) java.util.Arrays.fill(plain, (byte) 0);
        }
    }

    private byte[] encrypt(byte[] plain) {
        try {
            byte[] iv = new byte[12];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, masterKey, new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(plain);
            byte[] packed = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, packed, 0, iv.length);
            System.arraycopy(encrypted, 0, packed, iv.length, encrypted.length);
            return packed;
        } catch (Exception e) {
            throw new ApiFailure(500, "Encryption failed.");
        }
    }

    private byte[] decrypt(byte[] packed) throws Exception {
        if (packed.length < 29) throw new IllegalArgumentException("Invalid encrypted data");
        byte[] iv = java.util.Arrays.copyOfRange(packed, 0, 12);
        byte[] ciphertext = java.util.Arrays.copyOfRange(packed, 12, packed.length);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, masterKey, new GCMParameterSpec(128, iv));
        return cipher.doFinal(ciphertext);
    }

    private Path providerFile() { return dataDirectory.resolve(KEY_FILE_NAME); }
}
