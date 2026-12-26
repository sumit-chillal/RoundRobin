package com.roundrobin.dto;

import java.util.List;

public record RoadmapResponse(
        String boardSlug,
        List<FeedbackItemResponse> planned,
        List<FeedbackItemResponse> inProgress,
        List<FeedbackItemResponse> completed
) {
}
