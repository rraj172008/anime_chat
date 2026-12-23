package com.animechat.story;

import com.animechat.story.StoryDef.*;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.*;

/**
 * Turns the short story format (one playable part) into a full story graph:
 * intro, a first choice, a middle, an optional live talk, a reaction game, a climax, a last choice and three endings.
 * The hand-written parts in resources/stories and the AI-written Wild Card stories both use it.
 */
public final class StoryComposer {

    private StoryComposer() {}

    private static final Set<String> ACTIONS = Set.of("mash", "timing", "sequence");

    public static StoryDef compose(JsonNode n) {
        String slug = req(n, "slug", 80);
        String[] img = new String[3];
        Map<String, Art> images = new LinkedHashMap<>();
        for (int i = 0; i < 3; i++) {
            JsonNode a = n.path("art").path(i);
            img[i] = slug + "-" + (char) ('a' + i);
            images.put(img[i], new Art(req(a, "art", 40), req(a, "prompt", 400)));
        }

        Map<String, Scene> sc = new LinkedHashMap<>();
        narration(sc, "intro", req(n, "intro", 900), img[0], "opening");
        line(sc, "opening", n.path("opening"), img[0], "choice1");

        List<Choice> c1 = new ArrayList<>();
        JsonNode o1 = n.path("choices1");
        need(o1.size() >= 2 && o1.size() <= 4, "choices1 needs 2 to 4 options");
        for (int i = 0; i < o1.size(); i++) {
            c1.add(new Choice(i, req(o1.get(i), "label", 160), "reaction" + i, o1.get(i).path("trust").asBoolean() ? "trust" : null, null, 0));
            line(sc, "reaction" + i, o1.get(i), img[0], "middle");
        }
        choice(sc, "choice1", req(n, "question1", 400), img[0], c1, null);

        JsonNode talk = n.path("talk");
        boolean hasTalk = talk.isObject();
        narration(sc, "middle", req(n, "middle", 900), img[1], "middle_line");
        line(sc, "middle_line", n.path("middleLine"), img[1], hasTalk ? "talk" : "action");
        if (hasTalk) {
            put(sc, new Scene("talk", Kind.AI_TALK, req(talk, "speaker", 80), req(talk, "opener", 500), img[1], "action", null, null,
                    List.of(), 2, req(talk, "brief", 900), req(talk, "fallback", 500), null, null, 0, null));
        }

        JsonNode act = n.path("action");
        String type = act.path("type").asText("");
        if (!ACTIONS.contains(type)) type = "timing";
        choice(sc, "action", req(act, "label", 120), img[1], List.of(
                new Choice(0, "Success", "hit", "hit", null, 0), new Choice(1, "Missed", "miss", null, null, 0)),
                new Action(type, req(act, "label", 120)));
        narration(sc, "hit", req(act, "hit", 900), img[1], "climax");
        narration(sc, "miss", req(act, "miss", 900), img[1], "climax");

        narration(sc, "climax", req(n, "climax", 900), img[2], "climax_line");
        line(sc, "climax_line", n.path("climaxLine"), img[2], "choice2");
        List<Choice> c2 = new ArrayList<>();
        JsonNode o2 = n.path("choices2");
        need(o2.size() >= 2 && o2.size() <= 4, "choices2 needs 2 to 4 options");
        int good = 0;
        for (int i = 0; i < o2.size(); i++) {
            boolean g = o2.get(i).path("good").asBoolean();
            if (g) good++;
            c2.add(new Choice(i, req(o2.get(i), "label", 160), g ? "check_hit" : "end_bronze", null, null, 0));
        }
        need(good > 0, "one of choices2 must be good");
        if (good == o2.size()) c2.set(o2.size() - 1, new Choice(o2.size() - 1, c2.get(o2.size() - 1).label(), "end_bronze", null, null, 0));
        choice(sc, "choice2", req(n, "question2", 400), img[2], c2, null);

        branch(sc, "check_hit", "hit", "check_trust", "end_silver");
        branch(sc, "check_trust", "trust", "end_gold", "end_silver");
        int stars = 3;
        for (String e : List.of("gold", "silver", "bronze")) {
            JsonNode x = n.path("endings").path(e);
            put(sc, new Scene("end_" + e, Kind.END_STORY, null, req(x, "text", 900), img[2], null, null, null, List.of(), 0, null, null,
                    e, req(x, "title", 120), stars--, null));
        }
        String title = req(n, "title", 120);
        return new StoryDef(slug, title, req(n, "blurb", 300), null, img[0], n.path("part").asInt(1), req(n, "universe", 40),
                n.path("part").asInt(1), images, List.of(new Episode(1, title, "intro", sc)));
    }

    private static void put(Map<String, Scene> m, Scene s) { m.put(s.key(), s); }
    private static void narration(Map<String, Scene> m, String key, String text, String bg, String next) {
        put(m, new Scene(key, Kind.NARRATION, null, text, bg, next, null, null, List.of(), 0, null, null, null, null, 0, null));
    }
    private static void line(Map<String, Scene> m, String key, JsonNode n, String bg, String next) {
        put(m, new Scene(key, Kind.DIALOGUE, req(n, "speaker", 80), req(n, "line", 700), bg, next, null, null, List.of(), 0, null, null, null, null, 0, null));
    }
    private static void choice(Map<String, Scene> m, String key, String text, String bg, List<Choice> c, Action a) {
        put(m, new Scene(key, Kind.CHOICE, null, text, bg, null, null, null, List.copyOf(c), 0, null, null, null, null, 0, a));
    }
    private static void branch(Map<String, Scene> m, String key, String flag, String yes, String no) {
        put(m, new Scene(key, Kind.BRANCH, null, null, null, yes, no, flag, List.of(), 0, null, null, null, null, 0, null));
    }

    private static void need(boolean ok, String msg) { if (!ok) throw new IllegalArgumentException(msg); }
    private static String req(JsonNode n, String f, int max) {
        String v = n.path(f).asText("").replaceAll("\\s+", " ").trim();
        if (v.isEmpty() || v.equals("null")) throw new IllegalArgumentException("missing '" + f + "'");
        return v.length() > max ? v.substring(0, max) : v;
    }
}
