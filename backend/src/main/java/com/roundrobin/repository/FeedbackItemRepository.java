package com.roundrobin.repository;

import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeedbackItemRepository extends JpaRepository<FeedbackItem, UUID>, JpaSpecificationExecutor<FeedbackItem> {

    boolean existsByBoardIdAndSlug(UUID boardId, String slug);

    List<FeedbackItem> findByBoardIdAndSpamFalseAndApprovedTrueAndVisibleOnRoadmapTrueAndStatusInOrderByVoteCountDescCreatedAtDesc(
            UUID boardId,
            List<FeedbackStatus> statuses
    );

    List<FeedbackItem> findByBoardIdAndSpamFalse(UUID boardId);

    List<FeedbackItem> findByBoardIdAndSpamFalseAndApprovedFalseOrderByCreatedAtDesc(UUID boardId);

    List<FeedbackItem> findByParentFeedbackIdOrderByCreatedAtAsc(UUID parentFeedbackId);

    List<FeedbackItem> findByParentFeedbackIdAndSpamFalseAndApprovedTrueOrderByCreatedAtAsc(UUID parentFeedbackId);

    long countByParentFeedbackId(UUID parentFeedbackId);

    long countByParentFeedbackIdAndSpamFalseAndApprovedTrue(UUID parentFeedbackId);

    List<FeedbackItem> findByBoardIdOrderByCreatedAtDesc(UUID boardId);

    @Query("SELECT f.createdAt FROM FeedbackItem f WHERE f.board.id = :boardId AND f.spam = false AND f.status <> com.roundrobin.domain.FeedbackStatus.MERGED AND f.createdAt >= :since")
    List<Instant> findFeedbackTimestampsByBoardSince(@Param("boardId") UUID boardId, @Param("since") Instant since);

    Optional<FeedbackItem> findByBoardIdAndSlug(UUID boardId, String slug);

    List<FeedbackItem> findTop5ByBoardIdAndSpamFalseOrderByVoteCountDescCreatedAtDesc(UUID boardId);

    long countByBoardIdAndSpamFalse(UUID boardId);

    @Query(
            value = """
                    SELECT * FROM feedback_items
                    WHERE board_id = :boardId
                      AND is_spam = false
                    ORDER BY (vote_count / POWER(EXTRACT(EPOCH FROM (NOW() - created_at)) / 3600.0 + 2.0, 1.5)) DESC,
                             created_at DESC
                    LIMIT :limit
                    """,
            nativeQuery = true
    )
    List<FeedbackItem> findTrendingPostgres(@Param("boardId") UUID boardId, @Param("limit") int limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM FeedbackItem f WHERE f.id = :id")
    Optional<FeedbackItem> findByIdForUpdate(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE FeedbackItem f SET f.mergedInto = null WHERE f.mergedInto.id = :targetId")
    void clearMergedIntoReferences(@Param("targetId") UUID targetId);

    @Modifying
    @Query("UPDATE FeedbackItem f SET f.parentFeedback = null WHERE f.parentFeedback.id = :parentId")
    void clearParentReferences(@Param("parentId") UUID parentId);

    @Modifying
    @Query("UPDATE FeedbackItem f SET f.assignedTeam = null WHERE f.assignedTeam.id = :teamId")
    void clearAssignedTeamReferences(@Param("teamId") UUID teamId);

    @Query("""
            SELECT f.parentFeedback.id, COUNT(f)
            FROM FeedbackItem f
            WHERE f.board.id = :boardId AND f.parentFeedback IS NOT NULL
            GROUP BY f.parentFeedback.id
            """)
    List<Object[]> countSubIssuesByParentForBoard(@Param("boardId") UUID boardId);
}
