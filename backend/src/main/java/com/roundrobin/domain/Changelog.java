package com.roundrobin.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "changelogs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Changelog {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "board_id", nullable = false)
    private Board board;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(length = 40)
    private String version;

    @Column(name = "author_name", length = 120)
    private String authorName;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ChangelogStatus status = ChangelogStatus.PUBLISHED;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(length = 255)
    private String labels;

    @Column(name = "version_tag", length = 40)
    private String versionTag;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (status == null) {
            status = ChangelogStatus.PUBLISHED;
        }
        if (versionTag == null && version != null && !version.isBlank()) {
            versionTag = version;
        } else if (version == null && versionTag != null && !versionTag.isBlank()) {
            version = versionTag;
        }
    }
}
