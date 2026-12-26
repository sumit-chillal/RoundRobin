package com.roundrobin.dto;

import com.roundrobin.domain.ProjectViewType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProjectViewRequest(
        @NotBlank(message = "View name is required")
        @Size(max = 120, message = "View name must be at most 120 characters")
        String name,

        @NotNull(message = "View type is required")
        ProjectViewType viewType,

        @Size(max = 20000, message = "Config JSON must be at most 20000 characters")
        String configJson
) {
}
