
package com.animechat.ai;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class GeminiClient {

    private static final Logger log =
            LoggerFactory.getLogger(GeminiClient.class);

    private static final int MAX_REPLY_CHARS = 8000;

    private static final String GENERIC =
            "The character can't answer right now. Please try again in a moment.";

    /** One turn of conversation. */
    public record Turn(boolean fromUser, String text) {}

    private final RestClient http;
    private final String apiKey;
    private final String model;

    public GeminiClient(
            @Value("${app.gemini.api-key:}") String apiKey,
            @Value("${app.gemini.model}") String model,
            @Value("${app.gemini.base-url}") String baseUrl) {

        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model.trim();

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(45_000);

        this.http = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @PostConstruct
    void check() {
        if (apiKey.isBlank()) {
            log.warn("Gemini API key is missing.");
        }

        if (model.isBlank()) {
            log.warn("Gemini model is not configured.");
        }
    }

    /** Returns the model's text reply. */
    public String generate(
            String systemInstruction,
            List<Turn> turns) {

        return call(
                model,
                systemInstruction,
                turns,
                Map.of(
                        "temperature", 0.9,
                        "maxOutputTokens", 2048
                )
        );
    }

    /** Low-temperature single-turn call used for memory extraction. */
    public String generateJson(
            String modelOverride,
            String systemInstruction,
            String userText,
            boolean jsonMode) {

        Map<String, Object> cfg = new LinkedHashMap<>();

        cfg.put("temperature", 0.1);
        cfg.put("maxOutputTokens", 2048);

        if (jsonMode) {
            cfg.put("responseMimeType", "application/json");
        }

        String m = (modelOverride == null || modelOverride.isBlank())
                ? model
                : modelOverride.trim();

        return call(
                m,
                systemInstruction,
                List.of(new Turn(true, userText)),
                cfg
        );
    }

        private String call(String useModel, String systemInstruction, List<Turn> turns,
                        Map<String, Object> generationConfig) {
        for (int attempt = 1; ; attempt++) {
            try {
                return callOnce(useModel, systemInstruction, turns, generationConfig);
            } catch (GeminiException e) {
                if (!e.isRetryable() || attempt >= 3) throw e;
                try {
                    Thread.sleep(1200L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }
    private String callOnce(
            String useModel,
            String systemInstruction,
            List<Turn> turns,
            Map<String, Object> generationConfig) {

        if (apiKey.isBlank()) {
            throw new GeminiException(
                    "The AI service is not configured yet."
            );
        }

        List<Map<String, Object>> contents = new ArrayList<>();

        for (Turn t : turns) {
            contents.add(
                    Map.of(
                            "role", t.fromUser() ? "user" : "model",
                            "parts", List.of(
                                    Map.of("text", t.text())
                            )
                    )
            );
        }

        Map<String, Object> body = new LinkedHashMap<>();

        body.put(
                "systemInstruction",
                Map.of(
                        "parts",
                        List.of(Map.of("text", systemInstruction))
                )
        );

        body.put("contents", contents);
        body.put("generationConfig", generationConfig);

        JsonNode root;

        try {
            root = http.post()
                    .uri("/models/{m}:generateContent", useModel)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::isError,
                            (req, res) -> {
                                throw fromStatus(
                                        res.getStatusCode().value(),
                                        snippet(res.getBody())
                                );
                            }
                    )
                    .body(JsonNode.class);

        } catch (GeminiException e) {
            throw e;

        } catch (ResourceAccessException e) {

            log.warn(
                    "Gemini request timed out or was unreachable: {}",
                    e.getMessage()
            );

            throw new GeminiException(
                    "The character took too long to answer. Please try again."
            );

        } catch (RestClientException e) {

            log.error("Gemini call failed", e);

            throw new GeminiException(GENERIC);
        }

        return extractText(root);
    }

    // ---- Internals ----

    private static GeminiException fromStatus(
            int status,
            String detail) {

        if (status == 429) {

            log.warn(
                    "Gemini rate limit / quota hit (429): {}",
                    detail
            );

            return new GeminiException(
                    "The characters are very busy right now. Please try again in a moment.", true
            );
        }

        if (status >= 500) {

            log.warn(
                    "Gemini server error {}: {}",
                    status,
                    detail
            );

            return new GeminiException(
                    "The AI service is temporarily unavailable. Please try again shortly.",true
            );
        }

        log.error(
                "Gemini rejected the request with {}: {}",
                status,
                detail
        );

        return new GeminiException(GENERIC);
    }

    private static String extractText(JsonNode root) {

        if (root == null) {
            throw new GeminiException(GENERIC);
        }

        String blockReason = root
                .path("promptFeedback")
                .path("blockReason")
                .asText("");

        if (!blockReason.isEmpty()) {

            log.info(
                    "Gemini blocked a prompt: {}",
                    blockReason
            );

            throw new GeminiException(
                    "That message couldn't be processed. Try saying it a different way."
            );
        }

        JsonNode candidate = root.path("candidates").path(0);

        if (candidate.isMissingNode()) {
            throw new GeminiException(GENERIC);
        }

        StringBuilder text = new StringBuilder();

        for (JsonNode part :
                candidate.path("content").path("parts")) {

            if (part.path("thought").asBoolean(false)) {
                continue;
            }

            text.append(part.path("text").asText(""));
        }

        String reply = text.toString().trim();

        if (reply.isEmpty()) {

            String finish = candidate
                    .path("finishReason")
                    .asText("");

            log.info(
                    "Gemini returned no text, finishReason={}",
                    finish
            );

            if (finish.equals("MAX_TOKENS")) {
                throw new GeminiException(
                        "The reply got cut off. Please try again."
                );
            }

            throw new GeminiException(
                    "The character couldn't respond to that. Try saying it a different way."
            );
        }

        return reply.length() > MAX_REPLY_CHARS
                ? reply.substring(0, MAX_REPLY_CHARS)
                : reply;
    }

    private static String snippet(
            java.io.InputStream in) {

        try {
            String s = new String(
                    in.readNBytes(500),
                    StandardCharsets.UTF_8
            );

            return s.replaceAll("\\s+", " ");

        } catch (IOException e) {
            return "(unreadable)";
        }
    }
}
