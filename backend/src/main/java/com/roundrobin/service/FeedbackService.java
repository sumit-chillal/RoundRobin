package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.dto.CreateFeedbackRequest;
import com.roundrobin.dto.FeedbackItemResponse;
import com.roundrobin.event.FeedbackCreatedEvent;
import com.roundrobin.exception.ForbiddenOperationException;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.security.ApiKeyPrincipal;
import com.roundrobin.security.AuthenticatedUser;
import com.roundrobin.util.HtmlSanitizer;
import com.roundrobin.util.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final BoardService boardService;
    private final FeedbackItemRepository feedbackItemRepository;
    private final UserRepository userRepository;
    private final SentimentClassifier sentimentClassifier;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public FeedbackItemResponse createFeedback(
            CreateFeedbackRequest request,
            AuthenticatedUser userPrincipal,
            ApiKeyPrincipal apiKeyPrincipal
    ) {
        return createFeedbackInternal(request, null, userPrincipal, apiKeyPrincipal);
    }

    @Transactional
    public FeedbackItemResponse createSubIssue(
            UUID parentId,
            CreateFeedbackRequest request,
            AuthenticatedUser userPrincipal,
            ApiKeyPrincipal apiKeyPrincipal
    ) {
        if (parentId == null) {
            throw new IllegalArgumentException("Parent feedback ID is required");
        }
        FeedbackItem parent = feedbackItemRepository.findById(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent feedback item not found: " + parentId));
        if (parent.getParentFeedback() != null) {
            throw new IllegalArgumentException("Maximum sub-issue nesting depth is 1 level; cannot add a sub-issue to a sub-issue");
        }
        if (parent.getStatus() == FeedbackStatus.MERGED) {
            throw new IllegalArgumentException("Cannot add a sub-issue to a merged feedback item");
        }
        return createFeedbackInternal(request, parent, userPrincipal, apiKeyPrincipal);
    }

    @Transactional(readOnly = true)
    public List<FeedbackItemResponse> getSubIssues(UUID parentId, boolean includeUnapproved) {
        if (!feedbackItemRepository.existsById(parentId)) {
            throw new ResourceNotFoundException("Parent feedback item not found: " + parentId);
        }
        List<FeedbackItem> items = includeUnapproved
                ? feedbackItemRepository.findByParentFeedbackIdOrderByCreatedAtAsc(parentId)
                : feedbackItemRepository.findByParentFeedbackIdAndSpamFalseAndApprovedTrueOrderByCreatedAtAsc(parentId);
        return items.stream()
                .map(DtoMapper::toFeedbackResponse)
                .toList();
    }

    private FeedbackItemResponse createFeedbackInternal(
            CreateFeedbackRequest request,
            FeedbackItem parent,
            AuthenticatedUser userPrincipal,
            ApiKeyPrincipal apiKeyPrincipal
    ) {
        Board board;
        User author = null;

        if (parent != null) {
            board = parent.getBoard();
            if (apiKeyPrincipal != null) {
                if (!board.getId().equals(apiKeyPrincipal.boardId())) {
                    throw new ForbiddenOperationException("API key is not authorized for this board");
                }
            } else if (userPrincipal != null) {
                author = userRepository.findById(userPrincipal.id())
                        .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
            } else if (!board.isAllowAnonymous()) {
                throw new ForbiddenOperationException("Anonymous feedback is disabled for this board");
            }
        } else if (apiKeyPrincipal != null) {
            if (request.boardId() == null && (request.boardSlug() == null || request.boardSlug().isBlank())) {
                board = boardService.resolveBoard(apiKeyPrincipal.boardId(), null);
            } else {
                board = boardService.resolveBoard(request.boardId(), request.boardSlug());
                if (!board.getId().equals(apiKeyPrincipal.boardId())) {
                    throw new ForbiddenOperationException("API key is not authorized for this board");
                }
            }
        } else {
            board = boardService.resolveBoard(request.boardId(), request.boardSlug());
            if (userPrincipal != null) {
                author = userRepository.findById(userPrincipal.id())
                        .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
            } else if (!board.isAllowAnonymous()) {
                throw new ForbiddenOperationException("Anonymous feedback is disabled for this board");
            }
        }

        String sanitizedTitle = request.title().trim();
        String sanitizedDescription = HtmlSanitizer.sanitize(request.description());
        if (sanitizedDescription == null || sanitizedDescription.isBlank()) {
            throw new IllegalArgumentException("Description cannot be empty after sanitization");
        }

        String baseSlug = SlugUtils.toSlug(sanitizedTitle);
        String uniqueSlug = generateUniqueFeedbackSlug(board.getId(), baseSlug);
        String category = (request.category() != null && !request.category().isBlank())
                ? request.category().trim()
                : "Feature";
        SentimentTag sentiment = sentimentClassifier.classify(sanitizedTitle, sanitizedDescription, category);

        boolean isAdmin = author != null && author.getRole() == UserRole.ADMIN;
        boolean approved = isAdmin || apiKeyPrincipal != null || !board.isRequireApproval();

        FeedbackItem item = FeedbackItem.builder()
                .board(board)
                .author(author)
                .parentFeedback(parent)
                .title(sanitizedTitle)
                .slug(uniqueSlug)
                .description(sanitizedDescription)
                .category(category)
                .status(FeedbackStatus.NEED_YOUR_OPINION)
                .sentimentTag(sentiment)
                .approved(approved)
                .visibleOnRoadmap(true)
                .spam(false)
                .voteCount(0)
                .build();

        FeedbackItem saved = feedbackItemRepository.save(item);
        if (approved) {
            eventPublisher.publishEvent(new FeedbackCreatedEvent(
                    board.getId(),
                    board.getName(),
                    board.getSlug(),
                    saved.getId(),
                    saved.getSlug(),
                    saved.getTitle(),
                    saved.getDescription(),
                    saved.getCategory(),
                    saved.getSentimentTag(),
                    saved.getVoteCount(),
                    board.getDefaultLanguage()
            ));
        }
        return DtoMapper.toFeedbackResponse(saved, 0L);
    }

    private String generateUniqueFeedbackSlug(UUID boardId, String baseSlug) {
        String candidate = baseSlug;
        int suffix = 2;
        while (feedbackItemRepository.existsByBoardIdAndSlug(boardId, candidate)) {
            candidate = baseSlug + "-" + suffix++;
        }
        return candidate;
    }
}
