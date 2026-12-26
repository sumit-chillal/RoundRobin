package com.roundrobin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TeamRequest(
        @NotBlank(message = "Team name is required")
        @Size(max = 120, message = "Team name must be at most 120 characters")
        String name,

        @Size(max = 500, message = "Discord webhook URL must be at most 500 characters")
        String discordWebhookUrl,

        @Size(max = 5000, message = "Member emails must be at most 5000 characters")
        String memberEmails
) {
}
