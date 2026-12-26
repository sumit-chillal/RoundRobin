package com.roundrobin.event;

import com.roundrobin.domain.SentimentTag;

import java.util.List;
import java.util.UUID;

public record TeamIssueResolvedEvent(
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
        String teamName,
        String discordWebhookUrl,
        String memberEmails,
        List<NotificationRecipient> voterRecipients,
        String defaultLanguage
) {
}
