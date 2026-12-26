package com.roundrobin.controller;

import com.roundrobin.dto.VoteRequest;
import com.roundrobin.dto.VoteResponse;
import com.roundrobin.security.AuthenticatedUser;
import com.roundrobin.service.VoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/vote")
@RequiredArgsConstructor
@Tag(name = "Votes", description = "Idempotent feedback voting")
public class VoteController {

    private final VoteService voteService;

    @PostMapping("/{feedbackId}")
    @Operation(summary = "Toggle vote on a feedback item atomically (idempotent per user or voter fingerprint)")
    public ResponseEntity<VoteResponse> toggleVote(
            @PathVariable UUID feedbackId,
            @RequestBody(required = false) @Valid VoteRequest request,
            @RequestHeader(value = "X-Voter-Fingerprint", required = false) String fingerprintHeader,
            @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest httpRequest
    ) {
        String explicitFingerprint = (request != null && request.voterFingerprint() != null && !request.voterFingerprint().isBlank())
                ? request.voterFingerprint()
                : fingerprintHeader;
        String userAgent = httpRequest.getHeader(HttpHeaders.USER_AGENT);
        String fallback = httpRequest.getRemoteAddr() + "|" + (userAgent == null ? "" : userAgent);
        return ResponseEntity.ok(voteService.toggleVote(feedbackId, principal, explicitFingerprint, fallback));
    }
}
