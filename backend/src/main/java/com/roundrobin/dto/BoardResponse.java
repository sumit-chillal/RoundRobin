package com.roundrobin.dto;

import java.time.Instant;
import java.util.UUID;

public record BoardResponse(
        UUID id,
        String name,
        String slug,
        String customDomain,
        boolean allowAnonymous,
        boolean whiteLabelEnabled,
        boolean requireApproval,
        String logoUrl,
        String brandColor,
        String defaultLanguage,
        Instant createdAt
) {
}
