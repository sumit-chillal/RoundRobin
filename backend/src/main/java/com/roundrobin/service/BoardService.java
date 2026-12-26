package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.dto.BoardDetailResponse;
import com.roundrobin.dto.BoardResponse;
import com.roundrobin.dto.CreateBoardRequest;
import com.roundrobin.dto.FeedbackItemResponse;
import com.roundrobin.dto.PageResponse;
import com.roundrobin.exception.ConflictException;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.VoteRepository;
import com.roundrobin.util.SlugUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BoardService {

    private final BoardRepository boardRepository;
    private final FeedbackItemRepository feedbackItemRepository;
    private final VoteRepository voteRepository;

    @Transactional
    public BoardResponse createBoard(CreateBoardRequest request) {
        String customDomain = trimToNull(request.customDomain());
        if (customDomain != null) {
            customDomain = customDomain.toLowerCase(Locale.ROOT);
            if (boardRepository.existsByCustomDomainIgnoreCase(customDomain)) {
                throw new ConflictException("Custom domain is already assigned to another board");
            }
        }

        String baseSlug = (request.slug() != null && !request.slug().isBlank())
                ? SlugUtils.toSlug(request.slug())
                : SlugUtils.toSlug(request.name());
        String uniqueSlug = generateUniqueBoardSlug(baseSlug);

        Board board = Board.builder()
                .name(request.name().trim())
                .slug(uniqueSlug)
                .customDomain(customDomain)
                .allowAnonymous(request.allowAnonymous() == null || request.allowAnonymous())
                .whiteLabelEnabled(Boolean.TRUE.equals(request.whiteLabelEnabled()))
                .requireApproval(Boolean.TRUE.equals(request.requireApproval()))
                .logoUrl(trimToNull(request.logoUrl()))
                .brandColor(request.brandColor() != null && !request.brandColor().isBlank()
                        ? request.brandColor().trim() : "#4F46E5")
                .defaultLanguage(request.defaultLanguage() != null && !request.defaultLanguage().isBlank()
                        ? request.defaultLanguage().trim() : "en")
                .build();

        return DtoMapper.toBoardResponse(boardRepository.save(board));
    }

    @Transactional(readOnly = true)
    public BoardDetailResponse getBoardDetail(
            String slug,
            FeedbackStatus status,
            String category,
            SentimentTag sentiment,
            String query,
            String sort,
            int page,
            int size
    ) {
        return getBoardDetail(slug, status, category, sentiment, query, sort, page, size, null, null);
    }

    @Transactional(readOnly = true)
    public BoardDetailResponse getBoardDetail(
            String slug,
            FeedbackStatus status,
            String category,
            SentimentTag sentiment,
            String query,
            String sort,
            int page,
            int size,
            UUID viewerUserId,
            String viewerFingerprint
    ) {
        Board board = getBoardBySlug(slug);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String normalizedCategory = trimToNull(category);
        String normalizedQuery = trimToNull(query);
        String sortKey = sort == null ? "votes" : sort.trim().toLowerCase(Locale.ROOT);

        Map<UUID, Long> subCounts = loadSubIssueCounts(board.getId());
        PageResponse<FeedbackItemResponse> feedbackPage;
        if ("trending".equals(sortKey)) {
            feedbackPage = loadTrendingPage(board.getId(), status, normalizedCategory, sentiment, normalizedQuery, safePage, safeSize, subCounts, viewerUserId, viewerFingerprint);
        } else {
            Sort springSort = "newest".equals(sortKey)
                    ? Sort.by(Sort.Order.desc("createdAt"))
                    : Sort.by(Sort.Order.desc("voteCount"), Sort.Order.desc("createdAt"));
            Pageable pageable = PageRequest.of(safePage, safeSize, springSort);
            Page<FeedbackItem> result = feedbackItemRepository.findAll(
                    buildFilterSpec(board.getId(), status, normalizedCategory, sentiment, normalizedQuery),
                    pageable
            );
            Set<UUID> votedIds = findVotedIds(result.getContent().stream().map(FeedbackItem::getId).toList(), viewerUserId, viewerFingerprint);
            List<FeedbackItemResponse> content = result.getContent().stream()
                    .map(item -> DtoMapper.toFeedbackResponse(
                            item,
                            subCounts.getOrDefault(item.getId(), 0L),
                            votedIds.contains(item.getId())
                    ))
                    .toList();
            feedbackPage = new PageResponse<>(
                    content,
                    result.getNumber(),
                    result.getSize(),
                    result.getTotalElements(),
                    result.getTotalPages()
            );
        }

        return new BoardDetailResponse(DtoMapper.toBoardResponse(board), feedbackPage);
    }

    @Transactional(readOnly = true)
    public FeedbackItemResponse getFeedbackItemBySlug(String boardSlug, String itemSlug, UUID viewerUserId, String viewerFingerprint) {
        Board board = getBoardBySlug(boardSlug);
        FeedbackItem item = feedbackItemRepository.findByBoardIdAndSlug(board.getId(), itemSlug.trim().toLowerCase(Locale.ROOT))
                .filter(f -> !f.isSpam() && f.isApproved())
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + itemSlug));
        long subIssueCount = feedbackItemRepository.countByParentFeedbackIdAndSpamFalseAndApprovedTrue(item.getId());
        boolean voted = findVotedIds(List.of(item.getId()), viewerUserId, viewerFingerprint).contains(item.getId());
        return DtoMapper.toFeedbackResponse(item, subIssueCount, voted);
    }

    @Transactional(readOnly = true)
    public FeedbackItemResponse getFeedbackItemById(UUID feedbackId, UUID viewerUserId, String viewerFingerprint) {
        FeedbackItem item = feedbackItemRepository.findById(feedbackId)
                .filter(f -> !f.isSpam() && f.isApproved())
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));
        long subIssueCount = feedbackItemRepository.countByParentFeedbackIdAndSpamFalseAndApprovedTrue(item.getId());
        boolean voted = findVotedIds(List.of(item.getId()), viewerUserId, viewerFingerprint).contains(item.getId());
        return DtoMapper.toFeedbackResponse(item, subIssueCount, voted);
    }

    @Transactional(readOnly = true)
    public BoardResponse resolveByHost(String hostHeader) {
        String normalized = normalizeHost(hostHeader);
        if (normalized == null) {
            throw new ResourceNotFoundException("No custom domain header provided");
        }
        Board board = boardRepository.findByCustomDomainIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("No board registered for domain: " + normalized));
        return DtoMapper.toBoardResponse(board);
    }

    @Transactional(readOnly = true)
    public boolean isDomainRegistered(String normalizedDomain) {
        return normalizedDomain != null && boardRepository.existsByCustomDomainIgnoreCase(normalizedDomain);
    }

    public String normalizeHost(String rawHost) {
        if (rawHost == null || rawHost.isBlank()) {
            return null;
        }
        String first = rawHost.split(",")[0].trim().toLowerCase(Locale.ROOT);
        int portIdx = first.indexOf(':');
        String withoutPort = portIdx >= 0 ? first.substring(0, portIdx) : first;
        return withoutPort.isBlank() ? null : withoutPort;
    }

    @Transactional(readOnly = true)
    public Board getBoardBySlug(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException("Board slug is required");
        }
        return boardRepository.findBySlug(slug.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + slug));
    }

    @Transactional(readOnly = true)
    public Board resolveBoard(UUID boardId, String boardSlug) {
        if (boardId != null) {
            return boardRepository.findById(boardId)
                    .orElseThrow(() -> new ResourceNotFoundException("Board not found: " + boardId));
        }
        if (boardSlug != null && !boardSlug.isBlank()) {
            return getBoardBySlug(boardSlug);
        }
        throw new IllegalArgumentException("Either boardId or boardSlug must be provided");
    }

    private PageResponse<FeedbackItemResponse> loadTrendingPage(
            UUID boardId,
            FeedbackStatus status,
            String category,
            SentimentTag sentiment,
            String searchQuery,
            int page,
            int size,
            Map<UUID, Long> subCounts,
            UUID viewerUserId,
            String viewerFingerprint
    ) {
        Instant now = Instant.now();
        List<FeedbackItem> sorted = feedbackItemRepository.findAll(
                        buildFilterSpec(boardId, status, category, sentiment, searchQuery)
                ).stream()
                .sorted(Comparator.comparingDouble((FeedbackItem item) -> trendingScore(item, now)).reversed()
                        .thenComparing(FeedbackItem::getCreatedAt, Comparator.reverseOrder()))
                .toList();

        long total = sorted.size();
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
        int fromIndex = Math.min(page * size, sorted.size());
        int toIndex = Math.min(fromIndex + size, sorted.size());
        List<FeedbackItem> pageItems = sorted.subList(fromIndex, toIndex);
        Set<UUID> votedIds = findVotedIds(pageItems.stream().map(FeedbackItem::getId).toList(), viewerUserId, viewerFingerprint);
        List<FeedbackItemResponse> slice = pageItems.stream()
                .map(item -> DtoMapper.toFeedbackResponse(
                        item,
                        subCounts.getOrDefault(item.getId(), 0L),
                        votedIds.contains(item.getId())
                ))
                .toList();

        return new PageResponse<>(slice, page, size, total, totalPages);
    }

    private Set<UUID> findVotedIds(Collection<UUID> ids, UUID viewerUserId, String viewerFingerprint) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        if (viewerUserId != null) {
            return voteRepository.findVotedFeedbackIdsByUserId(viewerUserId, ids);
        }
        if (viewerFingerprint != null && !viewerFingerprint.isBlank()) {
            return voteRepository.findVotedFeedbackIdsByFingerprint(viewerFingerprint.trim(), ids);
        }
        return Set.of();
    }

    private Specification<FeedbackItem> buildFilterSpec(
            UUID boardId,
            FeedbackStatus status,
            String category,
            SentimentTag sentiment,
            String searchQuery
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("board").get("id"), boardId));
            predicates.add(cb.isFalse(root.get("spam")));
            predicates.add(cb.isTrue(root.get("approved")));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (category != null) {
                predicates.add(cb.equal(cb.lower(root.get("category")), category.toLowerCase(Locale.ROOT)));
            }
            if (sentiment != null) {
                predicates.add(cb.equal(root.get("sentimentTag"), sentiment));
            }
            if (searchQuery != null) {
                String pattern = "%" + searchQuery.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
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

    private double trendingScore(FeedbackItem item, Instant now) {
        long hours = Math.max(Duration.between(item.getCreatedAt(), now).toHours(), 0);
        return (item.getVoteCount() + 1.0) / Math.pow(hours + 2.0, 1.5);
    }

    private String generateUniqueBoardSlug(String baseSlug) {
        String candidate = baseSlug;
        int suffix = 2;
        while (boardRepository.existsBySlug(candidate)) {
            candidate = baseSlug + "-" + suffix++;
        }
        return candidate;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
