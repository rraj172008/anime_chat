package com.animechat.service;

import com.animechat.entity.PasswordResetToken;
import com.animechat.entity.User;
import com.animechat.exception.ApiException;
import com.animechat.ratelimit.RateLimiter;
import com.animechat.repository.PasswordResetTokenRepository;
import com.animechat.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/** "Forgot password" by email link. Links are random, single use, expire after 30 minutes, and are stored hashed. */
@Service
public class PasswordRecoveryService {

    static final Duration TOKEN_TTL = Duration.ofMinutes(30);

    private final SecureRandom random = new SecureRandom();
    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final EmailService mail;
    private final RateLimiter limiter;
    private final String baseUrl;

    public PasswordRecoveryService(UserRepository users, PasswordResetTokenRepository tokens,
                                   PasswordEncoder encoder, EmailService mail, RateLimiter limiter,
                                   @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.users = users;
        this.tokens = tokens;
        this.encoder = encoder;
        this.mail = mail;
        this.limiter = limiter;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * Always returns normally, whether or not the email belongs to an account, so the endpoint cannot be used to
     * find out who is registered. The link uses the configured base URL, never the Host header of the request.
     */
    @Transactional
    public void request(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);

        RateLimiter.Result r = limiter.tryAcquire("reset-email:" + email, 3, Duration.ofHours(1));
        if (!r.allowed()) return;

        tokens.deleteExpired(Instant.now());

        users.findByEmail(email).ifPresent(u -> {
            tokens.deleteAllForUser(u.getId());
            String raw = newToken();
            tokens.save(new PasswordResetToken(u.getId(), sha256(raw), Instant.now().plus(TOKEN_TTL)));
            // The token sits in the URL fragment, so it is never sent to a server or written to access logs.
            mail.sendPasswordReset(u.getEmail(), u.getUsername(), baseUrl + "/reset-password.html#token=" + raw);
        });
    }

    @Transactional
    public void reset(String rawToken, String newPassword) {
        Instant now = Instant.now();
        PasswordResetToken t = tokens.findByTokenHash(sha256(rawToken.trim()))
                .filter(x -> x.getExpiresAt().isAfter(now))
                .orElseThrow(PasswordRecoveryService::invalid);
        User u = users.findById(t.getUserId()).orElseThrow(PasswordRecoveryService::invalid);

        u.setPasswordHash(encoder.encode(newPassword));
        users.saveAndFlush(u);
        tokens.deleteAllForUser(u.getId());            // single use, and any other pending links die too
    }

    // ---- helpers ----

    private String newToken() {
        byte[] b = new byte[32];
        random.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String sha256(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST,
                "This reset link is invalid or has expired. Please request a new one.");
    }
}
