package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.Comment;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.ProjectView;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.domain.Team;
import com.roundrobin.domain.User;
import com.roundrobin.domain.Vote;
import com.roundrobin.domain.Webhook;
import com.roundrobin.dto.AnalyticsTimeseriesPoint;
import com.roundrobin.dto.AnalyticsTimeseriesResponse;
import com.roundrobin.dto.ApiKeyCreatedResponse;
import com.roundrobin.dto.ApiKeySummaryResponse;
import com.roundrobin.dto.BoardAnalyticsResponse;
import com.roundrobin.dto.BoardResponse;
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
import com.roundrobin.event.FeedbackStatusChangedEvent;
import com.roundrobin.event.NotificationRecipient;
import com.roundrobin.event.TeamIssueResolvedEvent;
import com.roundrobin.exception.ConflictException;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.ApiKeyRepository;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.CommentRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.ProjectViewRepository;
import com.roundrobin.repository.TeamRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.VoteRepository;
import com.roundrobin.repository.WebhookRepository;
import com.roundrobin.security.ApiKeyService;
import com.roundrobin.util.HtmlSanitizer;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final BoardRepository boardRepository;
    private final FeedbackItemRepository feedbackItemRepository;
    private final VoteRepository voteRepository;
    private final CommentRepository commentRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final WebhookRepository webhookRepository;
    private final TeamRepository teamRepository;
    private final ProjectViewRepository projectViewRepository;
    private final UserRepository userRepository;
    private final ApiKeyService apiKeyService;
    private final DataSource dataSource;
    private final DiscordWebhookService discordWebhookService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public FeedbackItemResponse updateFeedbackStatus(UUID feedbackId, UpdateFeedbackStatusRequest request) {
        FeedbackItem item = feedbackItemRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));

        if (request.status() == null && (request.category() == null || request.category().isBlank())) {
            throw new IllegalArgumentException("Provide at least status or category to update");
        }
        FeedbackStatus oldStatus = item.getStatus();
        if (request.status() != null) {
            item.setStatus(request.status());
        }
        if (request.category() != null && !request.category().isBlank()) {
            item.setCategory(request.category().trim());
        }
        FeedbackItem saved = feedbackItemRepository.saveAndFlush(item);
        if (request.status() != null && request.status() != oldStatus) {
            publishStatusTransitionEvents(saved, oldStatus);
        }
        long subCount = feedbackItemRepository.countByParentFeedbackId(saved.getId());
        return DtoMapper.toFeedbackResponse(saved, subCount);
    }

    @Transactional
    public FeedbackItemResponse inlineUpdateFeedback(UUID feedbackId, InlineUpdateFeedbackRequest request) {
        FeedbackItem item = feedbackItemRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));

        if (request.expectedVersion() != null && !request.expectedVersion().equals(item.getVersion())) {
            throw new ConflictException("This item was modified by another user (expected version "
                    + request.expectedVersion() + ", current version " + item.getVersion() + ").");
        }

        FeedbackStatus oldStatus = item.getStatus();

        if (request.title() != null && !request.title().isBlank()) {
            item.setTitle(request.title().trim());
        }
        if (request.status() != null) {
            item.setStatus(request.status());
        }
        if (request.category() != null && !request.category().isBlank()) {
            item.setCategory(request.category().trim());
        }
        if (Boolean.TRUE.equals(request.clearAssignee())) {
            item.setAssignee(null);
        } else if (request.assigneeId() != null) {
            User assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assignee user not found: " + request.assigneeId()));
            item.setAssignee(assignee);
        }
        if (Boolean.TRUE.equals(request.clearAssignedTeam())) {
            item.setAssignedTeam(null);
        } else if (request.assignedTeamId() != null) {
            Team team = teamRepository.findById(request.assignedTeamId())
                    .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + request.assignedTeamId()));
            if (!team.getBoard().getId().equals(item.getBoard().getId())) {
                throw new IllegalArgumentException("Assigned team must belong to the same board as the feedback item");
            }
            item.setAssignedTeam(team);
        }
        if (request.labels() != null) {
            item.setLabels(request.labels().isBlank() ? null : request.labels().trim());
        }
        if (request.notes() != null) {
            item.setNotes(request.notes().isBlank() ? null : HtmlSanitizer.sanitize(request.notes()));
        }
        if (request.visibleOnRoadmap() != null) {
            item.setVisibleOnRoadmap(request.visibleOnRoadmap());
        }

        FeedbackItem saved = feedbackItemRepository.saveAndFlush(item);
        if (request.status() != null && request.status() != oldStatus) {
            publishStatusTransitionEvents(saved, oldStatus);
        }
        long subCount = feedbackItemRepository.countByParentFeedbackId(saved.getId());
        return DtoMapper.toFeedbackResponse(saved, subCount);
    }

    @Transactional(readOnly = true)
    public List<FeedbackItemResponse> getModerationQueue(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        return feedbackItemRepository.findByBoardIdAndSpamFalseAndApprovedFalseOrderByCreatedAtDesc(boardId).stream()
                .map(DtoMapper::toFeedbackResponse)
                .toList();
    }

    @Transactional
    public FeedbackItemResponse approveFeedback(UUID feedbackId) {
        FeedbackItem item = feedbackItemRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));
        item.setApproved(true);
        FeedbackItem saved = feedbackItemRepository.save(item);
        long subCount = feedbackItemRepository.countByParentFeedbackId(saved.getId());
        return DtoMapper.toFeedbackResponse(saved, subCount);
    }

    @Transactional
    public FeedbackItemResponse updateVisibility(UUID feedbackId, UpdateVisibilityRequest request) {
        FeedbackItem item = feedbackItemRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));
        item.setVisibleOnRoadmap(Boolean.TRUE.equals(request.visibleOnRoadmap()));
        FeedbackItem saved = feedbackItemRepository.save(item);
        long subCount = feedbackItemRepository.countByParentFeedbackId(saved.getId());
        return DtoMapper.toFeedbackResponse(saved, subCount);
    }

    @Transactional
    public void deleteFeedback(UUID feedbackId) {
        FeedbackItem item = feedbackItemRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));
        feedbackItemRepository.clearMergedIntoReferences(feedbackId);
        feedbackItemRepository.clearParentReferences(feedbackId);
        feedbackItemRepository.delete(item);
    }

    @Transactional
    public MergeFeedbackResponse mergeFeedback(UUID sourceId, UUID targetId) {
        if (sourceId.equals(targetId)) {
            throw new IllegalArgumentException("Cannot merge a feedback item into itself");
        }

        // Lock in deterministic order to avoid deadlocks under concurrent merges
        UUID firstId = sourceId.compareTo(targetId) < 0 ? sourceId : targetId;
        UUID secondId = sourceId.compareTo(targetId) < 0 ? targetId : sourceId;
        feedbackItemRepository.findByIdForUpdate(firstId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + firstId));
        feedbackItemRepository.findByIdForUpdate(secondId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + secondId));

        FeedbackItem source = feedbackItemRepository.findById(sourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Source feedback item not found: " + sourceId));
        FeedbackItem target = feedbackItemRepository.findById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("Target feedback item not found: " + targetId));

        if (!source.getBoard().getId().equals(target.getBoard().getId())) {
            throw new IllegalArgumentException("Cannot merge feedback items across different boards");
        }
        if (source.getStatus() == FeedbackStatus.MERGED) {
            throw new ConflictException("Source feedback item is already merged");
        }
        if (target.getStatus() == FeedbackStatus.MERGED) {
            throw new ConflictException("Cannot merge into a feedback item that is already merged");
        }

        // Re-parent any sub-issues from source to target (respecting 1-level nesting guardrail)
        List<FeedbackItem> sourceSubIssues = feedbackItemRepository.findByParentFeedbackIdOrderByCreatedAtAsc(sourceId);
        if (!sourceSubIssues.isEmpty() && target.getParentFeedback() != null) {
            throw new IllegalArgumentException("Cannot merge an item with sub-issues into another sub-issue (max 1 nesting level)");
        }
        for (FeedbackItem sub : sourceSubIssues) {
            sub.setParentFeedback(target);
            feedbackItemRepository.save(sub);
        }

        List<Vote> targetVotes = voteRepository.findByFeedbackItemId(targetId);
        Set<UUID> targetUserIds = new HashSet<>();
        Set<String> targetFingerprints = new HashSet<>();
        for (Vote v : targetVotes) {
            if (v.getUser() != null) {
                targetUserIds.add(v.getUser().getId());
            }
            if (v.getVoterFingerprint() != null && !v.getVoterFingerprint().isBlank()) {
                targetFingerprints.add(v.getVoterFingerprint());
            }
        }

        List<Vote> sourceVotes = voteRepository.findByFeedbackItemId(sourceId);
        int transferredVotes = 0;
        int deduplicatedVotes = 0;
        for (Vote v : sourceVotes) {
            boolean duplicateUser = v.getUser() != null && targetUserIds.contains(v.getUser().getId());
            boolean duplicateFingerprint = v.getVoterFingerprint() != null
                    && !v.getVoterFingerprint().isBlank()
                    && targetFingerprints.contains(v.getVoterFingerprint());
            if (duplicateUser || duplicateFingerprint) {
                voteRepository.delete(v);
                deduplicatedVotes++;
            } else {
                v.setFeedbackItem(target);
                voteRepository.save(v);
                if (v.getUser() != null) {
                    targetUserIds.add(v.getUser().getId());
                }
                if (v.getVoterFingerprint() != null && !v.getVoterFingerprint().isBlank()) {
                    targetFingerprints.add(v.getVoterFingerprint());
                }
                transferredVotes++;
            }
        }
        voteRepository.flush();

        List<Comment> sourceComments = commentRepository.findByFeedbackItemIdOrderByCreatedAtAsc(sourceId);
        for (Comment comment : sourceComments) {
            comment.setFeedbackItem(target);
            commentRepository.save(comment);
        }

        long recalculatedVotes = voteRepository.countByFeedbackItemId(targetId);
        target.setVoteCount(Math.toIntExact(recalculatedVotes));
        source.setStatus(FeedbackStatus.MERGED);
        source.setMergedInto(target);
        source.setVoteCount(0);

        FeedbackItem savedTarget = feedbackItemRepository.saveAndFlush(target);
        FeedbackItem savedSource = feedbackItemRepository.saveAndFlush(source);
        long targetSubCount = feedbackItemRepository.countByParentFeedbackId(targetId);

        return new MergeFeedbackResponse(
                DtoMapper.toFeedbackResponse(savedSource, 0L),
                DtoMapper.toFeedbackResponse(savedTarget, targetSubCount),
                transferredVotes,
                deduplicatedVotes,
                sourceComments.size()
        );
    }

    @Transactional
    public FeedbackItemResponse toggleSpam(UUID feedbackId, ToggleSpamRequest request) {
        FeedbackItem item = feedbackItemRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));
        boolean nextSpam = (request != null && request.isSpam() != null)
                ? request.isSpam()
                : !item.isSpam();
        item.setSpam(nextSpam);
        FeedbackItem saved = feedbackItemRepository.save(item);
        return DtoMapper.toFeedbackResponse(saved, feedbackItemRepository.countByParentFeedbackId(saved.getId()));
    }

    @Transactional
    public BoardResponse updateBoardSettings(UUID boardId, UpdateBoardSettingsRequest request) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));

        if (request.allowAnonymous() != null) {
            board.setAllowAnonymous(request.allowAnonymous());
        }
        if (request.whiteLabelEnabled() != null) {
            board.setWhiteLabelEnabled(request.whiteLabelEnabled());
        }
        if (request.requireApproval() != null) {
            board.setRequireApproval(request.requireApproval());
        }
        if (request.logoUrl() != null) {
            board.setLogoUrl(request.logoUrl().isBlank() ? null : request.logoUrl().trim());
        }
        if (request.brandColor() != null && !request.brandColor().isBlank()) {
            board.setBrandColor(request.brandColor().trim());
        }
        if (request.defaultLanguage() != null && !request.defaultLanguage().isBlank()) {
            board.setDefaultLanguage(request.defaultLanguage().trim());
        }
        if (request.customDomain() != null) {
            String normalized = request.customDomain().trim().toLowerCase(Locale.ROOT);
            if (normalized.isEmpty()) {
                board.setCustomDomain(null);
            } else {
                if (boardRepository.existsByCustomDomainIgnoreCaseAndIdNot(normalized, boardId)) {
                    throw new ConflictException("Custom domain is already assigned to another board");
                }
                board.setCustomDomain(normalized);
            }
        }

        return DtoMapper.toBoardResponse(boardRepository.save(board));
    }

    @Transactional(readOnly = true)
    public BoardAnalyticsResponse getBoardAnalytics(UUID boardId) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));

        List<FeedbackItem> items = feedbackItemRepository.findByBoardIdAndSpamFalse(boardId);
        long totalFeedback = items.size();
        Map<UUID, Long> subCounts = loadSubIssueCounts(boardId);

        List<FeedbackItemResponse> mostVoted = feedbackItemRepository
                .findTop5ByBoardIdAndSpamFalseOrderByVoteCountDescCreatedAtDesc(boardId)
                .stream()
                .map(i -> DtoMapper.toFeedbackResponse(i, subCounts.getOrDefault(i.getId(), 0L)))
                .toList();

        List<FeedbackItemResponse> trending = loadTrendingItems(boardId, items, 5).stream()
                .map(i -> DtoMapper.toFeedbackResponse(i, subCounts.getOrDefault(i.getId(), 0L)))
                .toList();

        Map<String, Long> countsByStatus = new LinkedHashMap<>();
        for (FeedbackStatus status : FeedbackStatus.values()) {
            countsByStatus.put(status.name(), 0L);
        }
        Map<String, Long> countsBySentiment = new LinkedHashMap<>();
        for (SentimentTag tag : SentimentTag.values()) {
            countsBySentiment.put(tag.name(), 0L);
        }

        for (FeedbackItem item : items) {
            countsByStatus.computeIfPresent(item.getStatus().name(), (k, v) -> v + 1);
            if (item.getSentimentTag() != null) {
                countsBySentiment.computeIfPresent(item.getSentimentTag().name(), (k, v) -> v + 1);
            }
        }

        return new BoardAnalyticsResponse(
                board.getId(),
                board.getSlug(),
                totalFeedback,
                mostVoted,
                trending,
                countsByStatus,
                countsBySentiment
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsTimeseriesResponse getBoardAnalyticsTimeseries(UUID boardId, int days) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));
        int safeDays = Math.min(Math.max(days, 1), 90);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate startDate = today.minusDays(safeDays - 1L);
        Instant since = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);

        Map<LocalDate, Long> feedbackByDay = new LinkedHashMap<>();
        Map<LocalDate, Long> votesByDay = new LinkedHashMap<>();
        for (int i = 0; i < safeDays; i++) {
            LocalDate d = startDate.plusDays(i);
            feedbackByDay.put(d, 0L);
            votesByDay.put(d, 0L);
        }

        for (Instant ts : feedbackItemRepository.findFeedbackTimestampsByBoardSince(boardId, since)) {
            LocalDate d = ts.atZone(ZoneOffset.UTC).toLocalDate();
            if (feedbackByDay.containsKey(d)) {
                feedbackByDay.put(d, feedbackByDay.get(d) + 1);
            }
        }
        for (Instant ts : voteRepository.findVoteTimestampsByBoardSince(boardId, since)) {
            LocalDate d = ts.atZone(ZoneOffset.UTC).toLocalDate();
            if (votesByDay.containsKey(d)) {
                votesByDay.put(d, votesByDay.get(d) + 1);
            }
        }

        List<AnalyticsTimeseriesPoint> points = new ArrayList<>(safeDays);
        for (LocalDate d : feedbackByDay.keySet()) {
            points.add(new AnalyticsTimeseriesPoint(d.toString(), feedbackByDay.get(d), votesByDay.get(d)));
        }
        return new AnalyticsTimeseriesResponse(board.getId(), board.getSlug(), safeDays, points);
    }

    @Transactional(readOnly = true)
    public List<BoardResponse> listBoards() {
        return boardRepository.findAll(Sort.by(Sort.Order.desc("createdAt"))).stream()
                .map(DtoMapper::toBoardResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackItemResponse> listBoardFeedbackForAdmin(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        Map<UUID, Long> subCounts = loadSubIssueCounts(boardId);
        return feedbackItemRepository.findByBoardIdOrderByCreatedAtDesc(boardId).stream()
                .map(i -> DtoMapper.toFeedbackResponse(i, subCounts.getOrDefault(i.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<FeedbackItemResponse> listBoardFeedbackForAdminPaged(
            UUID boardId,
            FeedbackStatus status,
            String searchQuery,
            int page,
            int size
    ) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String trimmedQuery = trimToNull(searchQuery);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Order.desc("createdAt")));

        Specification<FeedbackItem> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("board").get("id"), boardId));
            predicates.add(cb.notEqual(root.get("status"), FeedbackStatus.MERGED));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (trimmedQuery != null) {
                String pattern = "%" + trimmedQuery.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("labels")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Map<UUID, Long> subCounts = loadSubIssueCounts(boardId);
        Page<FeedbackItem> result = feedbackItemRepository.findAll(spec, pageable);
        List<FeedbackItemResponse> content = result.getContent().stream()
                .map(i -> DtoMapper.toFeedbackResponse(i, subCounts.getOrDefault(i.getId(), 0L)))
                .toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    // ---- Team CRUD (for issue resolution broadcasts) ----

    @Transactional(readOnly = true)
    public List<TeamResponse> listTeams(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        return teamRepository.findByBoardIdOrderByNameAsc(boardId).stream()
                .map(this::toTeamResponse)
                .toList();
    }

    @Transactional
    public TeamResponse createTeam(UUID boardId, TeamRequest request) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));
        validateOptionalWebhookUrl(request.discordWebhookUrl());
        Team team = Team.builder()
                .board(board)
                .name(request.name().trim())
                .discordWebhookUrl(trimToNull(request.discordWebhookUrl()))
                .memberEmails(trimToNull(request.memberEmails()))
                .build();
        return toTeamResponse(teamRepository.save(team));
    }

    @Transactional
    public TeamResponse updateTeam(UUID boardId, UUID teamId, TeamRequest request) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + teamId));
        if (!team.getBoard().getId().equals(boardId)) {
            throw new ResourceNotFoundException("Team not found on board: " + teamId);
        }
        validateOptionalWebhookUrl(request.discordWebhookUrl());
        if (request.name() != null && !request.name().isBlank()) {
            team.setName(request.name().trim());
        }
        team.setDiscordWebhookUrl(trimToNull(request.discordWebhookUrl()));
        team.setMemberEmails(trimToNull(request.memberEmails()));
        return toTeamResponse(teamRepository.save(team));
    }

    @Transactional
    public void deleteTeam(UUID boardId, UUID teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + teamId));
        if (!team.getBoard().getId().equals(boardId)) {
            throw new ResourceNotFoundException("Team not found on board: " + teamId);
        }
        feedbackItemRepository.clearAssignedTeamReferences(teamId);
        teamRepository.delete(team);
    }

    // ---- Project Octocat Saved Views CRUD ----

    @Transactional(readOnly = true)
    public List<ProjectViewResponse> listProjectViews(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        return projectViewRepository.findByBoardIdOrderByCreatedAtAsc(boardId).stream()
                .map(this::toProjectViewResponse)
                .toList();
    }

    @Transactional
    public ProjectViewResponse createProjectView(UUID boardId, ProjectViewRequest request) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));
        ProjectView view = ProjectView.builder()
                .board(board)
                .name(request.name().trim())
                .viewType(request.viewType())
                .configJson(request.configJson() == null || request.configJson().isBlank()
                        ? "{}" : request.configJson().trim())
                .build();
        return toProjectViewResponse(projectViewRepository.save(view));
    }

    @Transactional
    public ProjectViewResponse updateProjectView(UUID boardId, UUID viewId, ProjectViewRequest request) {
        ProjectView view = projectViewRepository.findById(viewId)
                .orElseThrow(() -> new ResourceNotFoundException("Project view not found: " + viewId));
        if (!view.getBoard().getId().equals(boardId)) {
            throw new ResourceNotFoundException("Project view not found on board: " + viewId);
        }
        if (request.name() != null && !request.name().isBlank()) {
            view.setName(request.name().trim());
        }
        if (request.viewType() != null) {
            view.setViewType(request.viewType());
        }
        if (request.configJson() != null) {
            view.setConfigJson(request.configJson().isBlank() ? "{}" : request.configJson().trim());
        }
        return toProjectViewResponse(projectViewRepository.save(view));
    }

    @Transactional
    public void deleteProjectView(UUID boardId, UUID viewId) {
        ProjectView view = projectViewRepository.findById(viewId)
                .orElseThrow(() -> new ResourceNotFoundException("Project view not found: " + viewId));
        if (!view.getBoard().getId().equals(boardId)) {
            throw new ResourceNotFoundException("Project view not found on board: " + viewId);
        }
        projectViewRepository.delete(view);
    }

    // ---- CSV Export ----

    @Transactional(readOnly = true)
    public String exportBoardCsv(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        Map<UUID, Long> subCounts = loadSubIssueCounts(boardId);
        List<FeedbackItem> items = feedbackItemRepository.findByBoardIdOrderByCreatedAtDesc(boardId);
        StringBuilder sb = new StringBuilder();
        sb.append("id,title,status,category,sentiment,votes,sub_issue_count,labels,assignee,team,approved,visible_on_roadmap,created_at\n");
        for (FeedbackItem item : items) {
            long subCount = subCounts.getOrDefault(item.getId(), 0L);
            sb.append(csvEscape(item.getId().toString())).append(',')
                    .append(csvEscape(item.getTitle())).append(',')
                    .append(csvEscape(item.getStatus().name())).append(',')
                    .append(csvEscape(item.getCategory())).append(',')
                    .append(csvEscape(item.getSentimentTag() != null ? item.getSentimentTag().name() : "")).append(',')
                    .append(item.getVoteCount()).append(',')
                    .append(subCount).append(',')
                    .append(csvEscape(item.getLabels())).append(',')
                    .append(csvEscape(item.getAssignee() != null ? item.getAssignee().getName() : "")).append(',')
                    .append(csvEscape(item.getAssignedTeam() != null ? item.getAssignedTeam().getName() : "")).append(',')
                    .append(item.isApproved()).append(',')
                    .append(item.isVisibleOnRoadmap()).append(',')
                    .append(csvEscape(item.getCreatedAt() != null ? item.getCreatedAt().toString() : ""))
                    .append('\n');
        }
        return sb.toString();
    }

    // ---- API Keys & Webhooks ----

    @Transactional(readOnly = true)
    public List<ApiKeySummaryResponse> listApiKeys(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        return apiKeyRepository.findByBoardIdOrderByCreatedAtDesc(boardId).stream()
                .map(k -> new ApiKeySummaryResponse(
                        k.getId(),
                        k.getBoard().getId(),
                        k.getName(),
                        k.getKeyPrefix(),
                        k.isActive(),
                        k.getCreatedAt(),
                        k.getLastUsedAt()
                ))
                .toList();
    }

    @Transactional
    public ApiKeyCreatedResponse createApiKey(UUID boardId, String name) {
        return apiKeyService.createKey(boardId, name);
    }

    @Transactional
    public void revokeApiKey(UUID keyId) {
        apiKeyService.revokeKey(keyId);
    }

    @Transactional(readOnly = true)
    public List<WebhookResponse> listWebhooks(UUID boardId) {
        if (!boardRepository.existsById(boardId)) {
            throw new ResourceNotFoundException("Board not found: " + boardId);
        }
        return webhookRepository.findByBoardIdOrderByCreatedAtDesc(boardId).stream()
                .map(this::toWebhookResponse)
                .toList();
    }

    @Transactional
    public WebhookResponse createWebhook(UUID boardId, CreateWebhookRequest request) {
        Board board = boardRepository.findById(boardId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));
        String targetUrl = request.targetUrl().trim();
        if (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://")) {
            throw new IllegalArgumentException("Webhook targetUrl must start with http:// or https://");
        }
        Webhook saved = webhookRepository.save(Webhook.builder()
                .board(board)
                .name(request.name().trim())
                .targetUrl(targetUrl)
                .channelType(request.channelType())
                .events(request.events().trim())
                .secret(request.secret() == null || request.secret().isBlank() ? null : request.secret().trim())
                .active(true)
                .build());
        return toWebhookResponse(saved);
    }

    @Transactional
    public WebhookResponse toggleWebhook(UUID webhookId, ToggleWebhookRequest request) {
        Webhook webhook = webhookRepository.findById(webhookId)
                .orElseThrow(() -> new ResourceNotFoundException("Webhook not found: " + webhookId));
        boolean next = (request != null && request.active() != null) ? request.active() : !webhook.isActive();
        webhook.setActive(next);
        return toWebhookResponse(webhookRepository.save(webhook));
    }

    @Transactional
    public void deleteWebhook(UUID webhookId) {
        if (!webhookRepository.existsById(webhookId)) {
            throw new ResourceNotFoundException("Webhook not found: " + webhookId);
        }
        webhookRepository.deleteById(webhookId);
    }

    @Transactional(readOnly = true)
    public WebhookTestResponse testWebhook(UUID webhookId) {
        Webhook webhook = webhookRepository.findById(webhookId)
                .orElseThrow(() -> new ResourceNotFoundException("Webhook not found: " + webhookId));
        return discordWebhookService.sendTestMessage(webhook);
    }

    private void publishStatusTransitionEvents(FeedbackItem saved, FeedbackStatus oldStatus) {
        String authorEmail = saved.getAuthor() != null ? saved.getAuthor().getEmail() : null;
        String authorName = saved.getAuthor() != null ? saved.getAuthor().getName() : null;
        List<NotificationRecipient> completionRecipients = List.of();
        if (saved.getStatus() == FeedbackStatus.DONE) {
            Map<String, NotificationRecipient> unique = new LinkedHashMap<>();
            if (authorEmail != null && !authorEmail.isBlank()) {
                String key = authorEmail.trim().toLowerCase(Locale.ROOT);
                unique.put(key, new NotificationRecipient(key, authorName));
            }
            for (Vote vote : voteRepository.findAuthenticatedVotersWithUser(saved.getId())) {
                String voterEmail = vote.getUser().getEmail();
                if (voterEmail != null && !voterEmail.isBlank()) {
                    String key = voterEmail.trim().toLowerCase(Locale.ROOT);
                    unique.putIfAbsent(key, new NotificationRecipient(key, vote.getUser().getName()));
                }
            }
            completionRecipients = List.copyOf(unique.values());
        }

        eventPublisher.publishEvent(new FeedbackStatusChangedEvent(
                saved.getBoard().getId(),
                saved.getBoard().getName(),
                saved.getBoard().getSlug(),
                saved.getId(),
                saved.getSlug(),
                saved.getTitle(),
                saved.getDescription(),
                saved.getCategory(),
                saved.getSentimentTag(),
                saved.getVoteCount(),
                oldStatus,
                saved.getStatus(),
                authorEmail,
                authorName,
                saved.getBoard().getDefaultLanguage(),
                completionRecipients
        ));

        if (saved.getStatus() == FeedbackStatus.DONE && saved.getAssignedTeam() != null) {
            Team team = saved.getAssignedTeam();
            eventPublisher.publishEvent(new TeamIssueResolvedEvent(
                    saved.getBoard().getId(),
                    saved.getBoard().getName(),
                    saved.getBoard().getSlug(),
                    saved.getId(),
                    saved.getSlug(),
                    saved.getTitle(),
                    saved.getDescription(),
                    saved.getCategory(),
                    saved.getSentimentTag(),
                    saved.getVoteCount(),
                    team.getName(),
                    team.getDiscordWebhookUrl(),
                    team.getMemberEmails(),
                    completionRecipients,
                    saved.getBoard().getDefaultLanguage()
            ));
        }
    }

    private TeamResponse toTeamResponse(Team t) {
        return new TeamResponse(
                t.getId(),
                t.getBoard().getId(),
                t.getName(),
                t.getDiscordWebhookUrl(),
                t.getMemberEmails(),
                t.getCreatedAt()
        );
    }

    private ProjectViewResponse toProjectViewResponse(ProjectView v) {
        return new ProjectViewResponse(
                v.getId(),
                v.getBoard().getId(),
                v.getName(),
                v.getViewType(),
                v.getConfigJson(),
                v.getCreatedAt()
        );
    }

    private WebhookResponse toWebhookResponse(Webhook w) {
        return new WebhookResponse(
                w.getId(),
                w.getBoard().getId(),
                w.getName(),
                w.getTargetUrl(),
                w.getChannelType(),
                w.getEvents(),
                w.getSecret() != null && !w.getSecret().isBlank(),
                w.isActive(),
                w.getCreatedAt()
        );
    }

    private Map<UUID, Long> loadSubIssueCounts(UUID boardId) {
        Map<UUID, Long> map = new HashMap<>();
        for (Object[] row : feedbackItemRepository.countSubIssuesByParentForBoard(boardId)) {
            if (row[0] instanceof UUID parentId && row[1] instanceof Number count) {
                map.put(parentId, count.longValue());
            }
        }
        return map;
    }

    private List<FeedbackItem> loadTrendingItems(UUID boardId, List<FeedbackItem> items, int limit) {
        if (isPostgreSql()) {
            return feedbackItemRepository.findTrendingPostgres(boardId, limit);
        }
        Instant now = Instant.now();
        return items.stream()
                .sorted(Comparator.comparingDouble((FeedbackItem item) -> timeDecayScore(item, now)).reversed()
                        .thenComparing(FeedbackItem::getCreatedAt, Comparator.reverseOrder()))
                .limit(limit)
                .toList();
    }

    private double timeDecayScore(FeedbackItem item, Instant now) {
        double hours = Math.max(Duration.between(item.getCreatedAt(), now).toSeconds() / 3600.0, 0.0);
        return item.getVoteCount() / Math.pow(hours + 2.0, 1.5);
    }

    private boolean isPostgreSql() {
        try (Connection connection = dataSource.getConnection()) {
            String product = connection.getMetaData().getDatabaseProductName();
            return product != null && product.toLowerCase(Locale.ROOT).contains("postgresql");
        } catch (SQLException ex) {
            return false;
        }
    }

    private void validateOptionalWebhookUrl(String url) {
        if (url != null && !url.isBlank()) {
            String trimmed = url.trim();
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                throw new IllegalArgumentException("Discord webhook URL must start with http:// or https://");
            }
        }
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String csvEscape(String raw) {
        if (raw == null) {
            return "";
        }
        String escaped = raw.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
