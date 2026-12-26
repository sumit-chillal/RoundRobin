package com.roundrobin.dto;

import com.roundrobin.domain.WebhookChannelType;

import java.time.Instant;
import java.util.UUID;

public record WebhookResponse(
        UUID id,
        UUID boardId,
        String name,
        String targetUrl,
        WebhookChannelType channelType,
        String events,
        boolean hasSecret,
        boolean active,
        Instant createdAt
) {
}
