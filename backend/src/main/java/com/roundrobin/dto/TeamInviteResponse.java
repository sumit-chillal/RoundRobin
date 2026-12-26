package com.roundrobin.dto;

import com.roundrobin.domain.BoardMemberRole;
import com.roundrobin.domain.TeamInviteStatus;

import java.time.Instant;
import java.util.UUID;

public record TeamInviteResponse(
        UUID id,
        UUID boardId,
        String boardName,
        String boardSlug,
        String email,
        BoardMemberRole role,
        String token,
        TeamInviteStatus status,
        Instant expiresAt,
        Instant createdAt
) {
}
