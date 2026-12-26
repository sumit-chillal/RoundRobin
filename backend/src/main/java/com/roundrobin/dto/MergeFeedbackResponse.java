package com.roundrobin.dto;

public record MergeFeedbackResponse(
        FeedbackItemResponse source,
        FeedbackItemResponse target,
        int transferredVotes,
        int deduplicatedVotes,
        int transferredComments
) {
}
