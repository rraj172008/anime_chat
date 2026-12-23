package com.animechat.story;

import java.util.*;

/** Immutable, validated story content loaded from JSON. Pure Java: no Spring, no database. */
public final class StoryDef {

    public enum Kind { NARRATION, DIALOGUE, CHOICE, AI_TALK, BRANCH, END_EPISODE, END_STORY }

    public record Choice(int index, String label, String next, String flag, String bondWith, int bondDelta) {}

    public record Scene(String key, Kind kind, String speaker, String text, String background,
                        String next, String elseNext, String condition, List<Choice> choices,
                        int maxTurns, String aiContext, String fallback,
                        String endingKey, String endingTitle, int stars, Action action) {}

    /** A quick reaction game on a CHOICE scene: option 0 is a success, option 1 a miss. */
    public record Action(String type, String label) {}

    /** One picture used by a story: the built-in artwork, and the prompt for an automatically generated one. */
    public record Art(String art, String prompt) {}

    public record Episode(int number, String title, String start, Map<String, Scene> scenes) {}

    private final String slug, title, description, genre, cover, universe;
    private final int part;
    private final Map<String, Art> images;
    private final int sortOrder;
    private final List<Episode> episodes;
    private final Map<Integer, Map<String, Integer>> remaining = new HashMap<>();
    private final Map<Integer, Integer> startRemaining = new HashMap<>();
    private final Set<String> endingKeys = new LinkedHashSet<>();
    private final Set<String> speakers = new LinkedHashSet<>();

    public StoryDef(String slug, String title, String description, String genre, String cover,
                    int sortOrder, String universe, int part, Map<String, Art> images, List<Episode> episodes) {
        this.universe = universe; this.part = part;
        this.images = Collections.unmodifiableMap(new LinkedHashMap<>(images));
        this.slug = slug; this.title = title; this.description = description; this.genre = genre;
        this.cover = cover; this.sortOrder = sortOrder; this.episodes = List.copyOf(episodes);
        validate();
        computeDistances();
    }

    public String slug() { return slug; }
    public String title() { return title; }
    public String description() { return description; }
    public String genre() { return genre; }
    public String cover() { return cover; }
    public int sortOrder() { return sortOrder; }
    public String universe() { return universe; }
    public int part() { return part; }
    public Map<String, Art> images() { return images; }

    /** Best number of stars (1-3) among the endings a player has found, 0 when none. */
    public int bestStars(Collection<String> found) {
        int best = 0;
        for (Scene s : episodes.get(episodes.size() - 1).scenes().values())
            if (s.kind() == Kind.END_STORY && found.contains(s.endingKey())) best = Math.max(best, s.stars());
        return best;
    }

    /** Points this story is worth to a player: finishing it, how well, and every extra ending found. */
    public int points(Collection<String> found) {
        int best = bestStars(found);
        if (best == 0) return 0;
        long known = endingKeys.stream().filter(found::contains).count();
        return 100 + 75 * (best - 1) + 25 * (int) (known - 1);
    }
    public List<Episode> episodes() { return episodes; }
    public Set<String> endingKeys() { return endingKeys; }
    public Set<String> speakers() { return speakers; }

    public Episode episode(int n) {
        if (n < 1 || n > episodes.size()) throw new IllegalArgumentException("No episode " + n);
        return episodes.get(n - 1);
    }
    public Scene scene(int ep, String key) {
        Scene s = episode(ep).scenes().get(key);
        if (s == null) throw new IllegalArgumentException("No scene " + key + " in episode " + ep);
        return s;
    }
    public boolean hasScene(int ep, String key) {
        return ep >= 1 && ep <= episodes.size() && episodes.get(ep - 1).scenes().containsKey(key);
    }

    /** Percent complete (0..100), based on the shortest number of scenes still to go. */
    public int percent(int ep, String sceneKey) {
        int total = 0;
        for (int e : startRemaining.keySet()) total += startRemaining.get(e);
        if (total <= 0) return 0;
        int rem = remaining.getOrDefault(ep, Map.of()).getOrDefault(sceneKey, 0);
        for (int e = ep + 1; e <= episodes.size(); e++) rem += startRemaining.getOrDefault(e, 0);
        int p = (int) Math.round(100.0 * (1.0 - (double) rem / total));
        return Math.max(0, Math.min(100, p));
    }

    private List<String> targets(Scene s) {
        List<String> t = new ArrayList<>();
        switch (s.kind()) {
            case NARRATION, DIALOGUE, AI_TALK -> t.add(s.next());
            case BRANCH -> { t.add(s.next()); t.add(s.elseNext()); }
            case CHOICE -> s.choices().forEach(c -> t.add(c.next()));
            default -> { }
        }
        return t;
    }

    private void validate() {
        if (slug == null || !slug.matches("[a-z0-9][a-z0-9-]{1,78}")) throw new IllegalArgumentException("bad slug: " + slug);
        if (title == null || title.isBlank()) throw new IllegalArgumentException(slug + ": title missing");
        if (episodes.isEmpty()) throw new IllegalArgumentException(slug + ": no episodes");
        for (int i = 0; i < episodes.size(); i++) {
            Episode e = episodes.get(i);
            if (e.number() != i + 1) throw new IllegalArgumentException(slug + ": episode numbers must run 1..n");
            if (!e.scenes().containsKey(e.start())) throw new IllegalArgumentException(slug + " ep" + e.number() + ": start scene missing");
            boolean last = i == episodes.size() - 1;
            boolean hasEnd = false;
            for (Scene s : e.scenes().values()) {
                for (String t : targets(s)) {
                    if (t == null || !e.scenes().containsKey(t))
                        throw new IllegalArgumentException(slug + " ep" + e.number() + " " + s.key() + ": unknown target " + t);
                }
                if (s.kind() == Kind.CHOICE && (s.choices().size() < 2 || s.choices().size() > 4))
                    throw new IllegalArgumentException(s.key() + ": a choice needs 2-4 options");
                if (s.kind() == Kind.AI_TALK && (s.maxTurns() < 1 || s.maxTurns() > 6 || s.fallback() == null || s.fallback().isBlank()
                        || s.aiContext() == null || s.aiContext().isBlank()))
                    throw new IllegalArgumentException(s.key() + ": AI_TALK needs speaker, ai, fallback and 1-6 maxTurns");
                if ((s.kind() == Kind.DIALOGUE || s.kind() == Kind.AI_TALK) && (s.speaker() == null || s.speaker().isBlank()))
                    throw new IllegalArgumentException(s.key() + ": speaker missing");
                if (s.speaker() != null && !s.speaker().isBlank()) speakers.add(s.speaker());
                if (s.kind() == Kind.END_STORY) {
                    if (!last) throw new IllegalArgumentException(s.key() + ": END_STORY only allowed in the last episode");
                    if (s.endingKey() == null || s.endingTitle() == null) throw new IllegalArgumentException(s.key() + ": ending fields missing");
                    endingKeys.add(s.endingKey());
                    hasEnd = true;
                }
                if (s.kind() == Kind.END_EPISODE) {
                    if (last) throw new IllegalArgumentException(s.key() + ": END_EPISODE not allowed in the last episode");
                    hasEnd = true;
                }
            }
            if (!hasEnd) throw new IllegalArgumentException(slug + " ep" + e.number() + ": no ending scene");
        }
    }

    /** Shortest hops to the end of each episode (relaxation until stable; safe with loops). */
    private void computeDistances() {
        for (Episode e : episodes) {
            Map<String, Integer> d = new HashMap<>();
            for (Scene s : e.scenes().values()) {
                d.put(s.key(), (s.kind() == Kind.END_EPISODE || s.kind() == Kind.END_STORY) ? 0 : Integer.MAX_VALUE / 2);
            }
            boolean changed = true;
            while (changed) {
                changed = false;
                for (Scene s : e.scenes().values()) {
                    for (String t : targets(s)) {
                        int cand = d.get(t) + (s.kind() == Kind.BRANCH ? 0 : 1);
                        if (cand < d.get(s.key())) { d.put(s.key(), cand); changed = true; }
                    }
                }
            }
            remaining.put(e.number(), d);
            startRemaining.put(e.number(), d.get(e.start()));
        }
    }
}
