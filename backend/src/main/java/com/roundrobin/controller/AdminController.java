package com.roundrobin.controller;

import com.roundrobin.config.OpenApiConfig;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.dto.AnalyticsTimeseriesResponse;
import com.roundrobin.dto.ApiKeyCreatedResponse;
import com.roundrobin.dto.ApiKeySummaryResponse;
import com.roundrobin.dto.BoardAnalyticsResponse;
import com.roundrobin.dto.BoardResponse;
import com.roundrobin.dto.BulkSeedResponse;
import com.roundrobin.dto.CreateApiKeyRequest;
import com.roundrobin.dto.CreateWebhookRequest;
import com.roundrobin.dto.FeedbackItemResponse;
import com.roundrobin.dto.InlineUpdateFeedbackRequest;
import com.roundrobin.dto.MergeFeedbackResponse;
import com.roundrobin.dto.PageResponse;
import com.roundrobin.dto.ProjectViewRequest;
import com.roundrobin.dto.ProjectViewResponse;
import com.roundrobin.dto.TeamRequest;
import com.roundrobin.dto.TeamResponse;
import com.roundrobin.dto.ToggleSpamRequest;
import com.roundrobin.dto.ToggleWebhookRequest;
import com.roundrobin.dto.UpdateBoardSettingsRequest;
import com.roundrobin.dto.UpdateFeedbackStatusRequest;
import com.roundrobin.dto.UpdateVisibilityRequest;
import com.roundrobin.dto.WebhookResponse;
import com.roundrobin.dto.WebhookTestResponse;
import com.roundrobin.service.AdminService;
import com.roundrobin.service.BulkSeedService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Admin moderation, analytics, board settings, and API key management")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
public class AdminController {

    private final AdminService adminService;
    private final BulkSeedService bulkSeedService;

    @PatchMapping("/feedback/{id}/status")
    @Operation(summary = "Update a feedback item's status and/or category")
    public ResponseEntity<FeedbackItemResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateFeedbackStatusRequest request
    ) {
        return ResponseEntity.ok(adminService.updateFeedbackStatus(id, request));
    }

    @PatchMapping("/feedback/{id}/inline")
    @Operation(summary = "Inline edit a feedback item (Project Octocat) with optimistic locking via expectedVersion")
    public ResponseEntity<FeedbackItemResponse> inlineUpdate(
            @PathVariable UUID id,
            @Valid @RequestBody InlineUpdateFeedbackRequest request
    ) {
        return ResponseEntity.ok(adminService.inlineUpdateFeedback(id, request));
    }

    @GetMapping("/boards/{id}/moderation-queue")
    @Operation(summary = "List pending unapproved feedback items awaiting moderation")
    public ResponseEntity<List<FeedbackItemResponse>> getModerationQueue(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.getModerationQueue(id));
    }

    @PostMapping("/feedback/{id}/approve")
    @Operation(summary = "Approve a pending feedback item for public board visibility")
    public ResponseEntity<FeedbackItemResponse> approveFeedback(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.approveFeedback(id));
    }

    @PatchMapping("/feedback/{id}/visibility")
    @Operation(summary = "Show or hide a feedback item on the public roadmap")
    public ResponseEntity<FeedbackItemResponse> updateVisibility(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVisibilityRequest request
    ) {
        return ResponseEntity.ok(adminService.updateVisibility(id, request));
    }

    @PostMapping("/feedback/{sourceId}/merge/{targetId}")
    @Operation(summary = "Merge duplicate feedback item into target, deduplicating votes and transferring comments")
    public ResponseEntity<MergeFeedbackResponse> mergeFeedback(
            @PathVariable UUID sourceId,
            @PathVariable UUID targetId
    ) {
        return ResponseEntity.ok(adminService.mergeFeedback(sourceId, targetId));
    }

    @PatchMapping("/feedback/{id}/spam")
    @Operation(summary = "Toggle spam flag on a feedback item (hides from public board)")
    public ResponseEntity<FeedbackItemResponse> toggleSpam(
            @PathVariable UUID id,
            @RequestBody(required = false) ToggleSpamRequest request
    ) {
        return ResponseEntity.ok(adminService.toggleSpam(id, request));
    }

    @DeleteMapping("/feedback/{id}")
    @Operation(summary = "Permanently delete a feedback item (e.g., spam cleanup)")
    public ResponseEntity<Void> deleteFeedback(@PathVariable UUID id) {
        adminService.deleteFeedback(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/seed-bulk")
    @Operation(summary = "Populate realistic bulk seed items, votes, comments, and versioned changelogs (idempotent dev helper)")
    public ResponseEntity<BulkSeedResponse> seedBulk(@RequestParam(defaultValue = "demo-app") String boardSlug) {
        return ResponseEntity.ok(bulkSeedService.seedRealisticData(boardSlug));
    }

    @PatchMapping("/boards/{id}/settings")
    @Operation(summary = "Update board settings including white-label and custom domain")
    public ResponseEntity<BoardResponse> updateBoardSettings(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateBoardSettingsRequest request
    ) {
        return ResponseEntity.ok(adminService.updateBoardSettings(id, request));
    }

    @GetMapping("/boards/{id}/analytics")
    @Operation(summary = "Get board analytics (total, most-voted, time-decay trending, status & sentiment counts)")
    public ResponseEntity<BoardAnalyticsResponse> getBoardAnalytics(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.getBoardAnalytics(id));
    }

    @GetMapping("/boards/{id}/analytics/timeseries")
    @Operation(summary = "Get daily feedback and vote timeseries counts for Recharts AreaChart")
    public ResponseEntity<AnalyticsTimeseriesResponse> getBoardAnalyticsTimeseries(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "30") int days
    ) {
        return ResponseEntity.ok(adminService.getBoardAnalyticsTimeseries(id, days));
    }

    @GetMapping("/boards")
    @Operation(summary = "List all boards for the admin dashboard")
    public ResponseEntity<List<BoardResponse>> listBoards() {
        return ResponseEntity.ok(adminService.listBoards());
    }

    @GetMapping("/boards/{id}/feedback")
    @Operation(summary = "List all feedback items for a board including spam and merged items")
    public ResponseEntity<List<FeedbackItemResponse>> listBoardFeedback(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.listBoardFeedbackForAdmin(id));
    }

    @GetMapping("/boards/{id}/feedback/paged")
    @Operation(summary = "List paginated feedback items for Project Octocat (excluding merged)")
    public ResponseEntity<PageResponse<FeedbackItemResponse>> listBoardFeedbackPaged(
            @PathVariable UUID id,
            @RequestParam(required = false) FeedbackStatus status,
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(adminService.listBoardFeedbackForAdminPaged(id, status, query, page, size));
    }

    @GetMapping("/boards/{id}/api-keys")
    @Operation(summary = "List API keys for a board (prefix and usage metadata only)")
    public ResponseEntity<List<ApiKeySummaryResponse>> listApiKeys(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.listApiKeys(id));
    }

    @PostMapping("/boards/{id}/api-keys")
    @Operation(summary = "Create a board-scoped API key (returns raw key only once)")
    public ResponseEntity<ApiKeyCreatedResponse> createApiKey(
            @PathVariable UUID id,
            @Valid @RequestBody CreateApiKeyRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createApiKey(id, request.name()));
    }

    @DeleteMapping("/api-keys/{keyId}")
    @Operation(summary = "Revoke/deactivate an API key")
    public ResponseEntity<Void> revokeApiKey(@PathVariable UUID keyId) {
        adminService.revokeApiKey(keyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/boards/{id}/webhooks")
    @Operation(summary = "List webhooks configured for a board")
    public ResponseEntity<List<WebhookResponse>> listWebhooks(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.listWebhooks(id));
    }

    @PostMapping("/boards/{id}/webhooks")
    @Operation(summary = "Create a Discord or Generic webhook for a board")
    public ResponseEntity<WebhookResponse> createWebhook(
            @PathVariable UUID id,
            @Valid @RequestBody CreateWebhookRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createWebhook(id, request));
    }

    @PatchMapping("/webhooks/{webhookId}")
    @Operation(summary = "Toggle a webhook active/inactive")
    public ResponseEntity<WebhookResponse> toggleWebhook(
            @PathVariable UUID webhookId,
            @RequestBody(required = false) ToggleWebhookRequest request
    ) {
        return ResponseEntity.ok(adminService.toggleWebhook(webhookId, request));
    }

    @DeleteMapping("/webhooks/{webhookId}")
    @Operation(summary = "Delete a webhook")
    public ResponseEntity<Void> deleteWebhook(@PathVariable UUID webhookId) {
        adminService.deleteWebhook(webhookId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/webhooks/{webhookId}/test")
    @Operation(summary = "Send a test HTTP payload to a configured webhook")
    public ResponseEntity<WebhookTestResponse> testWebhook(@PathVariable UUID webhookId) {
        return ResponseEntity.ok(adminService.testWebhook(webhookId));
    }

    @GetMapping("/boards/{id}/teams")
    @Operation(summary = "List teams configured for a board")
    public ResponseEntity<List<TeamResponse>> listTeams(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.listTeams(id));
    }

    @PostMapping("/boards/{id}/teams")
    @Operation(summary = "Create a team with optional Discord webhook URL and member emails")
    public ResponseEntity<TeamResponse> createTeam(
            @PathVariable UUID id,
            @Valid @RequestBody TeamRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createTeam(id, request));
    }

    @PatchMapping("/boards/{id}/teams/{teamId}")
    @Operation(summary = "Update a team's details")
    public ResponseEntity<TeamResponse> updateTeam(
            @PathVariable UUID id,
            @PathVariable UUID teamId,
            @Valid @RequestBody TeamRequest request
    ) {
        return ResponseEntity.ok(adminService.updateTeam(id, teamId, request));
    }

    @DeleteMapping("/boards/{id}/teams/{teamId}")
    @Operation(summary = "Delete a team (unassigns any feedback referencing it)")
    public ResponseEntity<Void> deleteTeam(@PathVariable UUID id, @PathVariable UUID teamId) {
        adminService.deleteTeam(id, teamId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/boards/{id}/project-views")
    @Operation(summary = "List saved Project Octocat views for a board")
    public ResponseEntity<List<ProjectViewResponse>> listProjectViews(@PathVariable UUID id) {
        return ResponseEntity.ok(adminService.listProjectViews(id));
    }

    @PostMapping("/boards/{id}/project-views")
    @Operation(summary = "Create a saved Project Octocat view (TABLE or BOARD)")
    public ResponseEntity<ProjectViewResponse> createProjectView(
            @PathVariable UUID id,
            @Valid @RequestBody ProjectViewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createProjectView(id, request));
    }

    @PatchMapping("/boards/{id}/project-views/{viewId}")
    @Operation(summary = "Update a saved Project Octocat view")
    public ResponseEntity<ProjectViewResponse> updateProjectView(
            @PathVariable UUID id,
            @PathVariable UUID viewId,
            @Valid @RequestBody ProjectViewRequest request
    ) {
        return ResponseEntity.ok(adminService.updateProjectView(id, viewId, request));
    }

    @DeleteMapping("/boards/{id}/project-views/{viewId}")
    @Operation(summary = "Delete a saved Project Octocat view")
    public ResponseEntity<Void> deleteProjectView(@PathVariable UUID id, @PathVariable UUID viewId) {
        adminService.deleteProjectView(id, viewId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/boards/{id}/export.csv", produces = "text/csv")
    @Operation(summary = "Export board feedback items as CSV including sub-issue count and sentiment")
    public ResponseEntity<String> exportCsv(@PathVariable UUID id) {
        String csv = adminService.exportBoardCsv(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"feedback-export.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
