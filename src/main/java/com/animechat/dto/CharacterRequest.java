package com.animechat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CharacterRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters") String name,

        @NotBlank(message = "Anime title is required")
        @Size(max = 150, message = "Anime title must be at most 150 characters") String animeTitle,

        @NotBlank(message = "Short description is required")
        @Size(max = 300, message = "Short description must be at most 300 characters") String shortDescription,

        @NotBlank(message = "Personality traits are required")
        @Size(max = 3000, message = "Personality traits must be at most 3000 characters") String personalityTraits,

        @NotBlank(message = "Background is required")
        @Size(max = 6000, message = "Background must be at most 6000 characters") String background,

        @NotBlank(message = "Speaking style is required")
        @Size(max = 3000, message = "Speaking style must be at most 3000 characters") String speakingStyle,

        @NotBlank(message = "Behaviour instructions are required")
        @Size(max = 4000, message = "Behaviour instructions must be at most 4000 characters") String behaviourInstructions,

        @NotBlank(message = "Example dialogue is required")
        @Size(max = 6000, message = "Example dialogue must be at most 6000 characters") String exampleDialogue,

        @NotBlank(message = "System prompt is required")
        @Size(max = 8000, message = "System prompt must be at most 8000 characters") String systemPrompt,

        Boolean active,

        @Size(max = 120, message = "Voice name or ID is too long") String voiceName,

        @Size(max = 200, message = "Voice style must be at most 200 characters") String voiceStyle) {}