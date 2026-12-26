package com.roundrobin.event;

import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;

import java.util.List;
import java.util.UUID;

public record FeedbackStatusChangedEvent(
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
        FeedbackStatus oldStatus,
        FeedbackStatus newStatus,
        String authorEmail,
        String authorName,
        String defaultLanguage,
        List<NotificationRecipient> completionRecipients
) {
    public FeedbackStatusChangedEvent(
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
            FeedbackStatus oldStatus,
            FeedbackStatus newStatus,
            String authorEmail,
            String authorName,
            String defaultLanguage
    ) {
        this(boardId, boardName, boardSlug, feedbackId, feedbackSlug, title, description,
                category, sentimentTag, voteCount, oldStatus, newStatus, authorEmail, authorName,
                defaultLanguage, List.of());
    }
}
