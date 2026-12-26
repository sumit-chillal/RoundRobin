package com.roundrobin.dto;

public record DomainVerificationResponse(
        String domain,
        boolean verified
) {
}
