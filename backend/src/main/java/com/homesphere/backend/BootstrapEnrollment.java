package com.homesphere.backend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;

@Component
public class BootstrapEnrollment {
    private final SecureRandom random = new SecureRandom();
    private final Instant expiresAt;
    private final byte[] codeHash;
    private boolean consumed;

    public BootstrapEnrollment(@Value("${homesphere.enrollment-code-lifetime-seconds:900}") long lifetimeSeconds) {
        int value = random.nextInt(100_000_000);
        String code = String.format("%08d", value);
        this.codeHash = sha256(code);
        this.expiresAt = Instant.now().plusSeconds(lifetimeSeconds);
        this.startupCode = code;
    }

    private final String startupCode;

    public String currentCode() {
        return startupCode;
    }

    public synchronized boolean consume(String candidate) {
        if (consumed || Instant.now().isAfter(expiresAt) || candidate == null) return false;
        boolean matches = MessageDigest.isEqual(codeHash, sha256(candidate.trim()));
        if (matches) consumed = true;
        return matches;
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Secure enrollment is unavailable.", e);
        }
    }
}
