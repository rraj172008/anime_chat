package com.animechat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public final class StoryDtos {
    private StoryDtos() {}

    public record Cast(String name, Long characterId, String imageUrl) {}

    public record StorySummary(String slug, String universe, int part, String title, String description, String imageUrl,
                               String status, int percent, int stars, int points, int endingsFound, int endingsTotal,
                               boolean unlocked, List<Cast> cast) {}

    /** Total score. nextAt is null at the highest rank. */
    public record Score(int points, int stars, int completed, int total, String rank, int rankAt, String nextRank, Integer nextAt) {}

    public record StoryList(Score score, List<StorySummary> stories, boolean aiStories, int maxAiStoriesPerDay) {}

    public record ChoiceView(int index, String label) {}
    public record ActionView(String type, String label) {}

    public record SceneView(String key, String kind, String speaker, Long characterId, String portraitUrl,
                            String text, String imageKey, String imageUrl, String builtInUrl, boolean imagePending,
                            List<ChoiceView> choices, ActionView action, String endingTitle, int stars, int maxTurns) {}

    public record AiLineView(String role, String text) {}

    /** gained is only set on the response that finishes the story, so reloading never shows it twice. */
    public record Recap(String endingTitle, int stars, int bestStars, int endingsFound, int endingsTotal, int gained,
                        Score score, String nextSlug, String nextTitle, List<String> decisions) {}

    public record StoryState(String slug, String universe, int part, String title, int episode, int episodes, String episodeTitle,
                             SceneView scene, int percent, String status, List<AiLineView> aiLines, int aiTurnsLeft,
                             String notice, Recap recap) {}

    /** key to picture: url is always usable; pending means a freshly painted one is on its way. */
    public record ImageView(String url, boolean pending) {}
    public record ImageMap(Map<String, ImageView> images) {}

    public record StartRequest(Boolean restart) {}
    public record AdvanceRequest(@NotBlank @Size(max = 80) String scene) {}
    public record ChooseRequest(@NotBlank @Size(max = 80) String scene, int choice) {}
    public record TalkRequest(@NotBlank @Size(max = 80) String scene, @NotBlank @Size(max = 400) String text) {}
    public record WildcardRequest(@NotBlank @Size(min = 3, max = 300) String idea) {}

    public record AssetRequest(@NotBlank @Size(max = 80) String key, @NotBlank @Size(max = 500) String url,
                               @Size(max = 200) String credit) {}
    public record AssetView(String key, String universe, int part, String storyTitle, String prompt, String builtInUrl,
                            String url, String credit, boolean pending) {}
    public record AssetPage(boolean autoReady, String autoStatus, int madeToday, int perDay, List<AssetView> items) {}
}
