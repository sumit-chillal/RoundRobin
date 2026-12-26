package com.roundrobin.repository;

import com.roundrobin.domain.Changelog;
import com.roundrobin.domain.ChangelogStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ChangelogRepository extends JpaRepository<Changelog, UUID> {
    List<Changelog> findByBoardIdAndStatusAndPublishedAtIsNotNullOrderByPublishedAtDescCreatedAtDesc(
            UUID boardId,
            ChangelogStatus status
    );

    List<Changelog> findByBoardIdOrderByCreatedAtDesc(UUID boardId);

    List<Changelog> findByStatusAndScheduledAtLessThanEqual(ChangelogStatus status, Instant now);

    boolean existsByBoardIdAndTitleIgnoreCase(UUID boardId, String title);
}
