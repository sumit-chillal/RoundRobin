package com.roundrobin.dto;

import com.roundrobin.domain.WebhookChannelType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateWebhookRequest(
        @NotBlank(message = "Webhook name is required")
        @Size(max = 120)
        String name,

        @NotBlank(message = "Target URL is required")
        @Size(max = 500)
        String targetUrl,

        @NotNull(message = "Channel type is required")
        WebhookChannelType channelType,

        @NotBlank(message = "At least one event is required")
        @Size(max = 255)
        String events,

        @Size(max = 255)
        String secret
) {
}
