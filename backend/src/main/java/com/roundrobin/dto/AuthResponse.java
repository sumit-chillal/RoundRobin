package com.roundrobin.dto;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserSummaryResponse user
) {
}
