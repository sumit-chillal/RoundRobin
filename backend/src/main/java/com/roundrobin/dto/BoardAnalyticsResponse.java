package com.roundrobin.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record BoardAnalyticsResponse(
        UUID boardId,
        String boardSlug,
        long totalFeedback,
        List<FeedbackItemResponse> mostVoted,
        List<FeedbackItemResponse> trending,
        Map<String, Long> countsByStatus,
        Map<String, Long> countsBySentiment
) {
}
