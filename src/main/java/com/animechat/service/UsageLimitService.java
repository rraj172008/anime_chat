package com.animechat.service;

import com.animechat.entity.MessageRole;
import com.animechat.exception.RateLimitException;
import com.animechat.ratelimit.RateLimiter;
import com.animechat.repository.MessageRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class UsageLimitService {

    private final RateLimiter limiter;
    private final MessageRepository messages;
    private final int chatPerMinute;
    private final int chatPerDay;
    private final int conversationsPerHour;

    public UsageLimitService(RateLimiter limiter, MessageRepository messages,
                             @Value("${app.limits.chat-per-minute:15}") int chatPerMinute,
                             @Value("${app.limits.chat-per-day:200}") int chatPerDay,
                             @Value("${app.limits.conversations-per-hour:30}") int conversationsPerHour) {
        this.limiter = limiter;
        this.messages = messages;
        this.chatPerMinute = chatPerMinute;
        this.chatPerDay = chatPerDay;
        this.conversationsPerHour = conversationsPerHour;
    }

    /** Call BEFORE saving the user's message. Throws RateLimitException (429) when over a limit. */
    public void checkChat(Long userId) {
        RateLimiter.Result r = limiter.tryAcquire("chat:" + userId, chatPerMinute, Duration.ofMinutes(1));
        if (!r.allowed()) {
            throw new RateLimitException("You are sending messages too quickly. Please wait a few seconds.",
                    r.retryAfterSeconds());
        }
        long used = messages.countUserMessagesSince(userId, MessageRole.USER, Instant.now().minus(Duration.ofHours(24)));
        if (used >= chatPerDay) {
            throw new RateLimitException(
                    "You have reached the daily message limit. It frees up gradually over the next 24 hours.", 600);
        }
    }

    public void checkCreateConversation(Long userId) {
        RateLimiter.Result r = limiter.tryAcquire("conv:" + userId, conversationsPerHour, Duration.ofHours(1));
        if (!r.allowed()) {
            throw new RateLimitException("You are starting chats too quickly. Please try again later.",
                    r.retryAfterSeconds());
        }
    }
}