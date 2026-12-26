package com.roundrobin.security;

import com.roundrobin.domain.UserRole;

import java.util.UUID;

public record AuthenticatedUser(
        UUID id,
        String email,
        String name,
        UserRole role
) {
}
