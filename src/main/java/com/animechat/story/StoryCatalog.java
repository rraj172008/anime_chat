package com.animechat.story;

import com.animechat.story.StoryDef.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.*;

/**
 * Loads every classpath:stories/*.json at startup. To add a story: drop a new JSON file in that folder and redeploy.
 * A broken file is logged and skipped so it can never stop the app from booting.
 */
@Component
public class StoryCatalog {

    private static final Logger log = LoggerFactory.getLogger(StoryCatalog.class);

    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, StoryDef> stories = new LinkedHashMap<>();

    @PostConstruct
    void load() {
        try {
            Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath:stories/*.json");
            List<StoryDef> loaded = new ArrayList<>();
            for (Resource r : files) {
                try (InputStream in = r.getInputStream()) {
                    loaded.add(parse(mapper.readTree(in)));
                } catch (Exception e) {
                    log.error("Skipping story file {}: {}", r.getFilename(), e.getMessage());
                }
            }
            loaded.sort(Comparator.comparing((StoryDef d) -> String.valueOf(d.universe())).thenComparingInt(StoryDef::part));
            for (StoryDef s : loaded) stories.put(s.slug(), s);
            log.info("Story catalogue: {} stor{} loaded", stories.size(), stories.size() == 1 ? "y" : "ies");
        } catch (Exception e) {
            log.error("Could not read stories: {}", e.getMessage());
        }
    }

    public Collection<StoryDef> all() { return Collections.unmodifiableCollection(stories.values()); }
    public Optional<StoryDef> find(String slug) { return Optional.ofNullable(stories.get(slug)); }

    /** Stories of one universe in level order. */
    public List<StoryDef> universe(String key) {
        return stories.values().stream().filter(s -> key != null && key.equals(s.universe()))
                .sorted(Comparator.comparingInt(StoryDef::part)).toList();
    }

    /** Every image key the built-in stories use, with the story it belongs to (for the admin screen). */
    public Map<String, StoryDef> assetKeys() {
        Map<String, StoryDef> keys = new LinkedHashMap<>();
        for (StoryDef s : stories.values()) for (String k : s.images().keySet()) keys.putIfAbsent(k, s);
        return keys;
    }

    public static StoryDef parse(String json) throws java.io.IOException { return parse(new ObjectMapper().readTree(json)); }

    public static StoryDef parse(JsonNode n) {
        if (n.has("intro")) return StoryComposer.compose(n);          // short form: one playable part
        List<Episode> episodes = new ArrayList<>();
        for (JsonNode e : n.path("episodes")) {
            Map<String, Scene> scenes = new LinkedHashMap<>();
            for (JsonNode s : e.path("scenes")) {
                Scene sc = scene(s);
                if (scenes.put(sc.key(), sc) != null) throw new IllegalArgumentException("duplicate scene key " + sc.key());
            }
            episodes.add(new Episode(e.path("number").asInt(), text(e, "title"), text(e, "start"), scenes));
        }
        Map<String, Art> images = new LinkedHashMap<>();
        n.path("images").fields().forEachRemaining(e -> images.put(e.getKey(), new Art(text(e.getValue(), "art"), text(e.getValue(), "prompt"))));
        return new StoryDef(text(n, "slug"), text(n, "title"), text(n, "description"), text(n, "genre"),
                text(n, "cover"), n.path("sortOrder").asInt(100), text(n, "universe"), n.path("part").asInt(1), images, episodes);
    }

    private static Scene scene(JsonNode s) {
        List<Choice> choices = new ArrayList<>();
        int i = 0;
        for (JsonNode c : s.path("choices")) {
            JsonNode bond = c.path("bond");
            choices.add(new Choice(i++, text(c, "label"), text(c, "next"), text(c, "flag"),
                    bond.isMissingNode() ? null : text(bond, "with"), bond.path("delta").asInt(0)));
        }
        Kind kind;
        try { kind = Kind.valueOf(text(s, "kind")); }
        catch (Exception ex) { throw new IllegalArgumentException("scene " + text(s, "key") + ": unknown kind " + text(s, "kind")); }
        return new Scene(text(s, "key"), kind, text(s, "speaker"), text(s, "text"), text(s, "background"),
                text(s, "next"), text(s, "else"), text(s, "condition"), List.copyOf(choices),
                s.path("maxTurns").asInt(0), text(s, "ai"), text(s, "fallback"),
                text(s, "endingKey"), text(s, "endingTitle"),
                Math.max(1, Math.min(3, s.path("stars").asInt(1))), null);
    }

    private static String text(JsonNode n, String f) {
        JsonNode v = n.get(f);
        return (v == null || v.isNull()) ? null : v.asText();
    }
}
