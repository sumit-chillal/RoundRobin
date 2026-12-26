package com.roundrobin.dto;

public record BoardDetailResponse(
        BoardResponse board,
        PageResponse<FeedbackItemResponse> feedback
) {
}
