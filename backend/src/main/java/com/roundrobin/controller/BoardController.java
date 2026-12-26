package com.roundrobin.controller;

import com.roundrobin.config.OpenApiConfig;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.dto.BoardDetailResponse;
import com.roundrobin.dto.BoardResponse;
import com.roundrobin.dto.CreateBoardRequest;
import com.roundrobin.dto.FeedbackItemResponse;
import com.roundrobin.exception.ForbiddenOperationException;
import com.roundrobin.security.ApiKeyPrincipal;
import com.roundrobin.security.AuthenticatedUser;
import com.roundrobin.service.BoardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Boards", description = "Board creation and public SEO board views")
public class BoardController {

    private final BoardService boardService;

    @PostMapping("/boards")
    @Operation(
            summary = "Create a new feedback board with an auto-generated unique slug",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    )
    public ResponseEntity<BoardResponse> createBoard(@Valid @RequestBody CreateBoardRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(boardService.createBoard(request));
    }

    @GetMapping("/board/resolve")
    @Operation(summary = "Resolve board configuration from incoming Host or X-Forwarded-Host header")
    public ResponseEntity<BoardResponse> resolveBoardByHost(HttpServletRequest request) {
        String forwardedHost = request.getHeader("X-Forwarded-Host");
        String host = (forwardedHost != null && !forwardedHost.isBlank())
                ? forwardedHost
                : request.getHeader(HttpHeaders.HOST);
        return ResponseEntity.ok(boardService.resolveByHost(host));
    }

    @GetMapping("/board/{slug}")
    @Operation(summary = "Get board metadata and paginated feedback items with filtering and sorting")
    public ResponseEntity<BoardDetailResponse> getBoard(
            @PathVariable String slug,
            @Parameter(description = "Optional feedback status filter")
            @RequestParam(required = false) FeedbackStatus status,
            @Parameter(description = "Optional category filter (case-insensitive)")
            @RequestParam(required = false) String category,
            @Parameter(description = "Optional sentiment tag filter")
            @RequestParam(required = false) SentimentTag sentiment,
            @Parameter(description = "Optional search query matching title or description")
            @RequestParam(required = false) String q,
            @Parameter(description = "Sort order: votes, newest, or trending")
            @RequestParam(defaultValue = "votes") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestHeader(value = "X-Voter-Fingerprint", required = false) String voterFingerprint,
            Authentication authentication
    ) {
        if (authentication != null && authentication.getPrincipal() instanceof ApiKeyPrincipal keyPrincipal
                && !keyPrincipal.boardSlug().equalsIgnoreCase(slug)) {
            throw new ForbiddenOperationException("API key is not authorized for board: " + slug);
        }
        UUID viewerUserId = (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser u) ? u.id() : null;
        return ResponseEntity.ok(boardService.getBoardDetail(slug, status, category, sentiment, q, sort, page, size, viewerUserId, voterFingerprint));
    }

    @GetMapping("/board/{slug}/item/{itemSlug}")
    @Operation(summary = "Get a single public feedback item by board slug and item slug")
    public ResponseEntity<FeedbackItemResponse> getBoardItem(
            @PathVariable String slug,
            @PathVariable String itemSlug,
            @RequestHeader(value = "X-Voter-Fingerprint", required = false) String voterFingerprint,
            Authentication authentication
    ) {
        UUID viewerUserId = (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser u) ? u.id() : null;
        return ResponseEntity.ok(boardService.getFeedbackItemBySlug(slug, itemSlug, viewerUserId, voterFingerprint));
    }
}
