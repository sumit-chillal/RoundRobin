package com.roundrobin.event;

import com.roundrobin.domain.BoardMemberRole;

import java.time.Instant;
import java.util.UUID;

public record TeamInviteCreatedEvent(
        UUID inviteId,
        UUID boardId,
        String boardName,
        String boardSlug,
        String email,
        BoardMemberRole role,
        String token,
        Instant expiresAt,
        String defaultLanguage
) {
}
