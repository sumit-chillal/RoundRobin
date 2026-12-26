package com.roundrobin.controller;

import com.roundrobin.domain.UserRole;
import com.roundrobin.dto.CreateFeedbackRequest;
import com.roundrobin.dto.FeedbackItemResponse;
import com.roundrobin.security.ApiKeyPrincipal;
import com.roundrobin.security.AuthenticatedUser;
import com.roundrobin.service.BoardService;
import com.roundrobin.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/feedback")
@RequiredArgsConstructor
@Tag(name = "Feedback", description = "Submit feedback items and sub-issues (anonymous when allowed, JWT, or X-API-Key)")
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final BoardService boardService;

    @GetMapping("/{id}")
    @Operation(summary = "Get a single public feedback item by ID (includes votedByCurrentUser)")
    public ResponseEntity<FeedbackItemResponse> getFeedbackById(
            @PathVariable UUID id,
            @RequestHeader(value = "X-Voter-Fingerprint", required = false) String voterFingerprint,
            Authentication authentication
    ) {
        AuthenticatedUser userPrincipal = extractUser(authentication);
        UUID viewerUserId = userPrincipal != null ? userPrincipal.id() : null;
        return ResponseEntity.ok(boardService.getFeedbackItemById(id, viewerUserId, voterFingerprint));
    }

    @PostMapping
    @Operation(summary = "Create a feedback item (auto-classifies sentimentTag and sanitizes HTML)")
    public ResponseEntity<FeedbackItemResponse> createFeedback(
            @Valid @RequestBody CreateFeedbackRequest request,
            Authentication authentication
    ) {
        AuthenticatedUser userPrincipal = extractUser(authentication);
        ApiKeyPrincipal apiKeyPrincipal = extractApiKey(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.createFeedback(request, userPrincipal, apiKeyPrincipal));
    }

    @PostMapping("/{parentId}/sub-issues")
    @Operation(summary = "Create a sub-issue under a top-level feedback item (max 1 nesting level)")
    public ResponseEntity<FeedbackItemResponse> createSubIssue(
            @PathVariable UUID parentId,
            @Valid @RequestBody CreateFeedbackRequest request,
            Authentication authentication
    ) {
        AuthenticatedUser userPrincipal = extractUser(authentication);
        ApiKeyPrincipal apiKeyPrincipal = extractApiKey(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.createSubIssue(parentId, request, userPrincipal, apiKeyPrincipal));
    }

    @GetMapping("/{parentId}/sub-issues")
    @Operation(summary = "List sub-issues attached to a parent feedback item")
    public ResponseEntity<List<FeedbackItemResponse>> getSubIssues(
            @PathVariable UUID parentId,
            Authentication authentication
    ) {
        AuthenticatedUser userPrincipal = extractUser(authentication);
        boolean isAdmin = userPrincipal != null && userPrincipal.role() == UserRole.ADMIN;
        return ResponseEntity.ok(feedbackService.getSubIssues(parentId, isAdmin));
    }

    private AuthenticatedUser extractUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser u) {
            return u;
        }
        return null;
    }

    private ApiKeyPrincipal extractApiKey(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof ApiKeyPrincipal k) {
            return k;
        }
        return null;
    }
}
