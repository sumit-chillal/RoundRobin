package com.roundrobin.controller;

import com.roundrobin.config.OpenApiConfig;
import com.roundrobin.dto.ChangelogResponse;
import com.roundrobin.dto.CreateChangelogRequest;
import com.roundrobin.security.AuthenticatedUser;
import com.roundrobin.service.ChangelogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Changelog", description = "Changelog announcements for a board")
public class ChangelogController {

    private final ChangelogService changelogService;

    @PostMapping("/announcement")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Publish a new changelog announcement (ADMIN only)",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    )
    public ResponseEntity<ChangelogResponse> createAnnouncement(
            @Valid @RequestBody CreateChangelogRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        String fallbackAuthor = principal != null ? principal.name() : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(changelogService.createAnnouncement(request, fallbackAuthor));
    }

    @GetMapping("/announcements")
    @Operation(summary = "List published changelog announcements for a board")
    public ResponseEntity<List<ChangelogResponse>> getAnnouncements(@RequestParam String boardSlug) {
        return ResponseEntity.ok(changelogService.getAnnouncements(boardSlug));
    }
}
