package com.animechat.dto;

import com.animechat.entity.User;

import java.time.LocalDate;

public record ProfileResponse(Long id, String username, String email, String role,
                              LocalDate dateOfBirth, String phone, String avatarUrl) {

    public static ProfileResponse from(User u) {
        return new ProfileResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRole().name(),
                u.getDateOfBirth(), u.getPhone(), u.getAvatarUrl());
    }
}
