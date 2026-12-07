package com.animechat.dto;

import com.animechat.entity.AnimeCharacter;

public record CharacterSummary(Long id, String name, String animeTitle,
                               String shortDescription, String imageUrl) {

    public static String imageUrl(AnimeCharacter c) {
        return c.getImageFilename() == null ? null : "/media/characters/" + c.getImageFilename();
    }

    public static CharacterSummary from(AnimeCharacter c) {
        return new CharacterSummary(c.getId(), c.getName(), c.getAnimeTitle(),
                c.getShortDescription(), imageUrl(c));
    }
}