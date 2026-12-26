package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.BoardMember;
import com.roundrobin.domain.BoardMemberRole;
import com.roundrobin.domain.Changelog;
import com.roundrobin.domain.Comment;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.domain.Vote;
import com.roundrobin.dto.BulkSeedResponse;
import com.roundrobin.repository.BoardMemberRepository;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.ChangelogRepository;
import com.roundrobin.repository.CommentRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.VoteRepository;
import com.roundrobin.util.SlugUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BulkSeedService {

    private final BoardRepository boardRepository;
    private final UserRepository userRepository;
    private final BoardMemberRepository boardMemberRepository;
    private final FeedbackItemRepository feedbackItemRepository;
    private final VoteRepository voteRepository;
    private final CommentRepository commentRepository;
    private final ChangelogRepository changelogRepository;
    private final SentimentClassifier sentimentClassifier;
    private final PasswordEncoder passwordEncoder;

    private record SeedItem(
            String title,
            String description,
            String category,
            FeedbackStatus status,
            int votes,
            int daysAgo,
            String commentText
    ) {
    }

    private record SeedChangelog(
            String version,
            String title,
            String content,
            String authorName,
            int daysAgo
    ) {
    }

    @Transactional
    public BulkSeedResponse seedRealisticData(String boardSlug) {
        String slug = (boardSlug == null || boardSlug.isBlank()) ? "demo-app" : boardSlug.trim().toLowerCase();
        Instant now = Instant.now();

        User admin = userRepository.findByEmailIgnoreCase("admin@roundrobin.local")
                .orElseGet(() -> userRepository.save(User.builder()
                        .email("admin@roundrobin.local")
                        .name("RoundRobin Admin")
                        .passwordHash(passwordEncoder.encode("Admin@123"))
                        .role(UserRole.ADMIN)
                        .createdAt(now.minus(60, ChronoUnit.DAYS))
                        .build()));

        User maya = ensureUser("maya.patel@demo.local", "Maya Patel", "DemoUser@123", now.minus(45, ChronoUnit.DAYS));
        User liam = ensureUser("liam.chen@demo.local", "Liam Chen", "DemoUser@123", now.minus(40, ChronoUnit.DAYS));
        User sofia = ensureUser("sofia.gomez@demo.local", "Sofia Gomez", "DemoUser@123", now.minus(35, ChronoUnit.DAYS));

        Board board = boardRepository.findBySlug(slug)
                .orElseGet(() -> boardRepository.save(Board.builder()
                        .name("Demo App")
                        .slug(slug)
                        .allowAnonymous(true)
                        .whiteLabelEnabled(false)
                        .brandColor("#4F46E5")
                        .defaultLanguage("en")
                        .createdAt(now.minus(60, ChronoUnit.DAYS))
                        .build()));

        ensureMember(board, admin, BoardMemberRole.ADMIN);
        ensureMember(board, maya, BoardMemberRole.MEMBER);

        List<SeedItem> items = List.of(
                new SeedItem("Dark mode support", "Provide a system-aware dark theme toggle across dashboard and public board.", "Feature", FeedbackStatus.PLANNED, 42, 18, "Scheduled for our next design sprint."),
                new SeedItem("Slack webhook notifications", "Post real-time alerts to Slack when new feedback arrives or status changes.", "Integration", FeedbackStatus.IN_PROGRESS, 29, 14, "We are wrapping up OAuth workspace verification."),
                new SeedItem("CSV feedback export", "Export filtered feedback items, sentiment tags, and vote counts to CSV.", "Feature", FeedbackStatus.DONE, 18, 25, "Shipped in v1.1.0!"),
                new SeedItem("Keyboard shortcuts for triage", "Add quick shortcuts to jump between items and update statuses faster.", "UX", FeedbackStatus.NEED_YOUR_OPINION, 15, 2, null),
                new SeedItem("Single Sign-On (SAML / OIDC)", "Enterprise SSO support for seamless team login and role mapping.", "Security", FeedbackStatus.PLANNED, 37, 16, null),
                new SeedItem("Mobile-responsive roadmap widget", "Ensure the embeddable widget drawer scales smoothly on phone viewports.", "Improvement", FeedbackStatus.IN_PROGRESS, 21, 9, null),
                new SeedItem("Linear two-way issue sync", "Sync planned items with Linear issues and update statuses automatically.", "Integration", FeedbackStatus.PLANNED, 33, 12, "High priority for Q1 integrations."),
                new SeedItem("Jira Cloud integration", "Link customer feedback directly to Jira epics and track delivery.", "Integration", FeedbackStatus.NEED_YOUR_OPINION, 26, 7, null),
                new SeedItem("Safari iframe scroll glitch", "Embed modal stops scrolling smoothly on iOS Safari 18.", "Bug", FeedbackStatus.IN_PROGRESS, 19, 3, "Reproduced! Fix is in QA."),
                new SeedItem("Duplicate detection AI suggestions", "Warn users about similar ideas while typing a new feedback title.", "Feature", FeedbackStatus.PLANNED, 44, 11, null),
                new SeedItem("Public voting without page reload", "Optimistically update upvote counters immediately with zero flicker.", "UX", FeedbackStatus.DONE, 31, 30, "Released in v1.0.0."),
                new SeedItem("Export roadmap as PNG / PDF", "One-click presentation export for quarterly stakeholder reviews.", "Feature", FeedbackStatus.NEED_YOUR_OPINION, 14, 5, null),
                new SeedItem("Crash when uploading large avatar PNG", "App throws a 500 error when image exceeds 5MB.", "Bug", FeedbackStatus.DONE, 16, 20, "Patched with size validation and compression."),
                new SeedItem("Two-factor authentication (TOTP)", "Protect admin accounts using authenticator app 2FA codes.", "Security", FeedbackStatus.PLANNED, 28, 15, null),
                new SeedItem("Custom email sender domain (DKIM)", "Send status update emails from feedback@yourdomain.com.", "Improvement", FeedbackStatus.NEED_YOUR_OPINION, 22, 6, null),
                new SeedItem("Emoji reactions on comments", "Let community members react quickly to official team updates.", "UX", FeedbackStatus.NOT_NOW, 7, 40, "Keeping comments focused for now; may revisit later."),
                new SeedItem("Legacy XML API endpoint", "Provide XML serialization alongside JSON for legacy enterprise clients.", "Integration", FeedbackStatus.NOT_NOW, 3, 45, "Out of scope — JSON REST API is our standard."),
                new SeedItem("Weekly digest email for admins", "Summarize top trending ideas and sentiment shifts every Monday.", "Improvement", FeedbackStatus.IN_PROGRESS, 24, 8, null),
                new SeedItem("Audit log for moderation actions", "Track who changed status, merged duplicates, or revoked API keys.", "Security", FeedbackStatus.PLANNED, 20, 10, null),
                new SeedItem("Multi-language Hindi & Spanish UI", "Full i18n coverage across public board, roadmap, and emails.", "Feature", FeedbackStatus.DONE, 35, 22, "Hindi shipped in v1.2.0!"),
                new SeedItem("Slow search with 5k+ items", "Full-text search feels slow and frustrating on large boards.", "Bug", FeedbackStatus.NEED_YOUR_OPINION, 17, 4, null),
                new SeedItem("Zapier Catch Hook templates", "Provide ready-made HMAC verification snippets and Zap templates.", "Integration", FeedbackStatus.DONE, 23, 19, "Live with v1.3.0!")
        );

        int feedbackCreated = 0;
        int commentsCreated = 0;
        int votesCreated = 0;
        List<User> voters = List.of(admin, maya, liam, sofia);

        for (int idx = 0; idx < items.size(); idx++) {
            SeedItem si = items.get(idx);
            String itemSlug = SlugUtils.toSlug(si.title());
            if (feedbackItemRepository.existsByBoardIdAndSlug(board.getId(), itemSlug)) {
                continue;
            }
            Instant created = now.minus(si.daysAgo(), ChronoUnit.DAYS);
            FeedbackItem saved = feedbackItemRepository.save(FeedbackItem.builder()
                    .board(board)
                    .author(voters.get(idx % voters.size()))
                    .title(si.title())
                    .slug(itemSlug)
                    .description(si.description())
                    .category(si.category())
                    .status(si.status())
                    .sentimentTag(sentimentClassifier.classify(si.title(), si.description(), si.category()))
                    .spam(false)
                    .approved(true)
                    .visibleOnRoadmap(true)
                    .voteCount(si.votes())
                    .createdAt(created)
                    .updatedAt(created.plus(1, ChronoUnit.DAYS))
                    .build());
            feedbackCreated++;

            // Seed real authenticated vote rows for the first few voters so completion emails have real recipients
            int voterRows = Math.min(2, voters.size());
            for (int v = 0; v < voterRows; v++) {
                User voter = voters.get((idx + v) % voters.size());
                voteRepository.save(Vote.builder()
                        .feedbackItem(saved)
                        .user(voter)
                        .createdAt(created.plus(v + 1L, ChronoUnit.HOURS))
                        .build());
                votesCreated++;
            }

            if (si.commentText() != null) {
                commentRepository.save(Comment.builder()
                        .feedbackItem(saved)
                        .author(admin)
                        .authorName(admin.getName())
                        .body(si.commentText())
                        .official(true)
                        .createdAt(created.plus(12, ChronoUnit.HOURS))
                        .build());
                commentsCreated++;
            }
        }

        List<SeedChangelog> changelogs = List.of(
                new SeedChangelog("v1.3.0", "Event-Driven Discord & HMAC Webhooks", "Connect Discord Rich Embeds and Zapier Catch Hooks with HMAC-SHA256 signing and automatic 5xx retries.", "RoundRobin Admin", 2),
                new SeedChangelog("v1.2.0", "Multilingual Support (EN/HI) & Embeddable Widget", "Embed our chromeless feedback widget on any site and toggle effortlessly between English and Hindi.", "Maya Patel", 10),
                new SeedChangelog("v1.1.0", "CSV Export & Sentiment Auto-Tagging", "Export board feedback to CSV and automatically classify incoming ideas into Bug, Feature Request, Positive, Negative, or Neutral.", "RoundRobin Admin", 22),
                new SeedChangelog("v1.0.0", "Initial Public Launch of Demo App Feedback Board", "Share ideas, upvote features, comment with your team, and follow our live product roadmap.", "RoundRobin Admin", 35)
        );

        int changelogsCreated = 0;
        for (SeedChangelog sc : changelogs) {
            if (changelogRepository.existsByBoardIdAndTitleIgnoreCase(board.getId(), sc.title())) {
                continue;
            }
            Instant published = now.minus(sc.daysAgo(), ChronoUnit.DAYS);
            changelogRepository.save(Changelog.builder()
                    .board(board)
                    .version(sc.version())
                    .versionTag(sc.version())
                    .authorName(sc.authorName())
                    .title(sc.title())
                    .content(sc.content())
                    .publishedAt(published)
                    .createdAt(published)
                    .build());
            changelogsCreated++;
        }

        log.info("Bulk seed for '{}': {} feedback, {} votes, {} comments, {} changelogs created.",
                slug, feedbackCreated, votesCreated, commentsCreated, changelogsCreated);
        return new BulkSeedResponse(slug, feedbackCreated, changelogsCreated, commentsCreated, votesCreated);
    }

    private User ensureUser(String email, String name, String rawPassword, Instant createdAt) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> userRepository.save(User.builder()
                        .email(email)
                        .name(name)
                        .passwordHash(passwordEncoder.encode(rawPassword))
                        .role(UserRole.USER)
                        .createdAt(createdAt)
                        .build()));
    }

    private void ensureMember(Board board, User user, BoardMemberRole role) {
        if (boardMemberRepository.findByBoardIdAndUserId(board.getId(), user.getId()).isEmpty()) {
            boardMemberRepository.save(BoardMember.builder()
                    .board(board)
                    .user(user)
                    .role(role)
                    .build());
        }
    }
}
