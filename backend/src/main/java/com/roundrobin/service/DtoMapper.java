package com.roundrobin.service;

import com.roundrobin.domain.Board;
import com.roundrobin.domain.Changelog;
import com.roundrobin.domain.Comment;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.User;
import com.roundrobin.dto.BoardResponse;
import com.roundrobin.dto.ChangelogResponse;
import com.roundrobin.dto.CommentResponse;
import com.roundrobin.dto.FeedbackItemResponse;
import com.roundrobin.dto.UserSummaryResponse;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static UserSummaryResponse toUserSummary(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getRole()
        );
    }

    public static BoardResponse toBoardResponse(Board board) {
        return new BoardResponse(
                board.getId(),
                board.getName(),
                board.getSlug(),
                board.getCustomDomain(),
                board.isAllowAnonymous(),
                board.isWhiteLabelEnabled(),
                board.isRequireApproval(),
                board.getLogoUrl(),
                board.getBrandColor(),
                board.getDefaultLanguage(),
                board.getCreatedAt()
        );
    }

    public static FeedbackItemResponse toFeedbackResponse(FeedbackItem item) {
        return toFeedbackResponse(item, 0L, false);
    }

    public static FeedbackItemResponse toFeedbackResponse(FeedbackItem item, long subIssueCount) {
        return toFeedbackResponse(item, subIssueCount, false);
    }

    public static FeedbackItemResponse toFeedbackResponse(FeedbackItem item, long subIssueCount, boolean votedByCurrentUser) {
        return new FeedbackItemResponse(
                item.getId(),
                item.getBoard().getId(),
                item.getBoard().getSlug(),
                item.getAuthor() != null ? item.getAuthor().getId() : null,
                item.getTitle(),
                item.getSlug(),
                item.getDescription(),
                item.getCategory(),
                item.getStatus(),
                item.getSentimentTag(),
                item.getMergedInto() != null ? item.getMergedInto().getId() : null,
                item.getParentFeedback() != null ? item.getParentFeedback().getId() : null,
                item.getAssignedTeam() != null ? item.getAssignedTeam().getId() : null,
                item.getAssignedTeam() != null ? item.getAssignedTeam().getName() : null,
                item.getAssignee() != null ? item.getAssignee().getId() : null,
                item.getAssignee() != null ? item.getAssignee().getName() : null,
                item.getNotes(),
                item.getLabels(),
                item.isApproved(),
                item.isVisibleOnRoadmap(),
                item.getVersion(),
                subIssueCount,
                item.isSpam(),
                item.getVoteCount(),
                votedByCurrentUser,
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    public static CommentResponse toCommentResponse(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getFeedbackItem().getId(),
                comment.getAuthor() != null ? comment.getAuthor().getId() : null,
                comment.getAuthorName(),
                comment.getBody(),
                comment.isOfficial(),
                comment.getCreatedAt()
        );
    }

    public static ChangelogResponse toChangelogResponse(Changelog changelog) {
        String effectiveVersion = changelog.getVersion() != null ? changelog.getVersion() : changelog.getVersionTag();
        String effectiveVersionTag = changelog.getVersionTag() != null ? changelog.getVersionTag() : changelog.getVersion();
        return new ChangelogResponse(
                changelog.getId(),
                changelog.getBoard().getId(),
                changelog.getBoard().getSlug(),
                changelog.getTitle(),
                changelog.getContent(),
                effectiveVersion,
                effectiveVersionTag,
                changelog.getAuthorName(),
                changelog.getStatus(),
                changelog.getScheduledAt(),
                changelog.getLabels(),
                changelog.getPublishedAt(),
                changelog.getCreatedAt()
        );
    }
}
