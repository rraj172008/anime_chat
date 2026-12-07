package com.animechat.dto;

import jakarta.validation.constraints.NotNull;

public record CreateConversationRequest(@NotNull(message = "Choose a character") Long characterId) {}