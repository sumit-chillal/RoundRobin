package com.roundrobin.service;

import com.roundrobin.domain.Comment;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.dto.CommentResponse;
import com.roundrobin.dto.CreateCommentRequest;
import com.roundrobin.exception.ForbiddenOperationException;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.CommentRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final FeedbackItemRepository feedbackItemRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    @Transactional
    public CommentResponse addComment(
            UUID feedbackId,
            CreateCommentRequest request,
            AuthenticatedUser principal
    ) {
        FeedbackItem feedback = feedbackItemRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));

        User author = null;
        String authorName;
        boolean official = false;

        if (principal != null) {
            author = userRepository.findById(principal.id())
                    .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
            authorName = (request.authorName() != null && !request.authorName().isBlank())
                    ? request.authorName().trim()
                    : author.getName();
            official = author.getRole() == UserRole.ADMIN;
        } else {
            if (!feedback.getBoard().isAllowAnonymous()) {
                throw new ForbiddenOperationException("Anonymous comments are disabled for this board");
            }
            authorName = (request.authorName() != null && !request.authorName().isBlank())
                    ? request.authorName().trim()
                    : "Anonymous";
        }

        Comment comment = Comment.builder()
                .feedbackItem(feedback)
                .author(author)
                .authorName(authorName)
                .body(request.body().trim())
                .official(official)
                .build();

        return DtoMapper.toCommentResponse(commentRepository.save(comment));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getComments(UUID feedbackId) {
        if (!feedbackItemRepository.existsById(feedbackId)) {
            throw new ResourceNotFoundException("Feedback item not found: " + feedbackId);
        }
        return commentRepository.findByFeedbackItemIdOrderByCreatedAtAsc(feedbackId).stream()
                .map(DtoMapper::toCommentResponse)
                .toList();
    }
}
