package com.animechat.dto;

import jakarta.validation.constraints.*;

public record ResetPasswordRequest(
        @NotBlank(message = "This reset link is incomplete")
        @Size(max = 200, message = "This reset link is not valid")
        String token,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        @Pattern(regexp = "^[\\x20-\\x7E]*$",
                 message = "Password may only contain standard keyboard characters")
        String password) {}
