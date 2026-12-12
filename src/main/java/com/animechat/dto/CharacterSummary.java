package com.animechat.dto;

import com.animechat.entity.AnimeCharacter;

public record CharacterSummary(Long id, String name, String animeTitle,
                               String shortDescription, String imageUrl) {

  public static String imageUrl(AnimeCharacter c) {
    String v = c.getImageFilename();
    return (v != null && v.startsWith("https://")) ? v : null;
}

    public static CharacterSummary from(AnimeCharacter c) {
        return new CharacterSummary(c.getId(), c.getName(), c.getAnimeTitle(),
                c.getShortDescription(), imageUrl(c));
    }
}