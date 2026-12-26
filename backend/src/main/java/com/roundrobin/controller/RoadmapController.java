package com.roundrobin.controller;

import com.roundrobin.dto.RoadmapResponse;
import com.roundrobin.security.AuthenticatedUser;
import com.roundrobin.service.RoadmapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/roadmap")
@RequiredArgsConstructor
@Tag(name = "Roadmap", description = "Public board roadmap grouped by status")
public class RoadmapController {

    private final RoadmapService roadmapService;

    @GetMapping
    @Operation(summary = "Get roadmap items grouped by PLANNED, IN_PROGRESS, and DONE")
    public ResponseEntity<RoadmapResponse> getRoadmap(
            @RequestParam String boardSlug,
            @RequestHeader(value = "X-Voter-Fingerprint", required = false) String voterFingerprint,
            Authentication authentication
    ) {
        UUID viewerUserId = (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser u) ? u.id() : null;
        return ResponseEntity.ok(roadmapService.getRoadmap(boardSlug, viewerUserId, voterFingerprint));
    }
}
