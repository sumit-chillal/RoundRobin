package com.roundrobin.dto;

import com.roundrobin.domain.ProjectViewType;

import java.time.Instant;
import java.util.UUID;

public record ProjectViewResponse(
        UUID id,
        UUID boardId,
        String name,
        ProjectViewType viewType,
        String configJson,
        Instant createdAt
) {
}
