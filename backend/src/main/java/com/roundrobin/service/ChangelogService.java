package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.Changelog;
import com.roundrobin.domain.ChangelogStatus;
import com.roundrobin.dto.ChangelogResponse;
import com.roundrobin.dto.CreateChangelogRequest;
import com.roundrobin.event.AnnouncementPublishedEvent;
import com.roundrobin.repository.ChangelogRepository;
import com.roundrobin.util.HtmlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChangelogService {

    private final BoardService boardService;
    private final ChangelogRepository changelogRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ChangelogResponse createAnnouncement(CreateChangelogRequest request, String defaultAuthorName) {
        Board board = boardService.resolveBoard(request.boardId(), request.boardSlug());
        String version = trimToNull(request.version());
        String versionTag = trimToNull(request.versionTag());
        String effectiveVersion = version != null ? version : versionTag;
        String effectiveVersionTag = versionTag != null ? versionTag : version;

        String authorName = trimToNull(request.authorName());
        if (authorName == null) {
            authorName = defaultAuthorName;
        }

        String sanitizedContent = HtmlSanitizer.sanitize(request.content());
        if (sanitizedContent == null || sanitizedContent.isBlank()) {
            throw new IllegalArgumentException("Changelog content cannot be empty after sanitization");
        }

        ChangelogStatus status = request.status() != null ? request.status() : ChangelogStatus.PUBLISHED;
        Instant scheduledAt = request.scheduledAt();
        Instant publishedAt = null;
        if (status == ChangelogStatus.SCHEDULED) {
            if (scheduledAt == null) {
                throw new IllegalArgumentException("scheduledAt is required when status is SCHEDULED");
            }
        } else if (status == ChangelogStatus.PUBLISHED) {
            publishedAt = request.publishedAt() != null ? request.publishedAt() : Instant.now();
        }

        Changelog changelog = Changelog.builder()
                .board(board)
                .title(request.title().trim())
                .content(sanitizedContent)
                .version(effectiveVersion)
                .versionTag(effectiveVersionTag)
                .authorName(authorName)
                .status(status)
                .scheduledAt(scheduledAt)
                .labels(trimToNull(request.labels()))
                .publishedAt(publishedAt)
                .build();

        Changelog saved = changelogRepository.save(changelog);
        if (status == ChangelogStatus.PUBLISHED) {
            eventPublisher.publishEvent(new AnnouncementPublishedEvent(
                    board.getId(),
                    board.getName(),
                    board.getSlug(),
                    saved.getId(),
                    saved.getTitle(),
                    saved.getContent()
            ));
        }
        return DtoMapper.toChangelogResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ChangelogResponse> getAnnouncements(String boardSlug) {
        Board board = boardService.getBoardBySlug(boardSlug);
        return changelogRepository
                .findByBoardIdAndStatusAndPublishedAtIsNotNullOrderByPublishedAtDescCreatedAtDesc(
                        board.getId(),
                        ChangelogStatus.PUBLISHED
                )
                .stream()
                .map(DtoMapper::toChangelogResponse)
                .toList();
    }

    @Transactional
    public int publishDueScheduledChangelogs() {
        Instant now = Instant.now();
        List<Changelog> due = changelogRepository.findByStatusAndScheduledAtLessThanEqual(
                ChangelogStatus.SCHEDULED,
                now
        );
        for (Changelog changelog : due) {
            changelog.setStatus(ChangelogStatus.PUBLISHED);
            changelog.setPublishedAt(now);
            Changelog saved = changelogRepository.save(changelog);
            eventPublisher.publishEvent(new AnnouncementPublishedEvent(
                    saved.getBoard().getId(),
                    saved.getBoard().getName(),
                    saved.getBoard().getSlug(),
                    saved.getId(),
                    saved.getTitle(),
                    saved.getContent()
            ));
        }
        return due.size();
    }

    private String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
