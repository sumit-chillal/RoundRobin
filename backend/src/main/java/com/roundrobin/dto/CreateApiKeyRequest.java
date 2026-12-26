package com.roundrobin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateApiKeyRequest(
        @NotBlank(message = "API key name is required")
        @Size(max = 120, message = "API key name must be at most 120 characters")
        String name
) {
}
