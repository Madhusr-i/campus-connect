package com.campusconnect.dto.auth;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserSummaryDto user
) {}
