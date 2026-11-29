package com.homesphere.backend;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class DeviceRegistry {
    private final BootstrapEnrollment enrollment;
    private final Path tokenHashFile;
    private final SecureRandom random = new SecureRandom();
    private byte[] enrolledTokenHash;

    public DeviceRegistry(BootstrapEnrollment enrollment,
                          @Value("${homesphere.data-directory:./data}") String dataDirectory) {
        this.enrollment = enrollment;
        this.tokenHashFile = Path.of(dataDirectory).resolve("tv-device.sha256");
    }

    @PostConstruct
    void load() {
        try {
            if (Files.exists(tokenHashFile)) {
                enrolledTokenHash = Base64.getDecoder().decode(Files.readString(tokenHashFile).trim());
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not load the enrolled TV credential.", e);
        }
    }

    public synchronized boolean hasEnrolledDevice() {
        return enrolledTokenHash != null;
    }

    public synchronized String enroll(String bootstrapCode) {
        if (enrolledTokenHash != null || !enrollment.consume(bootstrapCode)) {
            throw new ApiFailure(401, "Enrollment code is invalid or expired.");
        }
        byte[] token = new byte[32];
        random.nextBytes(token);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(token);
        enrolledTokenHash = sha256(rawToken);
        try {
            Files.createDirectories(tokenHashFile.getParent());
            Files.writeString(tokenHashFile, Base64.getEncoder().encodeToString(enrolledTokenHash));
        } catch (Exception e) {
            enrolledTokenHash = null;
            throw new ApiFailure(500, "Could not securely save the TV enrollment.");
        }
        return rawToken;
    }

    public synchronized boolean isAuthorized(String authorization) {
        if (enrolledTokenHash == null || authorization == null || !authorization.startsWith("Bearer ")) return false;
        String candidate = authorization.substring("Bearer ".length()).trim();
        if (candidate.isEmpty() || candidate.length() > 128) return false;
        return MessageDigest.isEqual(enrolledTokenHash, sha256(candidate));
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Secure device authorization is unavailable.", e);
        }
    }
}
