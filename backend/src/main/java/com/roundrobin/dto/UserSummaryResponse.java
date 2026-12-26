package com.roundrobin.dto;

import com.roundrobin.domain.UserRole;

import java.util.UUID;

public record UserSummaryResponse(
        UUID id,
        String email,
        String name,
        UserRole role
) {
}
