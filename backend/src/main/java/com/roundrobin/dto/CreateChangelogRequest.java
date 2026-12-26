package com.roundrobin.dto;

import com.roundrobin.domain.ChangelogStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record CreateChangelogRequest(
        UUID boardId,

        String boardSlug,

        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotBlank(message = "Content is required")
        @Size(max = 10000, message = "Content must be at most 10000 characters")
        String content,

        @Size(max = 40, message = "Version must be at most 40 characters")
        String version,

        @Size(max = 40, message = "Version tag must be at most 40 characters")
        String versionTag,

        @Size(max = 120, message = "Author name must be at most 120 characters")
        String authorName,

        ChangelogStatus status,

        Instant scheduledAt,

        @Size(max = 255, message = "Labels must be at most 255 characters")
        String labels,

        Instant publishedAt
) {
    public CreateChangelogRequest(
            UUID boardId,
            String boardSlug,
            String title,
            String content,
            String version,
            String authorName,
            Instant publishedAt
    ) {
        this(boardId, boardSlug, title, content, version, version, authorName, null, null, null, publishedAt);
    }
}
