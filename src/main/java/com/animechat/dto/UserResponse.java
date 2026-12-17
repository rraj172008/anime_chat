package com.animechat.dto;

import com.animechat.security.AppUserDetails;

public record UserResponse(Long id, String username, String email, String role, String avatarUrl) {
    public static UserResponse from(AppUserDetails u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRole().name(), u.getAvatarUrl());
    }
}
