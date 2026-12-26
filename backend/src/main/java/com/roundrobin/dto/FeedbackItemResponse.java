package com.roundrobin.dto;

import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;

import java.time.Instant;
import java.util.UUID;

public record FeedbackItemResponse(
        UUID id,
        UUID boardId,
        String boardSlug,
        UUID authorId,
        String title,
        String slug,
        String description,
        String category,
        FeedbackStatus status,
        SentimentTag sentimentTag,
        UUID mergedIntoId,
        UUID parentFeedbackId,
        UUID assignedTeamId,
        String assignedTeamName,
        UUID assigneeId,
        String assigneeName,
        String notes,
        String labels,
        boolean approved,
        boolean visibleOnRoadmap,
        Long version,
        long subIssueCount,
        boolean spam,
        int voteCount,
        boolean votedByCurrentUser,
        Instant createdAt,
        Instant updatedAt
) {
}
