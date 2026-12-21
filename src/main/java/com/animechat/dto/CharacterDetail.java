package com.animechat.dto;

import com.animechat.entity.AnimeCharacter;

public record CharacterDetail(Long id, String name, String animeTitle, String shortDescription,
                              String imageUrl, String personalityTraits, String background,
                              String speakingStyle, boolean voiceEnabled) {

    public static CharacterDetail from(AnimeCharacter c) {
        return new CharacterDetail(c.getId(), c.getName(), c.getAnimeTitle(), c.getShortDescription(),
                CharacterSummary.imageUrl(c), c.getPersonalityTraits(), c.getBackground(),
                c.getSpeakingStyle(), c.hasVoice());
    }
}