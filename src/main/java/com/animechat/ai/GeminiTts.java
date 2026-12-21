package com.animechat.ai;

import com.fasterxml.jackson.databind.JsonNode;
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
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns text into speech with the Gemini text-to-speech models. Returns a playable WAV file. */
@Component
public class GeminiTts {

    private static final Logger log = LoggerFactory.getLogger(GeminiTts.class);
    private static final Pattern RATE = Pattern.compile("rate=(\\d{4,6})");

    /** HTTP 400 from the API: usually "this request shape is not understood", so the next shape is tried. */
    private static final class BadShape extends RuntimeException {
        BadShape(String detail) { super(detail, null, false, false); }
    }

    private final RestClient http;
    private final String apiKey;
    private final String model;

    public GeminiTts(@Value("${app.gemini.api-key:}") String apiKey,
                     @Value("${app.gemini.base-url}") String baseUrl,
                     @Value("${app.voice.model:gemini-3.8-flash-tts}") String model) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null ? "" : model.trim();
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5_000);
        f.setReadTimeout(60_000);
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
    }

    public byte[] synthesize(String voice, String style, String text) {
        if (apiKey.isBlank() || model.isBlank()) {
            throw new GeminiException("Voice is not available right now.");
        }
        String st = style == null ? "" : style.trim();
        List<Map<String, Object>> shapes = new ArrayList<>();
        shapes.add(current(voice, st, text));                 // documented shape for the 3.x speech models
        if (!st.isEmpty()) shapes.add(current(voice, "", text));
        shapes.add(legacy(voice, st, text));                  // older speech models

        for (int i = 0; i < shapes.size(); i++) {
            try {
                return parse(post(shapes.get(i)));
            } catch (BadShape e) {
                log.warn("Speech request shape {} rejected: {}", i + 1, e.getMessage());
            }
        }
        throw new GeminiException("Could not create the voice reply. Please try again.");
    }

    // ---- request shapes ----

    private static Map<String, Object> current(String voice, String style, String text) {
        Map<String, Object> part = new LinkedHashMap<>();
        part.put("text", text);
        if (!style.isEmpty()) part.put("speech_metadata", Map.of("style", style));
        return body(List.of(part), Map.of("voiceConfig", Map.of("voice", voice)));
    }

    private static Map<String, Object> legacy(String voice, String style, String text) {
        String t = style.isEmpty() ? text : "Say in a " + style + " voice: " + text;
        return body(List.of(Map.of("text", t)),
                Map.of("voiceConfig", Map.of("prebuiltVoiceConfig", Map.of("voiceName", voice))));
    }

    private static Map<String, Object> body(List<Map<String, Object>> parts, Map<String, Object> speechConfig) {
        Map<String, Object> gen = new LinkedHashMap<>();
        gen.put("responseModalities", List.of("AUDIO"));
        gen.put("speechConfig", speechConfig);
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("contents", List.of(Map.of("role", "user", "parts", parts)));
        b.put("generationConfig", gen);
        return b;
    }

    // ---- transport ----

    private JsonNode post(Map<String, Object> body) {
        try {
            return http.post()
                    .uri("/models/{m}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        int s = res.getStatusCode().value();
                        String d = snippet(res);
                        if (s == 400) throw new BadShape(d);
                        throw fromStatus(s, d);
                    })
                    .body(JsonNode.class);
        } catch (BadShape | GeminiException e) {
            throw e;
        } catch (ResourceAccessException e) {
            log.warn("Speech request timed out or was unreachable: {}", e.getMessage());
            throw new GeminiException("The voice took too long to answer. Please try again.");
        } catch (RestClientException e) {
            log.error("Speech call failed", e);
            throw new GeminiException("Could not create the voice reply. Please try again.");
        }
    }

    private static GeminiException fromStatus(int status, String detail) {
        if (status == 429) {
            log.warn("Speech rate limit / quota hit (429): {}", detail);
            return new GeminiException("The voices are very busy right now. Please try again in a moment.", true);
        }
        if (status >= 500) {
            log.warn("Speech server error {}: {}", status, detail);
            return new GeminiException("The voice service is temporarily unavailable. Please try again shortly.", true);
        }
        log.error("Speech request rejected with {}: {}", status, detail);
        return new GeminiException("Could not create the voice reply. Please try again.");
    }

    private static String snippet(org.springframework.http.client.ClientHttpResponse res) {
        try {
            return new String(res.getBody().readNBytes(600), StandardCharsets.UTF_8).replaceAll("\\s+", " ");
        } catch (IOException e) {
            return "(unreadable)";
        }
    }

    // ---- response ----

    private static byte[] parse(JsonNode root) {
        if (root == null) throw new GeminiException("The voice reply came back empty. Please try again.");
        if (!root.path("promptFeedback").path("blockReason").asText("").isEmpty()) {
            throw new GeminiException("That line couldn't be turned into speech.");
        }
        for (JsonNode part : root.path("candidates").path(0).path("content").path("parts")) {
            JsonNode inline = part.has("inlineData") ? part.get("inlineData") : part.path("inline_data");
            String data = inline.path("data").asText("");
            if (data.isEmpty()) continue;
            String mime = inline.has("mimeType") ? inline.path("mimeType").asText("") : inline.path("mime_type").asText("");
            byte[] bytes = Base64.getDecoder().decode(data);
            return isWav(bytes) ? bytes : toWav(bytes, sampleRate(mime));
        }
        log.info("Speech response had no audio, finishReason={}",
                root.path("candidates").path(0).path("finishReason").asText(""));
        throw new GeminiException("The voice reply came back empty. Please try again.");
    }

    static int sampleRate(String mime) {
        Matcher m = RATE.matcher(mime == null ? "" : mime);
        return m.find() ? Integer.parseInt(m.group(1)) : 24_000;
    }

    static boolean isWav(byte[] b) {
        return b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F';
    }

    /** Wraps raw 16-bit mono PCM in a WAV header so every browser can play it. */
    static byte[] toWav(byte[] pcm, int rate) {
        ByteBuffer h = ByteBuffer.allocate(44 + pcm.length).order(ByteOrder.LITTLE_ENDIAN);
        h.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + pcm.length)
                .put("WAVE".getBytes(StandardCharsets.US_ASCII))
                .put("fmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16)
                .putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2)
                .putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(pcm.length).put(pcm);
        return h.array();
    }
}
