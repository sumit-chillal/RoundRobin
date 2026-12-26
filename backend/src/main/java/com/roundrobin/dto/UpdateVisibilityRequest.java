package com.roundrobin.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateVisibilityRequest(
        @NotNull(message = "visibleOnRoadmap is required")
        Boolean visibleOnRoadmap
) {
}
