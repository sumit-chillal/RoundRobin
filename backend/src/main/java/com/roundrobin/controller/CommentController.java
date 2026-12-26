package com.roundrobin.controller;

import com.roundrobin.dto.CommentResponse;
import com.roundrobin.dto.CreateCommentRequest;
import com.roundrobin.security.AuthenticatedUser;
import com.roundrobin.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/feedback/{feedbackId}/comments")
@RequiredArgsConstructor
@Tag(name = "Comments", description = "Discussion comments on feedback items")
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @Operation(summary = "Add a comment to a feedback item")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable UUID feedbackId,
            @Valid @RequestBody CreateCommentRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commentService.addComment(feedbackId, request, principal));
    }

    @GetMapping
    @Operation(summary = "List comments for a feedback item in chronological order")
    public ResponseEntity<List<CommentResponse>> getComments(@PathVariable UUID feedbackId) {
        return ResponseEntity.ok(commentService.getComments(feedbackId));
    }
}
