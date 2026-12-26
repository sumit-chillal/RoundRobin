package com.roundrobin.dto;

import com.roundrobin.domain.FeedbackStatus;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record InlineUpdateFeedbackRequest(
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        FeedbackStatus status,

        @Size(max = 80, message = "Category must be at most 80 characters")
        String category,

        UUID assigneeId,
        Boolean clearAssignee,

        UUID assignedTeamId,
        Boolean clearAssignedTeam,

        @Size(max = 2000, message = "Labels must be at most 2000 characters")
        String labels,

        @Size(max = 10000, message = "Notes must be at most 10000 characters")
        String notes,

        Boolean visibleOnRoadmap,

        Long expectedVersion
) {
}
