package com.subart.user.presentation.auth.dto;

import com.subart.user.application.auth.IssuedToken;

import java.time.Instant;

public record TokenResponse(String accessToken, Instant expiresAt) {
    public static TokenResponse from(IssuedToken token) {
        return new TokenResponse(token.value(), token.expiresAt());
    }
}
