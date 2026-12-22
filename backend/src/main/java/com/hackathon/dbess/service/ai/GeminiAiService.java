package com.hackathon.dbess.service.ai;

import com.hackathon.dbess.model.enums.Audience;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component("geminiAiService")
@Primary
@ConditionalOnProperty(name = "t10.ai.provider", havingValue = "gemini")
public class GeminiAiService implements AiSummaryService {

    private static final Logger log = LoggerFactory.getLogger(GeminiAiService.class);

    private final String apiKey;
    private final String model;
    private final boolean webSearch;
    private final RestClient http;

    public GeminiAiService(
            org.springframework.core.env.Environment env) {
        this.apiKey = env.getProperty("t10.ai.gemini.api-key", "");
        this.model = env.getProperty("t10.ai.gemini.model", "gemini-1.5-flash");
        this.webSearch = env.getProperty("t10.ai.gemini.web-search", Boolean.class, Boolean.TRUE);
        this.http = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta").build();
    }

    private List<Map<String, Object>> searchTools() {

    if(!webSearch) {
        return List.of();
    }
    boolean legacy = model != null && model.startsWith("gemini-1.5");
    String toolName = legacy ? "google_search_retrieval" : "google_search";
        return List.of(Map.of(toolName, Map.of()));
}

@Override
public String generateSummary(Audience audience, String contextPrompt) {
    if (apiKey == null || apiKey.isBlank()) {
        log.warn("Gemini selected but no API key configured; returning context prompt.");
        return contextPrompt;
    }
    try {
        String system = audience == Audience.OPS
                ? "You are an Operations settlement-risk analyst. Be concise, factual, action-oriented."
                : "You are a Relationship Manager's copilot. Be warm, strategic, opportunity-focused.";
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", system))));
        body.put("contents", List.of(Map.of("parts", List.of(Map.of("text", contextPrompt)))));
        List<Map<String, Object>> tools = searchTools();
        if (!tools.isEmpty()) {
            body.put("tools", tools);
        }

        Map<?, ?> response = http.post()
                .uri("/models/{model}:generateContent?key={key}", model, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
             .retrieve()
                .body(Map.class);
        return extractText(response, contextPrompt);
    } catch (Exception e) {
        log.warn("Gemini call failed ({}); falling back to context prompt.", e.getMessage());
        return contextPrompt;
    }
}

    @Override
    public String generate(String systemInstruction, String userPrompt, String deterministicFallback) {
        if (!live()) {
            log.warn("Gemini selected but no API key configured; returning deterministic fallback.");
            return deterministicFallback;
        }
        try {
            Map<String, Object> body = new java.util.HashMap<>();
            body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
            body.put("contents", List.of(Map.of("parts", List.of(Map.of("text", userPrompt)))));
            List<Map<String, Object>> tools = searchTools();
            if (!tools.isEmpty()) {
                body.put("tools", tools);
            }

            Map<?, ?> response = http.post()
                    .uri("/models/{model}:generateContent?key={key}", model, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            return extractText(response, deterministicFallback);
        } catch (Exception e) {
            log.warn("Gemini chat call failed ({}); falling back to deterministic answer.", e.getMessage());
            return deterministicFallback;
        }
    }

    @Override
    public boolean live() {
        return apiKey != null && !apiKey.isBlank();
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<?, ?> response, String fallback) {
        try {
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
            Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            Object text = parts.get(0).get("text");
            return text != null ? text.toString() : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    @Override
    public String provider() {
        return "GEMINI (" + model + (webSearch ? " + Google Search" : "") + ")";
    }
}
