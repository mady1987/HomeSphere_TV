package com.homesphere.backend;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.time.Duration;

@RestController
@RequestMapping("/api/v1")
public class PairingController {
    private final PairingService pairings;
    private final DeviceRegistry devices;
    private final LocalRateLimiter limits;

    public PairingController(PairingService pairings, DeviceRegistry devices, LocalRateLimiter limits) {
        this.pairings = pairings; this.devices = devices; this.limits = limits;
    }

    @PostMapping("/tv/enroll")
    public ApiModels.EnrollResponse enroll(@RequestBody ApiModels.EnrollRequest body, HttpServletRequest request) {
        limit(request, "enroll", 5, 300);
        return new ApiModels.EnrollResponse(devices.enroll(body == null ? null : body.code()));
    }

    @PostMapping("/tv/pairings")
    public ApiModels.PairingCreated create(@RequestHeader(value="Authorization", required=false) String auth, HttpServletRequest request) {
        requireTv(auth,request); limit(request,"pair",3,60); return pairings.createPairing();
    }

    @GetMapping(value="/tv/pairings/{id}/qr", produces=MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@RequestHeader(value="Authorization", required=false) String auth, @PathVariable UUID id, HttpServletRequest request) {
        requireTv(auth,request); return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(pairings.qrPng(id));
    }

    @GetMapping("/tv/pairings/{id}")
    public ApiModels.PairingStatus tvStatus(@RequestHeader(value="Authorization", required=false) String auth, @PathVariable UUID id, HttpServletRequest request) {
        requireTv(auth,request); return pairings.tvStatus(id);
    }

    @PostMapping("/tv/pairings/{id}/approve")
    public ApiModels.PairingStatus approve(@RequestHeader(value="Authorization", required=false) String auth, @PathVariable UUID id, HttpServletRequest request) {
        requireTv(auth,request); return pairings.approve(id);
    }

    @PostMapping("/tv/pairings/{id}/reject")
    public ApiModels.PairingStatus reject(@RequestHeader(value="Authorization", required=false) String auth, @PathVariable UUID id, HttpServletRequest request) {
        requireTv(auth,request); return pairings.reject(id);
    }

    @GetMapping("/tv/provider")
    public ApiModels.PairingStatus provider(@RequestHeader(value="Authorization", required=false) String auth, HttpServletRequest request) { requireTv(auth,request); return pairings.providerStatus(); }
    @DeleteMapping("/tv/provider")
    public ApiModels.PairingStatus disconnect(@RequestHeader(value="Authorization", required=false) String auth, HttpServletRequest request) { requireTv(auth,request); return pairings.disconnect(); }
    @PostMapping("/tv/provider/test")
    public ApiModels.PairingStatus test(@RequestHeader(value="Authorization", required=false) String auth, HttpServletRequest request) {
        requireTv(auth,request); limit(request,"provider-test",6,60); return pairings.testConnection();
    }
    @PostMapping("/tv/assistant/message")
    public ApiModels.ChatResponse chat(@RequestHeader(value="Authorization", required=false) String auth, @RequestBody ApiModels.ChatRequest body, HttpServletRequest request) {
        requireTv(auth,request); limit(request,"chat",20,60); return new ApiModels.ChatResponse(pairings.ask(body));
    }

    @PostMapping("/mobile/pairings/{id}/redeem")
    public ApiModels.RedeemResponse redeem(@PathVariable UUID id, @RequestBody ApiModels.RedeemRequest body, HttpServletRequest request) {
        limit(request,"redeem",8,60); return pairings.redeem(id, body == null ? null : body.token());
    }
    @PostMapping("/mobile/pairings/{id}/key")
    public ApiModels.PairingStatus submit(@PathVariable UUID id, @RequestHeader(value="Authorization", required=false) String auth,
                                         @RequestBody ApiModels.ApiKeyRequest body, HttpServletRequest request) {
        limit(request,"key-submit",5,300); return pairings.submitApiKey(id, bearer(auth), body == null ? null : body.apiKey());
    }
    @GetMapping("/mobile/pairings/{id}")
    public ApiModels.PairingStatus mobileStatus(@PathVariable UUID id, @RequestHeader(value="Authorization", required=false) String auth, HttpServletRequest request) {
        limit(request,"mobile-status",180,300); return pairings.mobileStatus(id,bearer(auth));
    }

    private void requireTv(String auth, HttpServletRequest request) {
        limit(request,"tv-api",120,60);
        if (!devices.isAuthorized(auth)) throw new ApiFailure(401,"This TV is not enrolled with the local backend.");
    }
    private String bearer(String auth) { if (auth == null || !auth.startsWith("Bearer ")) throw new ApiFailure(401,"Phone pairing session is unauthorized."); return auth.substring(7).trim(); }
    private void limit(HttpServletRequest request, String action, int max, int seconds) {
        String ip = request.getRemoteAddr();
        if (!limits.allow(action+":"+ip, max, Duration.ofSeconds(seconds))) throw new ApiFailure(429,"Too many attempts. Wait and try again.");
    }
}
