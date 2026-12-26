package com.roundrobin.dto;

import java.time.Instant;
import java.util.UUID;

public record ApiKeySummaryResponse(
        UUID id,
        UUID boardId,
        String name,
        String keyPrefix,
        boolean active,
        Instant createdAt,
        Instant lastUsedAt
) {
}
