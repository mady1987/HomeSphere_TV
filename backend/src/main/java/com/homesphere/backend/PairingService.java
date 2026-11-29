package com.homesphere.backend;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PairingService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final ConcurrentHashMap<UUID, PairingSession> sessions = new ConcurrentHashMap<>();
    private final SecretVault vault;
    private final ClaudeClient claude;
    private final String publicBaseUrl;
    private final long pairingLifetimeSeconds;

    public PairingService(SecretVault vault, ClaudeClient claude,
                          @Value("${homesphere.public-base-url:}") String publicBaseUrl,
                          @Value("${homesphere.pairing-lifetime-seconds:300}") long pairingLifetimeSeconds) {
        this.vault = vault;
        this.claude = claude;
        this.publicBaseUrl = publicBaseUrl == null ? "" : publicBaseUrl.replaceAll("/+$", "");
        this.pairingLifetimeSeconds = pairingLifetimeSeconds;
    }

    @PostConstruct
    void validatePublicBaseUrl() {
        try {
            URI uri = URI.create(publicBaseUrl);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null ||
                    uri.getQuery() != null || uri.getFragment() != null || !uri.getPath().isEmpty()) {
                throw new IllegalArgumentException();
            }
        } catch (Exception e) {
            throw new IllegalStateException("HOMESPHERE_PUBLIC_BASE_URL must be an HTTPS origin such as https://192.168.1.20:8443.");
        }
    }

    public synchronized ApiModels.PairingCreated createPairing() {
        pruneExpired();
        if (sessions.size() >= 20) throw new ApiFailure(429, "Too many active pairing sessions. Try again shortly.");
        UUID id = UUID.randomUUID();
        String token = randomToken();
        Instant expiry = Instant.now().plusSeconds(pairingLifetimeSeconds);
        String qrUrl = publicBaseUrl + "/configure/index.html#pairingId=" + id + "&token=" + token;
        PairingSession session = new PairingSession(id, expiry, hash(token), qrUrl);
        sessions.put(id, session);
        return new ApiModels.PairingCreated(id.toString(), qrUrl, expiry);
    }

    public synchronized byte[] qrPng(UUID id) {
        PairingSession session = session(id);
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 2);
            BitMatrix matrix = new MultiFormatWriter().encode(session.qrUrl, BarcodeFormat.QR_CODE, 640, 640, hints);
            BufferedImage image = new BufferedImage(640, 640, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < 640; y++) {
                for (int x = 0; x < 640; x++) image.setRGB(x, y, matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new ApiFailure(500, "Could not generate the provider pairing QR code.");
        }
    }

    public synchronized ApiModels.RedeemResponse redeem(UUID id, String token) {
        PairingSession session = session(id);
        if (session.state != State.WAITING_FOR_PHONE || session.mobileTokenHash == null ||
                !matches(session.mobileTokenHash, token)) {
            throw new ApiFailure(401, "This pairing QR is invalid or has already been used.");
        }
        session.mobileTokenHash = null; // QR token is one-time.
        String mobileSessionToken = randomToken();
        session.mobileSessionHash = hash(mobileSessionToken);
        return new ApiModels.RedeemResponse(mobileSessionToken, session.expiresAt);
    }

    public synchronized ApiModels.PairingStatus submitApiKey(UUID id, String mobileToken, String apiKey) {
        PairingSession session = session(id);
        requireMobile(session, mobileToken);
        if (session.state != State.WAITING_FOR_PHONE) throw new ApiFailure(409, "This pairing session is no longer accepting a key.");
        if (apiKey == null || apiKey.isBlank() || apiKey.length() > 512 || apiKey.indexOf('\n') >= 0 || apiKey.indexOf('\r') >= 0) {
            throw new ApiFailure(400, "Enter a valid Anthropic API key.");
        }
        String candidate = apiKey.trim();
        try {
            if (!claude.validateKey(candidate)) throw new ApiFailure(422, "Claude could not validate that key. Check it and try again.");
        } catch (ApiFailure failure) {
            session.validationFailed = true;
            throw failure;
        }
        session.validationFailed = false;
        session.encryptedPendingKey = vault.encryptPending(candidate);
        session.state = State.WAITING_FOR_TV_APPROVAL;
        return status(session);
    }

    public synchronized ApiModels.PairingStatus mobileStatus(UUID id, String mobileToken) {
        PairingSession session = session(id);
        requireMobile(session, mobileToken);
        ApiModels.PairingStatus result = status(session);
        if (isTerminal(session.state)) session.mobileSessionHash = null;
        return result;
    }

    public synchronized ApiModels.PairingStatus tvStatus(UUID id) {
        return status(session(id));
    }

    public synchronized ApiModels.PairingStatus approve(UUID id) {
        PairingSession session = session(id);
        if (session.state != State.WAITING_FOR_TV_APPROVAL || session.encryptedPendingKey == null) {
            throw new ApiFailure(409, "There is no verified phone request awaiting approval.");
        }
        String apiKey = vault.decryptPending(session.encryptedPendingKey);
        vault.saveProviderKey(apiKey);
        session.encryptedPendingKey = null;
        session.mobileSessionHash = null;
        session.state = State.CONNECTED;
        return status(session);
    }

    public synchronized ApiModels.PairingStatus reject(UUID id) {
        PairingSession session = session(id);
        session.encryptedPendingKey = null;
        session.mobileSessionHash = null;
        session.mobileTokenHash = null;
        session.state = State.REJECTED;
        return status(session);
    }

    public synchronized ApiModels.PairingStatus providerStatus() {
        return new ApiModels.PairingStatus(vault.hasProviderKey() ? "CONNECTED" : "DISCONNECTED",
                vault.hasProviderKey() ? "Anthropic provider is connected." : "No AI provider is connected.", null,
                vault.hasProviderKey());
    }

    public synchronized ApiModels.PairingStatus disconnect() {
        vault.clearProviderKey();
        sessions.values().forEach(session -> {
            session.encryptedPendingKey = null;
            session.mobileSessionHash = null;
            session.mobileTokenHash = null;
            session.state = State.REJECTED;
        });
        return providerStatus();
    }

    public synchronized ApiModels.PairingStatus testConnection() {
        String key = vault.loadProviderKey();
        if (key == null) throw new ApiFailure(409, "No AI provider is connected.");
        if (!claude.validateKey(key)) throw new ApiFailure(422, "Claude rejected the stored key. Replace it from the phone.");
        return new ApiModels.PairingStatus("CONNECTED", "Claude connection succeeded.", null, true);
    }

    public synchronized String ask(ApiModels.ChatRequest request) {
        String key = vault.loadProviderKey();
        if (key == null) throw new ApiFailure(409, "Connect an AI provider from settings first.");
        if (request == null || request.question() == null || request.question().isBlank() || request.question().length() > 4000) {
            throw new ApiFailure(400, "Enter a question up to 4,000 characters.");
        }
        return claude.ask(key, request.question().trim(), request.history());
    }

    private PairingSession session(UUID id) {
        pruneExpired();
        PairingSession session = sessions.get(id);
        if (session == null) throw new ApiFailure(404, "Pairing session was not found or has expired.");
        if (Instant.now().isAfter(session.expiresAt)) {
            expire(session);
            throw new ApiFailure(410, "Pairing session has expired. Start a new connection on the TV.");
        }
        return session;
    }

    private void requireMobile(PairingSession session, String token) {
        if (session.mobileSessionHash == null || !matches(session.mobileSessionHash, token)) {
            throw new ApiFailure(401, "This phone session is no longer authorized.");
        }
    }

    private static ApiModels.PairingStatus status(PairingSession session) {
        String message = switch (session.state) {
            case WAITING_FOR_PHONE -> session.validationFailed ? "The phone submitted a key that Claude could not verify. The user can retry on the phone." : "Scan the QR on the TV and enter the API key on your phone.";
            case WAITING_FOR_TV_APPROVAL -> "Claude verified the key. Approve this request on the TV.";
            case CONNECTED -> "Claude is connected.";
            case REJECTED -> "The TV rejected or disconnected this pairing.";
            case EXPIRED -> "Pairing expired. Start again on the TV.";
        };
        return new ApiModels.PairingStatus(session.state.name(), message, session.expiresAt,
                session.state == State.CONNECTED);
    }

    private void pruneExpired() {
        Instant now = Instant.now();
        sessions.values().removeIf(session -> {
            if (!now.isAfter(session.expiresAt)) return false;
            expire(session);
            return true;
        });
    }

    private static void expire(PairingSession session) {
        session.mobileTokenHash = null;
        session.mobileSessionHash = null;
        session.encryptedPendingKey = null;
        session.state = State.EXPIRED;
    }

    private static boolean isTerminal(State state) {
        return state == State.CONNECTED || state == State.REJECTED || state == State.EXPIRED;
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Secure pairing is unavailable.", e);
        }
    }

    private static boolean matches(byte[] expectedHash, String token) {
        if (token == null || token.length() > 128) return false;
        return MessageDigest.isEqual(expectedHash, hash(token));
    }

    private enum State { WAITING_FOR_PHONE, WAITING_FOR_TV_APPROVAL, CONNECTED, REJECTED, EXPIRED }

    private static final class PairingSession {
        private final UUID id;
        private final Instant expiresAt;
        private final String qrUrl;
        private byte[] mobileTokenHash;
        private byte[] mobileSessionHash;
        private String encryptedPendingKey;
        private boolean validationFailed;
        private State state = State.WAITING_FOR_PHONE;

        private PairingSession(UUID id, Instant expiresAt, byte[] mobileTokenHash, String qrUrl) {
            this.id = id;
            this.expiresAt = expiresAt;
            this.mobileTokenHash = mobileTokenHash;
            this.qrUrl = qrUrl;
        }
    }
}
