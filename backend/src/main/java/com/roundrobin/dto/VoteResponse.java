package com.roundrobin.dto;

import java.util.UUID;

public record VoteResponse(
        UUID feedbackId,
        boolean voted,
        int voteCount
) {
}
