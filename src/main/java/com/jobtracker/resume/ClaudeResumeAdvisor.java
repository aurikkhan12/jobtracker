package com.jobtracker.resume;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Phase 5 (optional) - calls the Claude API for smarter, written-out resume suggestions.
 *
 * This is a deliberately self-contained example of integrating a third-party HTTP API: it uses
 * the JDK's built-in {@link HttpClient}, with no extra SDK dependency. It only does anything when
 * an API key is configured (claude.api-key / CLAUDE_API_KEY); otherwise the app falls back to the
 * plain keyword matcher. Any failure is logged and returns null rather than breaking the request,
 * so the core feature never depends on the network.
 */
@Service
public class ClaudeResumeAdvisor {

    private static final Logger log = LoggerFactory.getLogger(ClaudeResumeAdvisor.class);
    private static final String ENDPOINT = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final String apiKey;
    private final String model;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ClaudeResumeAdvisor(@Value("${claude.api-key:}") String apiKey,
                               @Value("${claude.model:claude-haiku-4-5-20251001}") String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    /** True only when an API key is present, so callers can decide whether to offer AI suggestions. */
    public boolean isEnabled() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * Asks Claude how to address the missing keywords. Returns null if AI is disabled or the call
     * fails for any reason - the caller treats null as "no AI suggestions available".
     */
    public String suggest(String jobDescription, List<String> missingKeywords) {
        if (!isEnabled()) {
            return null;
        }
        try {
            Map<String, Object> payload = Map.of(
                    "model", model,
                    "max_tokens", 700,
                    "messages", List.of(Map.of(
                            "role", "user",
                            "content", buildPrompt(jobDescription, missingKeywords))));
            String requestBody = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(30))
                    .header("content-type", "application/json")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", ANTHROPIC_VERSION)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Claude API returned HTTP {}: {}", response.statusCode(), response.body());
                return null;
            }

            // The Messages API responds with {"content":[{"type":"text","text":"..."}], ...}.
            // Guard against an unexpected shape (e.g. a non-text first block) rather than
            // silently returning an empty string.
            JsonNode content = objectMapper.readTree(response.body()).path("content");
            if (content.isArray() && !content.isEmpty()) {
                JsonNode firstBlock = content.get(0);
                if ("text".equals(firstBlock.path("type").asText())) {
                    String text = firstBlock.path("text").asText("");
                    if (!text.isBlank()) {
                        return text;
                    }
                }
            }
            return null;
        } catch (Exception e) {
            log.warn("Claude suggestion failed: {}", e.getMessage());
            return null;
        }
    }

    private String buildPrompt(String jobDescription, List<String> missingKeywords) {
        return """
                You are helping someone tailor their resume to a specific job posting.
                Below is the job description, followed by keywords that appear in the posting but
                NOT in their current resume.

                For each missing keyword that genuinely matters for this role, suggest a concise,
                honest resume bullet or phrasing they could add IF they actually have that
                experience. Group trivial or irrelevant keywords together and say they can be
                ignored. Be specific and practical; do not invent experience for them.

                === JOB DESCRIPTION ===
                %s

                === MISSING KEYWORDS ===
                %s
                """.formatted(jobDescription, String.join(", ", missingKeywords));
    }
}
