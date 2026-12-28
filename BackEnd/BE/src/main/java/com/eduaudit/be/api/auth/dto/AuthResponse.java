package com.eduaudit.be.api.auth.dto;

public record AuthResponse(UserResponse user, String accessToken, String refreshToken, String message) {
    public AuthResponse(UserResponse user, String accessToken, String refreshToken) {
        this(user, accessToken, refreshToken, null);
    }
}
