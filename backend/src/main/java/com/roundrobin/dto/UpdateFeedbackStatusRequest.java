package com.roundrobin.dto;

import com.roundrobin.domain.FeedbackStatus;
import jakarta.validation.constraints.Size;

public record UpdateFeedbackStatusRequest(
        FeedbackStatus status,

        @Size(max = 80, message = "Category must be at most 80 characters")
        String category
) {
}
