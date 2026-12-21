package com.animechat.dto;

import com.animechat.entity.AnimeCharacter;

public record AdminCharacterResponse(Long id, String name, String animeTitle, String imageUrl,
                                     String shortDescription, String personalityTraits,
                                     String background, String speakingStyle,
                                     String behaviourInstructions, String exampleDialogue,
                                     String systemPrompt, boolean active,
                                     String voiceName, String voiceStyle) {

    public static AdminCharacterResponse from(AnimeCharacter c) {
        return new AdminCharacterResponse(c.getId(), c.getName(), c.getAnimeTitle(),
                CharacterSummary.imageUrl(c), c.getShortDescription(), c.getPersonalityTraits(),
                c.getBackground(), c.getSpeakingStyle(), c.getBehaviourInstructions(),
                c.getExampleDialogue(), c.getSystemPrompt(), c.isActive(),
                c.getVoiceName(), c.getVoiceStyle());
    }
}