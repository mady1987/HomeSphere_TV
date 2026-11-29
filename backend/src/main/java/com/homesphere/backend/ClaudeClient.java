package com.homesphere.backend;

import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Component
public class ClaudeClient {
    private static final String SYSTEM_PROMPT = "You are HomeSphere, a warm, family-friendly assistant for a TV. " +
            "Keep answers clear, age-appropriate, and concise. Use short paragraphs or lists. Do not claim to " +
            "generate images. Do not request passwords or sensitive personal information.";

    private final String endpoint;
    private final String apiVersion;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();

    public ClaudeClient(@Value("${homesphere.claude.endpoint}") String endpoint,
                        @Value("${homesphere.claude.api-version}") String apiVersion,
                        @Value("${homesphere.claude.model}") String model) {
        this.endpoint = endpoint;
        this.apiVersion = apiVersion;
        this.model = model;
    }

    public boolean validateKey(String apiKey) {
        JSONObject body = baseRequest(1);
        body.put("messages", new JSONArray().put(new JSONObject()
                .put("role", "user")
                .put("content", "Reply with OK.")));
        HttpResponse<String> response = send(apiKey, body);
        if (response.statusCode() == 200) return true;
        if (response.statusCode() == 400 || response.statusCode() == 401 || response.statusCode() == 403) return false;
        throw new ApiFailure(502, "Claude could not validate the key right now. Try again shortly.");
    }

    public String ask(String apiKey, String question, List<ApiModels.ChatMessage> history) {
        JSONObject body = baseRequest(2048);
        JSONArray messages = new JSONArray();
        if (history != null) {
            history.stream().skip(Math.max(0, history.size() - 10L)).forEach(message -> {
                if (message == null || message.content() == null) return;
                String role = "assistant".equals(message.role()) ? "assistant" : "user";
                String content = trimLength(message.content(), 4000);
                if (!content.isBlank()) messages.put(new JSONObject().put("role", role).put("content", content));
            });
        }
        messages.put(new JSONObject().put("role", "user").put("content", trimLength(question, 4000)));
        body.put("messages", messages);
        HttpResponse<String> response = send(apiKey, body);
        if (response.statusCode() != 200) throw new ApiFailure(502, "Claude assistant request failed. Check the connection and provider settings.");
        try {
            JSONArray content = new JSONObject(response.body()).getJSONArray("content");
            StringBuilder answer = new StringBuilder();
            for (int i = 0; i < content.length(); i++) {
                JSONObject block = content.optJSONObject(i);
                if (block != null && "text".equals(block.optString("type"))) answer.append(block.optString("text"));
            }
            if (answer.isEmpty()) throw new ApiFailure(502, "Claude returned an empty answer.");
            return answer.toString();
        } catch (ApiFailure e) {
            throw e;
        } catch (Exception e) {
            throw new ApiFailure(502, "Claude returned an unreadable response.");
        }
    }

    private JSONObject baseRequest(int maxTokens) {
        return new JSONObject()
                .put("model", model)
                .put("max_tokens", maxTokens)
                .put("system", SYSTEM_PROMPT);
    }

    private HttpResponse<String> send(String apiKey, JSONObject body) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(75))
                    .header("Content-Type", "application/json")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", apiVersion)
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw new ApiFailure(502, "Could not reach Claude. Check the backend internet connection.");
        }
    }

    private static String trimLength(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max);
    }
}
