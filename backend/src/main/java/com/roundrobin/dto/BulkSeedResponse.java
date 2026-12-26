package com.roundrobin.dto;

public record BulkSeedResponse(
        String boardSlug,
        int feedbackCreated,
        int changelogsCreated,
        int commentsCreated,
        int votesCreated
) {
}
