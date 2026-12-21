package com.animechat.service;

import com.animechat.ai.GeminiTts;
import com.animechat.ai.VoiceCatalog;
import com.animechat.entity.AnimeCharacter;
import com.animechat.entity.Conversation;
import com.animechat.entity.Message;
import com.animechat.entity.MessageRole;
import com.animechat.exception.ApiException;
import com.animechat.exception.RateLimitException;
import com.animechat.ratelimit.RateLimiter;
import com.animechat.repository.ConversationRepository;
import com.animechat.repository.MessageRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Reads a character's reply aloud in that character's voice. */
@Service
public class VoiceService {

    private static final int MAX_CHARS = 900;
    private static final int CACHE_ENTRIES = 12;
    private static final String PREVIEW_TEXT = "Hello, it's nice to meet you. I'm glad you came to talk with me.";

    private final MessageRepository messages;
    private final ConversationRepository conversations;
    private final GeminiTts tts;
    private final RateLimiter limiter;
    private final int perMinute;
    private final int perDay;

    /** Small in-memory cache so replaying a message does not cost another speech request. */
    private final Map<String, byte[]> cache = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<String, byte[]> e) {
                    return size() > CACHE_ENTRIES;
                }
            });

    public VoiceService(MessageRepository messages, ConversationRepository conversations, GeminiTts tts,
                        RateLimiter limiter,
                        @Value("${app.limits.voice-per-minute:8}") int perMinute,
                        @Value("${app.limits.voice-per-day:150}") int perDay) {
        this.messages = messages;
        this.conversations = conversations;
        this.tts = tts;
        this.limiter = limiter;
        this.perMinute = perMinute;
        this.perDay = perDay;
    }

    public byte[] speakMessage(Long userId, Long messageId) {
        Message m = messages.findById(messageId).orElseThrow(VoiceService::notFound);
        Conversation c = conversations.findOwned(m.getConversationId(), userId).orElseThrow(VoiceService::notFound);
        if (m.getRole() != MessageRole.CHARACTER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only a character's messages can be read aloud");
        }
        AnimeCharacter ch = c.getCharacter();
        if (!ch.hasVoice()) throw new ApiException(HttpStatus.BAD_REQUEST, "This character does not have a voice yet");

        String text = speakable(m.getContent());
        if (text.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "There is nothing to read aloud in this message");

        String key = messageId + "|" + ch.getVoiceName() + "|" + Objects.hashCode(ch.getVoiceStyle());
        byte[] hit = cache.get(key);
        if (hit != null) return hit;

        limit(userId);
        byte[] wav = tts.synthesize(ch.getVoiceName(), ch.getVoiceStyle(), text);
        cache.put(key, wav);
        return wav;
    }

    /** Admin only: a short sample so a voice can be chosen by ear. */
    public byte[] preview(Long adminId, String voice, String style) {
        if (!VoiceCatalog.isValid(voice)) throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown voice");
        RateLimiter.Result r = limiter.tryAcquire("voice-preview:" + adminId, 10, Duration.ofMinutes(1));
        if (!r.allowed()) throw new RateLimitException("Please wait a few seconds before another preview.", r.retryAfterSeconds());
        String s = style == null ? "" : style.replaceAll("\\s+", " ").trim();
        if (s.length() > 200) s = s.substring(0, 200);
        return tts.synthesize(voice, s, PREVIEW_TEXT);
    }

    private void limit(Long userId) {
        RateLimiter.Result r = limiter.tryAcquire("voice:" + userId, perMinute, Duration.ofMinutes(1));
        if (!r.allowed()) {
            throw new RateLimitException("You are playing voices too quickly. Please wait a few seconds.", r.retryAfterSeconds());
        }
        r = limiter.tryAcquire("voice-day:" + userId, perDay, Duration.ofHours(24));
        if (!r.allowed()) {
            throw new RateLimitException("You have reached the daily voice limit. It frees up gradually over the next 24 hours.", 600);
        }
    }

    /** Removes *actions*, markdown marks and emoji, which should not be spoken, and caps the length. */
    static String speakable(String raw) {
        if (raw == null) return "";
        String s = raw.replaceAll("(?s)\\*[^*]{0,200}\\*", " ")
                .replaceAll("[*_`#>~]+", " ")
                .replaceAll("[\\p{So}\\p{Cs}\\uFE0F\\u200D]", "")
                .replaceAll("\\s+", " ")
                .replaceAll(" ([.,!?;:])", "$1")
                .trim();
        if (s.length() <= MAX_CHARS) return s;
        String cut = s.substring(0, MAX_CHARS);
        int end = Math.max(cut.lastIndexOf(". "), Math.max(cut.lastIndexOf("! "), cut.lastIndexOf("? ")));
        return end > MAX_CHARS / 2 ? cut.substring(0, end + 1) : cut;
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "Message not found");
    }
}
