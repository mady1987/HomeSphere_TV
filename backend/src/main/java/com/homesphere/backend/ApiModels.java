package com.homesphere.backend;

import java.time.Instant;
import java.util.List;

public final class ApiModels {
    private ApiModels() { }

    public record EnrollRequest(String code) { }
    public record EnrollResponse(String deviceToken) { }
    public record PairingCreated(String pairingId, String qrUrl, Instant expiresAt) { }
    public record RedeemRequest(String token) { }
    public record RedeemResponse(String sessionToken, Instant expiresAt) { }
    public record ApiKeyRequest(String apiKey) { }
    public record PairingStatus(String state, String message, Instant expiresAt, boolean connected) { }
    public record ChatMessage(String role, String content) { }
    public record ChatRequest(String question, List<ChatMessage> history) { }
    public record ChatResponse(String answer) { }
    public record ErrorResponse(String error) { }
}
