package com.animechat.service;

import com.animechat.dto.StoryDtos.ImageView;
import com.animechat.entity.StoryAsset;
import com.animechat.repository.StoryAssetRepository;
import com.animechat.story.StoryDef;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.*;

/**
 * Pictures for Story Mode.
 * 1. An image an admin uploaded always wins.
 * 2. Otherwise a picture is painted automatically the first time any player reaches the story, stored in Cloudinary,
 *    and reused for everyone from then on (one AI call per picture, ever).
 * 3. Until that is ready, or when no key is set, the artwork built into the site is shown. Players never see a gap.
 *
 * Uses Cloudflare Workers AI (free daily allowance). Set CF_ACCOUNT_ID and CF_API_TOKEN to switch it on.
 */
@Service
public class SceneArtService {

    private static final Logger log = LoggerFactory.getLogger(SceneArtService.class);
    public static final String FOLDER = "anime_chat/stories";
    public static final String AUTO = "Painted automatically";
    private static final String STYLE = ". Painterly anime background painting, cinematic lighting, rich colour, high detail, "
            + "wide establishing shot, original design, people only as small distant silhouettes seen from behind, "
            + "no recognisable characters, no text, no logo, no watermark, no blood";

    private final StoryAssetRepository assets;
    private final ImageService images;
    private final RestClient http;
    private final String account, token, model;
    private final boolean storage;
    private final int perDay;

    private final Set<String> queued = ConcurrentHashMap.newKeySet();
    private final ExecutorService worker = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(200),
            r -> { Thread t = new Thread(r, "scene-art"); t.setDaemon(true); return t; });
    private volatile long pausedUntil = 0;
    private volatile String lastProblem = null;
    private LocalDate day = LocalDate.now(ZoneOffset.UTC);
    private int madeToday = 0;

    public SceneArtService(StoryAssetRepository assets, ImageService images,
                           @Value("${CF_ACCOUNT_ID:}") String account, @Value("${CF_API_TOKEN:}") String token,
                           @Value("${CF_IMAGE_MODEL:@cf/black-forest-labs/flux-1-schnell}") String model,
                           @Value("${CF_BASE_URL:https://api.cloudflare.com/client/v4}") String baseUrl,
                           @Value("${cloudinary.cloud-name:}") String cloudName,
                           @Value("${STORY_IMAGES_PER_DAY:120}") int perDay) {
        this.assets = assets; this.images = images;
        this.account = account.trim(); this.token = token.trim(); this.model = model.trim(); this.perDay = perDay;
        this.storage = !cloudName.isBlank();
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5_000); f.setReadTimeout(60_000);
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
        log.info("Automatic story images: {}", ready() ? "on" : "off (built-in artwork is used)");
    }

    @PreDestroy void stop() { worker.shutdownNow(); }

    public boolean ready() { return !account.isEmpty() && !token.isEmpty() && storage; }
    public int perDay() { return perDay; }
    public synchronized int madeToday() { roll(); return madeToday; }
    public String status() {
        if (account.isEmpty() || token.isEmpty()) return "Off. Add CF_ACCOUNT_ID and CF_API_TOKEN to turn on automatic images.";
        if (!storage) return "Off. Cloudinary must be set up so the images can be saved.";
        if (System.currentTimeMillis() < pausedUntil) return "Paused for a few minutes: " + lastProblem;
        return "On. Each picture is painted once and then reused.";
    }

    public static String builtIn(StoryDef.Art a) { return "/img/scenes/" + (a == null || a.art() == null ? "hero" : a.art()) + ".webp"; }

    /** Saved picture URLs for all stories. */
    public Map<String, String> urls() {
        Map<String, String> m = new HashMap<>();
        try { for (StoryAsset a : assets.findAll()) m.put(a.getAssetKey(), a.getUrl()); }
        catch (RuntimeException e) { log.warn("Could not read story images: {}", e.getMessage()); }
        return m;
    }

    /** All pictures of one story. With paint=true, any that are missing are queued. */
    public Map<String, ImageView> images(StoryDef d, boolean paint) {
        Map<String, String> have = urls();
        Map<String, ImageView> out = new LinkedHashMap<>();
        d.images().forEach((key, art) -> {
            String url = have.get(key);
            if (url != null) { out.put(key, new ImageView(url, false)); return; }
            boolean pending = paint ? request(key, art.prompt()) : queued.contains(key);
            out.put(key, new ImageView(builtIn(art), pending));
        });
        return out;
    }

    /** Queue one picture. Returns true when it is (or already was) on its way. */
    public boolean request(String key, String prompt) {
        if (!ready() || prompt == null || prompt.isBlank() || System.currentTimeMillis() < pausedUntil) return false;
        if (madeToday() >= perDay) return false;
        if (!queued.add(key)) return true;
        try { worker.execute(() -> { try { paint(key, prompt); } finally { queued.remove(key); } }); return true; }
        catch (RejectedExecutionException full) { queued.remove(key); return false; }
    }

    private void paint(String key, String prompt) {
        if (System.currentTimeMillis() < pausedUntil || !take()) return;
        try {
            String text = prompt + STYLE;
            JsonNode res = http.post().uri(b -> b.path("/accounts/" + account + "/ai/run/" + model).build())
                    .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("prompt", text.length() > 2000 ? text.substring(0, 2000) : text, "steps", 6))
                    .retrieve().body(JsonNode.class);
            String b64 = res == null ? "" : res.path("result").path("image").asText(res.path("image").asText(""));
            if (b64.isEmpty()) throw new IllegalStateException("no image in the answer");
            String url = images.storeBytes(Base64.getDecoder().decode(b64), FOLDER);
            save(key, url);
            lastProblem = null;
        } catch (HttpStatusCodeException e) {
            int s = e.getStatusCode().value();
            pause(s == 429 ? "today's free allowance is used up or requests are too fast"
                    : s == 401 || s == 403 ? "Cloudflare refused the token (check CF_ACCOUNT_ID and CF_API_TOKEN)" : "Cloudflare answered with error " + s, s == 429 ? 60 : 15);
        } catch (RuntimeException e) {
            pause("could not make or save a picture (" + e.getClass().getSimpleName() + ")", 5);
            log.debug("Scene art failed", e);
        }
    }

    private void save(String key, String url) {
        try {
            StoryAsset a = assets.findByAssetKey(key).orElse(null);
            if (a != null) { images.delete(url); return; }            // an admin uploaded one meanwhile: theirs wins
            assets.save(new StoryAsset(key, url, AUTO));
        } catch (DataIntegrityViolationException race) { images.delete(url); }
    }

    private void pause(String why, int minutes) {
        lastProblem = why; pausedUntil = System.currentTimeMillis() + minutes * 60_000L;
        log.warn("Automatic story images paused for {} minutes: {}", minutes, why);
    }

    private synchronized boolean take() { roll(); if (madeToday >= perDay) return false; madeToday++; return true; }
    private void roll() { LocalDate now = LocalDate.now(ZoneOffset.UTC); if (!now.equals(day)) { day = now; madeToday = 0; } }

    /** After an admin fixes a key or wants to try again straight away. */
    public void resume() { pausedUntil = 0; }
}
