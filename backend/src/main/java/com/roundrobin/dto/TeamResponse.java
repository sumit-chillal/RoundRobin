package com.roundrobin.dto;

import java.time.Instant;
import java.util.UUID;

public record TeamResponse(
        UUID id,
        UUID boardId,
        String name,
        String discordWebhookUrl,
        String memberEmails,
        Instant createdAt
) {
}
