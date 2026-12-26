package com.roundrobin.dto;

import com.roundrobin.domain.ChangelogStatus;

import java.time.Instant;
import java.util.UUID;

public record ChangelogResponse(
        UUID id,
        UUID boardId,
        String boardSlug,
        String title,
        String content,
        String version,
        String versionTag,
        String authorName,
        ChangelogStatus status,
        Instant scheduledAt,
        String labels,
        Instant publishedAt,
        Instant createdAt
) {
}
