package com.roundrobin.dto;

import com.roundrobin.domain.BoardMemberRole;

import java.util.UUID;

public record BoardAccessResponse(
        UUID id,
        String name,
        String slug,
        BoardMemberRole memberRole
) {
}
