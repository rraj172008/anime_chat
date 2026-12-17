package com.animechat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sends email through Brevo's HTTPS API. (Render's free plan blocks SMTP ports, so plain SMTP would not work there.)
 * Without BREVO_API_KEY and MAIL_FROM_EMAIL nothing is sent and the link is written to the log (local testing).
 * Sending happens on a background thread so the request returns at the same speed whether or not the account exists.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String ENDPOINT = "https://api.brevo.com/v3/smtp/email";

    private final ObjectMapper mapper;
    private final String apiKey;
    private final String fromEmail;
    private final String fromName;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ExecutorService pool = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "mail-sender");
        t.setDaemon(true);
        return t;
    });

    public EmailService(ObjectMapper mapper,
                        @Value("${app.mail.brevo-api-key:}") String apiKey,
                        @Value("${app.mail.from-email:}") String fromEmail,
                        @Value("${app.mail.from-name:Anime Chat}") String fromName) {
        this.mapper = mapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.fromEmail = fromEmail == null ? "" : fromEmail.trim();
        this.fromName = fromName;
    }

    public void sendPasswordReset(String to, String username, String link) {
        if (apiKey.isEmpty() || fromEmail.isEmpty()) {
            log.warn("Email is not configured (BREVO_API_KEY / MAIL_FROM_EMAIL). DEV ONLY - reset link for {}: {}", to, link);
            return;
        }
        String html = "<div style=\"font-family:Arial,sans-serif;font-size:15px;color:#222\">"
                + "<p>Hi " + escape(username) + ",</p>"
                + "<p>We got a request to reset your Anime Chat password. This link works for 30 minutes:</p>"
                + "<p><a href=\"" + escape(link) + "\">Choose a new password</a></p>"
                + "<p>If you did not ask for this, you can ignore this email. Your password stays the same.</p>"
                + "</div>";
        pool.execute(() -> deliver(to, "Reset your Anime Chat password", html));
    }

    private void deliver(String to, String subject, String html) {
        try {
            String body = mapper.writeValueAsString(Map.of(
                    "sender", Map.of("name", fromName, "email", fromEmail),
                    "to", List.of(Map.of("email", to)),
                    "subject", subject,
                    "htmlContent", html));
            HttpRequest req = HttpRequest.newBuilder(URI.create(ENDPOINT))
                    .timeout(Duration.ofSeconds(15))
                    .header("api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 300) {
                String text = res.body() == null ? "" : res.body();
                log.error("Email provider rejected the message (HTTP {}): {}", res.statusCode(),
                        text.length() > 300 ? text.substring(0, 300) : text);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Could not send email", e);
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    @PreDestroy
    void shutdown() { pool.shutdown(); }
}
