package com.roundrobin.dto;

import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID feedbackId,
        UUID authorId,
        String authorName,
        String body,
        boolean isOfficial,
        Instant createdAt
) {
}
