package com.roundrobin.dto;

import com.roundrobin.domain.BoardMemberRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateTeamInviteRequest(
        UUID boardId,

        String boardSlug,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @NotNull(message = "Role is required")
        BoardMemberRole role
) {
}
