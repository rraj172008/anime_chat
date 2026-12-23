package com.animechat.dto;

import java.util.List;

public final class UniverseDtos {
    private UniverseDtos() {}

    public record Stats(int conversations, int messagesSent, int daysWithUs) {}
    public record LastChat(Long conversationId, String characterName, String imageUrl, String title) {}
    public record TopCharacter(Long characterId, String name, String animeTitle, String imageUrl, int messages) {}

    public record Dashboard(String username, String avatarUrl, boolean admin, Stats stats, StoryDtos.Score score,
                            List<StoryDtos.StorySummary> stories, LastChat lastChat, List<TopCharacter> characters) {}
}
