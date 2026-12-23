package com.animechat.story;

import com.animechat.dto.StoryDtos.Score;

/** Player ranks for Story Mode. Points are always worked out from the endings found, so they can never drift. */
public final class ScoreRules {
    private ScoreRules() {}

    private static final String[] NAMES = {"Wanderer", "Rookie", "Adventurer", "Hero", "Champion", "Legend", "Mythic"};
    private static final int[] AT = {0, 200, 700, 1500, 2700, 4300, 6200};

    public static Score score(int points, int stars, int completed, int total) {
        int i = 0;
        while (i + 1 < AT.length && points >= AT[i + 1]) i++;
        boolean top = i + 1 == AT.length;
        return new Score(points, stars, completed, total, NAMES[i], AT[i], top ? null : NAMES[i + 1], top ? null : AT[i + 1]);
    }
}
