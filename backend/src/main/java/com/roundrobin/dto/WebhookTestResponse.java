package com.roundrobin.dto;

public record WebhookTestResponse(
        boolean delivered,
        int statusCode,
        String message
) {
}
