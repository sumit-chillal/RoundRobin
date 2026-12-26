package com.roundrobin.dto;

import com.roundrobin.domain.BoardMemberRole;

import java.time.Instant;
import java.util.UUID;

public record BoardMemberResponse(
        UUID id,
        UUID boardId,
        UUID userId,
        String email,
        String name,
        BoardMemberRole role,
        Instant joinedAt
) {
}
