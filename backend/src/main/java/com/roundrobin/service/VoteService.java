package com.roundrobin.service;

import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.User;
import com.roundrobin.domain.Vote;
import com.roundrobin.dto.VoteResponse;
import com.roundrobin.exception.ResourceNotFoundException;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.VoteRepository;
import com.roundrobin.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VoteService {

    private final FeedbackItemRepository feedbackItemRepository;
    private final VoteRepository voteRepository;
    private final UserRepository userRepository;

    @Transactional
    public VoteResponse toggleVote(
            UUID feedbackId,
            AuthenticatedUser principal,
            String explicitFingerprint,
            String fallbackClientInfo
    ) {
        FeedbackItem item = feedbackItemRepository.findByIdForUpdate(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback item not found: " + feedbackId));

        boolean voted;
        if (principal != null) {
            Optional<Vote> existing = voteRepository.findByFeedbackItemIdAndUserId(feedbackId, principal.id());
            if (existing.isPresent()) {
                voteRepository.delete(existing.get());
                item.setVoteCount(Math.max(item.getVoteCount() - 1, 0));
                voted = false;
            } else {
                User user = userRepository.findById(principal.id())
                        .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
                voteRepository.save(Vote.builder()
                        .feedbackItem(item)
                        .user(user)
                        .voterFingerprint(null)
                        .build());
                item.setVoteCount(item.getVoteCount() + 1);
                voted = true;
            }
        } else {
            String fingerprint = resolveFingerprint(explicitFingerprint, fallbackClientInfo);
            Optional<Vote> existing = voteRepository.findByFeedbackItemIdAndVoterFingerprint(feedbackId, fingerprint);
            if (existing.isPresent()) {
                voteRepository.delete(existing.get());
                item.setVoteCount(Math.max(item.getVoteCount() - 1, 0));
                voted = false;
            } else {
                voteRepository.save(Vote.builder()
                        .feedbackItem(item)
                        .user(null)
                        .voterFingerprint(fingerprint)
                        .build());
                item.setVoteCount(item.getVoteCount() + 1);
                voted = true;
            }
        }

        FeedbackItem updated = feedbackItemRepository.save(item);
        return new VoteResponse(updated.getId(), voted, updated.getVoteCount());
    }

    private String resolveFingerprint(String explicitFingerprint, String fallbackClientInfo) {
        if (explicitFingerprint != null && !explicitFingerprint.isBlank()) {
            String trimmed = explicitFingerprint.trim();
            return trimmed.length() > 128 ? sha256(trimmed) : trimmed;
        }
        String source = (fallbackClientInfo == null || fallbackClientInfo.isBlank()) ? "anonymous" : fallbackClientInfo;
        return "fp_" + sha256(source).substring(0, 32);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }
}
