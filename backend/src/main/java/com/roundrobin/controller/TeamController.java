package com.roundrobin.controller;

import com.roundrobin.config.OpenApiConfig;
import com.roundrobin.dto.AcceptTeamInviteRequest;
import com.roundrobin.dto.AuthResponse;
import com.roundrobin.dto.BoardMemberResponse;
import com.roundrobin.dto.CreateTeamInviteRequest;
import com.roundrobin.dto.TeamInviteInfoResponse;
import com.roundrobin.dto.TeamInviteResponse;
import com.roundrobin.service.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/team")
@RequiredArgsConstructor
@Tag(name = "Team Management", description = "Board team invitations and member management")
public class TeamController {

    private final TeamService teamService;

    @PostMapping("/invite")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Create a team invite token and send an async invite email via Mailpit",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    )
    public ResponseEntity<TeamInviteResponse> invite(@Valid @RequestBody CreateTeamInviteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.createInvite(request));
    }

    @GetMapping("/invite/{token}")
    @Operation(summary = "Look up team invite metadata and validity by token")
    public ResponseEntity<TeamInviteInfoResponse> getInvite(@PathVariable String token) {
        return ResponseEntity.ok(teamService.getInviteByToken(token));
    }

    @PostMapping("/invite/accept")
    @Operation(summary = "Accept a team invite, create/link user, add to board_members, and return JWT")
    public ResponseEntity<AuthResponse> acceptInvite(@Valid @RequestBody AcceptTeamInviteRequest request) {
        return ResponseEntity.ok(teamService.acceptInvite(request));
    }

    @GetMapping("/members")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "List members of a board",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    )
    public ResponseEntity<List<BoardMemberResponse>> listMembers(@RequestParam UUID boardId) {
        return ResponseEntity.ok(teamService.listMembers(boardId));
    }

    @DeleteMapping("/member/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Remove a member from a board (or all boards if boardId is omitted)",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    )
    public ResponseEntity<Void> removeMember(
            @PathVariable UUID userId,
            @RequestParam(required = false) UUID boardId
    ) {
        teamService.removeMember(userId, boardId);
        return ResponseEntity.noContent().build();
    }
}
