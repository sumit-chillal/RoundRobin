package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.dto.FeedbackItemResponse;
import com.roundrobin.dto.RoadmapResponse;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.VoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoadmapService {

    private static final List<FeedbackStatus> ROADMAP_STATUSES = List.of(
            FeedbackStatus.PLANNED,
            FeedbackStatus.IN_PROGRESS,
            FeedbackStatus.DONE
    );

    private final BoardService boardService;
    private final FeedbackItemRepository feedbackItemRepository;
    private final VoteRepository voteRepository;

    @Transactional(readOnly = true)
    public RoadmapResponse getRoadmap(String boardSlug) {
        return getRoadmap(boardSlug, null, null);
    }

    @Transactional(readOnly = true)
    public RoadmapResponse getRoadmap(String boardSlug, UUID viewerUserId, String viewerFingerprint) {
        Board board = boardService.getBoardBySlug(boardSlug);
        List<FeedbackItem> items = feedbackItemRepository
                .findByBoardIdAndSpamFalseAndApprovedTrueAndVisibleOnRoadmapTrueAndStatusInOrderByVoteCountDescCreatedAtDesc(
                        board.getId(),
                        ROADMAP_STATUSES
                );

        Map<UUID, Long> subCounts = new HashMap<>();
        for (Object[] row : feedbackItemRepository.countSubIssuesByParentForBoard(board.getId())) {
            if (row[0] instanceof UUID parentId && row[1] instanceof Number count) {
                subCounts.put(parentId, count.longValue());
            }
        }

        List<UUID> itemIds = items.stream().map(FeedbackItem::getId).toList();
        Set<UUID> votedIds = Set.of();
        if (!itemIds.isEmpty()) {
            if (viewerUserId != null) {
                votedIds = voteRepository.findVotedFeedbackIdsByUserId(viewerUserId, itemIds);
            } else if (viewerFingerprint != null && !viewerFingerprint.isBlank()) {
                votedIds = voteRepository.findVotedFeedbackIdsByFingerprint(viewerFingerprint.trim(), itemIds);
            }
        }
        Set<UUID> finalVoted = votedIds;

        List<FeedbackItemResponse> planned = items.stream()
                .filter(i -> i.getStatus() == FeedbackStatus.PLANNED)
                .map(i -> DtoMapper.toFeedbackResponse(i, subCounts.getOrDefault(i.getId(), 0L), finalVoted.contains(i.getId())))
                .toList();
        List<FeedbackItemResponse> inProgress = items.stream()
                .filter(i -> i.getStatus() == FeedbackStatus.IN_PROGRESS)
                .map(i -> DtoMapper.toFeedbackResponse(i, subCounts.getOrDefault(i.getId(), 0L), finalVoted.contains(i.getId())))
                .toList();
        List<FeedbackItemResponse> completed = items.stream()
                .filter(i -> i.getStatus() == FeedbackStatus.DONE)
                .map(i -> DtoMapper.toFeedbackResponse(i, subCounts.getOrDefault(i.getId(), 0L), finalVoted.contains(i.getId())))
                .toList();

        return new RoadmapResponse(board.getSlug(), planned, inProgress, completed);
    }
}
