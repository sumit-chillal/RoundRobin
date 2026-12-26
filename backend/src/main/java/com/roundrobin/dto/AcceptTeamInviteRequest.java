package com.roundrobin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcceptTeamInviteRequest(
        @NotBlank(message = "Invite token is required")
        String token,

        @Size(max = 120, message = "Name must be at most 120 characters")
        String name,

        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        String password
) {
}
