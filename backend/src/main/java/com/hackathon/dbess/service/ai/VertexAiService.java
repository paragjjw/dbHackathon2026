package com.hackathon.dbess.service.ai;

import com.google.auth.oauth2.GoogleCredentials;
import com.hackathon.dbess.model.enums.Audience;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.apache.commons.lang3.StringUtils.firstNonBlank;

@Component("vertexAiService")
@Primary
@ConditionalOnProperty(name = "t10.ai.provider", havingValue = "vertex")
public class VertexAiService implements AiSummaryService {

    private static final Logger log = LoggerFactory.getLogger(VerifyError.class);
    private static final String CLOUD_PLATFORM_SCOPE = "https://www.googleapis.com/auth/cloud-platform";
    private final String projectId;
    private final String location;
    private final String model;
    private final boolean webSearch;
    private final RestClient http;
    private final GoogleCredentials credentials;

    public VertexAiService(Environment env) {
        this.projectId = firstNonBlank(env.getProperty("t10.ai.vertex.project-id"), env.getProperty("GOOGLE_CLOUD_PROJECT"),
                System.getenv("GOOGLE_CLOUD_PROJECT"));
        this.location = firstNonBlank(env.getProperty("t10.ai.vertex.location"), env.getProperty("GOOGLE_CLOUD_LOCATION"), "asia-south2");
        this.model =env.getProperty("t10.ai.vertex.model", "gemini-2.5-flash");
        this.webSearch = env.getProperty("t10.ai.vertex.web-search", Boolean.class, Boolean.TRUE);
        String baseUrl = "https://" + this.location + "-aiplatform.googleapis.com/v1";
        this.http = RestClient.builder().baseUrl(baseUrl).build();
        GoogleCredentials creds = null;
    try {
        creds = GoogleCredentials.getApplicationDefault().createScoped(CLOUD_PLATFORM_SCOPE);
    } catch (Exception e) {
        log.warn("Vertex AI selected but Application Default Credentials are unavailable ({}). "
                         + "Run 'gcloud auth application-default login' locally, or attach a runtime "
                         + "service account on Cloud Run. Falling back to deterministic answers.", e.getMessage());
        }
        this.credentials = creds;

        if (this.credentials != null && (this.projectId == null || this.projectId.isBlank())) {
        log.warn("Vertex AI project id is not set. Configure GOOGLE_CLOUD_PROJECT or t10.ai.vertex.project-id.");
        }
    }

    // ------------------------------------------------------------------ auth

    /** Fetches a fresh OAuth2 access token from the ADC credentials. */
    private String accessToken() throws Exception {
        credentials.refreshIfExpired();
        return credentials.getAccessToken().getTokenValue();
    }

    /**
     * Google Search grounding tool for Vertex AI (camelCase field names).
     * Gemini 2.x uses {@code googleSearch}; the legacy 1.5 family uses
     * {@code googleSearchRetrieval}. Empty when web search is disabled.
     */
    private List<Map<String, Object>> searchTools() {
        if (!webSearch) {
            return List.of();
        }
        boolean legacy = model != null && model.startsWith("gemini-1.5");
        String toolName = legacy ? "googleSearchRetrieval" : "googleSearch";
        return List.of(Map.of(toolName, Map.of()));
    }

    // ------------------------------------------------------------------ generation

    @Override
    public String generateSummary(Audience audience, String contextPrompt) {
        if (!live()) {
            log.warn("Vertex AI selected but not configured; returning context prompt.");
            return contextPrompt;
        }
        String system = audience == Audience.OPS
                ? "You are an Operations settlement-risk analyst. Be concise, factual, action-oriented."
                : "You are a Relationship Manager's copilot. Be warm, strategic, opportunity-focused.";
        return call(system, contextPrompt, contextPrompt);
    }

    @Override
    public String generate(String systemInstruction, String userPrompt, String deterministicFallback) {
        if (!live()) {
            log.warn("Vertex AI selected but not configured; returning deterministic fallback.");
            return deterministicFallback;
        }
        return call(systemInstruction, userPrompt, deterministicFallback);
    }

    private String call(String systemInstruction, String userPrompt, String fallback) {
        try {
            Map<String, Object> body = new java.util.HashMap<>();
            body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
            body.put("contents", List.of(Map.of("role", "user",
                    "parts", List.of(Map.of("text", userPrompt)))));
            List<Map<String, Object>> tools = searchTools();
            if (!tools.isEmpty()) {
                body.put("tools", tools);
            }

            Map<?, ?> response = http.post()
                    .uri("/projects/{project}/locations/{location}/publishers/google/models/{model}:generateContent",
                            projectId, location, model)
                    .header("Authorization", "Bearer " + accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                            .body(body)
                            .retrieve()
                            .body(Map.class);
            return extractText(response, fallback);
        } catch (Exception e) {
            log.warn("Vertex AI call failed ({}); falling back to deterministic answer.", e.getMessage());
            return fallback;
        }
    }

    @Override
    public boolean live() {
        return credentials != null && projectId != null && !projectId.isBlank();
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
        return "VERTEX AI (" + model + " @ " + location + (webSearch ? " + Google Search" : "") + ")";
    }

    private static String firstNonBlank(String... values) {
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.isBlank()) {
                    return v;
                }
            }
        }
        return null;
    }
}


