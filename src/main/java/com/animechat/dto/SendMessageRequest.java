package com.animechat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotBlank(message = "Write a message first")
        @Size(max = 2000, message = "Messages can be at most 2000 characters") String content) {}