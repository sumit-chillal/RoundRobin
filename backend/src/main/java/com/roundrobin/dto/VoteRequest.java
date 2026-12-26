package com.roundrobin.dto;

import jakarta.validation.constraints.Size;

public record VoteRequest(
        @Size(max = 128, message = "Voter fingerprint must be at most 128 characters")
        String voterFingerprint
) {
}
