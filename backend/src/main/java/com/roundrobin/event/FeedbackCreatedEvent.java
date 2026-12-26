package com.roundrobin.event;

import com.roundrobin.domain.SentimentTag;

import java.util.UUID;

public record FeedbackCreatedEvent(
        UUID boardId,
        String boardName,
        String boardSlug,
        UUID feedbackId,
        String feedbackSlug,
        String title,
        String description,
        String category,
        SentimentTag sentimentTag,
        int voteCount,
        String defaultLanguage
) {
}
