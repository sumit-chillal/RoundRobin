package com.roundrobin.repository;

import com.roundrobin.domain.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface VoteRepository extends JpaRepository<Vote, UUID> {
    Optional<Vote> findByFeedbackItemIdAndUserId(UUID feedbackItemId, UUID userId);
    Optional<Vote> findByFeedbackItemIdAndVoterFingerprint(UUID feedbackItemId, String voterFingerprint);
    List<Vote> findByFeedbackItemId(UUID feedbackItemId);
    long countByFeedbackItemId(UUID feedbackItemId);

    @Query("SELECT v.feedbackItem.id FROM Vote v WHERE v.user.id = :userId AND v.feedbackItem.id IN :feedbackIds")
    Set<UUID> findVotedFeedbackIdsByUserId(@Param("userId") UUID userId, @Param("feedbackIds") Collection<UUID> feedbackIds);

    @Query("SELECT v.feedbackItem.id FROM Vote v WHERE v.voterFingerprint = :fingerprint AND v.feedbackItem.id IN :feedbackIds")
    Set<UUID> findVotedFeedbackIdsByFingerprint(@Param("fingerprint") String fingerprint, @Param("feedbackIds") Collection<UUID> feedbackIds);

    @Query("SELECT v FROM Vote v JOIN FETCH v.user WHERE v.feedbackItem.id = :feedbackItemId AND v.user IS NOT NULL")
    List<Vote> findAuthenticatedVotersWithUser(@Param("feedbackItemId") UUID feedbackItemId);

    @Query("SELECT v.createdAt FROM Vote v WHERE v.feedbackItem.board.id = :boardId AND v.createdAt >= :since")
    List<Instant> findVoteTimestampsByBoardSince(@Param("boardId") UUID boardId, @Param("since") Instant since);
}
