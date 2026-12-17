package com.animechat.dto;

import jakarta.validation.constraints.*;

public record ChangePasswordRequest(
        @NotBlank(message = "Current password is required")
        @Size(max = 72, message = "Password is too long")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        @Pattern(regexp = "^[\\x20-\\x7E]*$",
                 message = "Password may only contain standard keyboard characters")
        String newPassword) {}
