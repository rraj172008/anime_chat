package com.animechat.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** currentPassword is only required when the email address changes. */
public record UpdateProfileRequest(
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "^[A-Za-z0-9_]{3,30}$",
                 message = "Username must be 3-30 letters, numbers or underscores")
        String username,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 254, message = "Email is too long")
        String email,

        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @Size(max = 20, message = "Phone number is too long")
        @Pattern(regexp = "^\\+?[0-9 ()\\-]{7,20}$", message = "Enter a valid phone number")
        String phone,

        @Size(max = 72, message = "Password is too long")
        String currentPassword) {}
