package com.animechat.ratelimit;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** In-memory sliding-window limiter. State is per application instance and resets on restart. */
@Component
public class RateLimiter {

    public record Result(boolean allowed, long retryAfterSeconds) {}

    private static final Result OK = new Result(true, 0);

    private static final class Window {
        final ArrayDeque<Long> hits = new ArrayDeque<>();
        long windowMs;
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong calls = new AtomicLong();

    private static long nowMs() { return System.nanoTime() / 1_000_000L; }

    /** Records an attempt for the key if fewer than `limit` happened within `window`. */
    public Result tryAcquire(String key, int limit, Duration window) {
        long now = nowMs();
        long windowMs = window.toMillis();
        Window w = windows.computeIfAbsent(key, k -> new Window());

        Result result = OK;
        synchronized (w) {
            w.windowMs = windowMs;
            long cutoff = now - windowMs;
            while (!w.hits.isEmpty() && w.hits.peekFirst() <= cutoff) w.hits.pollFirst();
            if (w.hits.size() >= limit) {
                long retryMs = w.hits.peekFirst() + windowMs - now;
                result = new Result(false, Math.max(1, (retryMs + 999) / 1000));
            } else {
                w.hits.addLast(now);
            }
        }

        if (calls.incrementAndGet() % 500 == 0) purge(now);
        return result;
    }

    private void purge(long now) {
        windows.forEach((key, w) -> {
            synchronized (w) {
                long cutoff = now - w.windowMs;
                while (!w.hits.isEmpty() && w.hits.peekFirst() <= cutoff) w.hits.pollFirst();
                if (w.hits.isEmpty()) windows.remove(key, w);
            }
        });
    }
}