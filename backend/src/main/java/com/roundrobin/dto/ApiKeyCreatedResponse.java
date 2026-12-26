package com.roundrobin.dto;

import java.time.Instant;
import java.util.UUID;

public record ApiKeyCreatedResponse(
        UUID id,
        UUID boardId,
        String name,
        String keyPrefix,
        String rawKey,
        boolean active,
        Instant createdAt
) {
}
