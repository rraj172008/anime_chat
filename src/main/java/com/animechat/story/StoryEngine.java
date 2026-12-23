package com.animechat.story;

import com.animechat.story.StoryDef.Choice;
import com.animechat.story.StoryDef.Kind;
import com.animechat.story.StoryDef.Scene;

import java.util.*;

/** The rules of the visual novel. Stateless and pure, so it is easy to test. */
public final class StoryEngine {

    private StoryEngine() {}

    public static final int MAX_BRANCH_HOPS = 40;

    /** A position in a story. Flags are kept in insertion order. */
    public record Pos(int episode, String scene, LinkedHashSet<String> flags, boolean newEpisode) {
        public Pos withScene(String s) { return new Pos(episode, s, flags, false); }
    }

    public static Set<String> parseFlags(String csv) {
        LinkedHashSet<String> f = new LinkedHashSet<>();
        if (csv != null) for (String p : csv.split(",")) { String t = p.trim(); if (!t.isEmpty()) f.add(t); }
        return f;
    }

    public static String joinFlags(Collection<String> flags) {
        return String.join(",", flags);
    }

    /** Where a fresh run starts (episode 1, after resolving any leading branches). */
    public static Pos begin(StoryDef story, int episode, Set<String> flags) {
        return settle(story, new Pos(episode, story.episode(episode).start(), new LinkedHashSet<>(flags), true));
    }

    /** Resolve BRANCH scenes until a scene the player can actually see. */
    public static Pos settle(StoryDef story, Pos p) {
        Pos cur = p;
        for (int hops = 0; hops <= MAX_BRANCH_HOPS; hops++) {
            Scene s = story.scene(cur.episode(), cur.scene());
            if (s.kind() != Kind.BRANCH) return cur;
            String nxt = cur.flags().contains(s.condition()) ? s.next() : s.elseNext();
            cur = new Pos(cur.episode(), nxt, cur.flags(), cur.newEpisode());
        }
        throw new IllegalStateException("Branch loop in " + story.slug() + " at " + p.scene());
    }

    /** Move on from a NARRATION / DIALOGUE / AI_TALK / END_EPISODE scene. */
    public static Pos advance(StoryDef story, Pos p) {
        Scene s = story.scene(p.episode(), p.scene());
        switch (s.kind()) {
            case NARRATION, DIALOGUE, AI_TALK:
                return settle(story, p.withScene(s.next()));
            case END_EPISODE:
                if (p.episode() >= story.episodes().size()) throw new IllegalStateException("No next episode");
                return begin(story, p.episode() + 1, p.flags());
            default:
                throw new IllegalArgumentException("Cannot continue from a " + s.kind() + " scene");
        }
    }

    public record Chosen(Pos pos, Choice choice) {}

    /** Apply a choice. The caller has verified the player is on this scene. */
    public static Chosen choose(StoryDef story, Pos p, int index) {
        Scene s = story.scene(p.episode(), p.scene());
        if (s.kind() != Kind.CHOICE) throw new IllegalArgumentException("Not a choice scene");
        if (index < 0 || index >= s.choices().size()) throw new IllegalArgumentException("No such option");
        Choice c = s.choices().get(index);
        LinkedHashSet<String> flags = new LinkedHashSet<>(p.flags());
        if (c.flag() != null && !c.flag().isBlank()) flags.add(c.flag());
        Pos next = settle(story, new Pos(p.episode(), c.next(), flags, false));
        return new Chosen(next, c);
    }

    public static boolean isTerminal(Scene s) { return s.kind() == Kind.END_STORY; }
}
