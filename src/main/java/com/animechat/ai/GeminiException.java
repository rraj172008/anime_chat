package com.animechat.ai;

import com.animechat.exception.ApiException;
import org.springframework.http.HttpStatus;

public class GeminiException extends ApiException {
    private final boolean retryable;

    public GeminiException(String userMessage) { this(userMessage, false); }

    public GeminiException(String userMessage, boolean retryable) {
        super(HttpStatus.SERVICE_UNAVAILABLE, userMessage);
        this.retryable = retryable;
    }

    public boolean isRetryable() { return retryable; }
}