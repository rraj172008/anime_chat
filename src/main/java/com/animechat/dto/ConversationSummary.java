package com.animechat.dto;

import com.animechat.entity.Conversation;
import java.time.Instant;

public record ConversationSummary(Long id, Long characterId, String characterName,
                                  String characterImageUrl, String title, Instant updatedAt,
                                  boolean characterAvailable) {

    public static ConversationSummary from(Conversation c) {
        var ch = c.getCharacter();
        return new ConversationSummary(c.getId(), ch.getId(), ch.getName(),
                CharacterSummary.imageUrl(ch), c.getTitle(), c.getUpdatedAt(), ch.isActive());
    }
}