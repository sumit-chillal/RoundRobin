package com.roundrobin.dto;

import com.roundrobin.domain.BoardMemberRole;
import com.roundrobin.domain.TeamInviteStatus;

import java.time.Instant;
import java.util.UUID;

public record TeamInviteInfoResponse(
        String email,
        UUID boardId,
        String boardName,
        String boardSlug,
        BoardMemberRole role,
        TeamInviteStatus status,
        boolean valid,
        Instant expiresAt
) {
}
