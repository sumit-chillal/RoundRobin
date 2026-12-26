package com.roundrobin.event;

import com.roundrobin.service.DiscordWebhookService;
import com.roundrobin.service.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final DiscordWebhookService webhookService;
    private final EmailNotificationService emailNotificationService;

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFeedbackCreated(FeedbackCreatedEvent event) {
        log.debug("Handling FeedbackCreatedEvent for {}", event.feedbackId());
        webhookService.dispatchFeedbackCreated(event);
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFeedbackStatusChanged(FeedbackStatusChangedEvent event) {
        log.debug("Handling FeedbackStatusChangedEvent for {} ({} -> {})", event.feedbackId(), event.oldStatus(), event.newStatus());
        webhookService.dispatchStatusChanged(event);
        emailNotificationService.sendStatusChangedEmail(event);
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAnnouncementPublished(AnnouncementPublishedEvent event) {
        log.debug("Handling AnnouncementPublishedEvent for {}", event.announcementId());
        webhookService.dispatchAnnouncementPublished(event);
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTeamInviteCreated(TeamInviteCreatedEvent event) {
        log.debug("Handling TeamInviteCreatedEvent for {} ({})", event.email(), event.boardSlug());
        emailNotificationService.sendTeamInviteEmail(event);
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTeamIssueResolved(TeamIssueResolvedEvent event) {
        log.debug("Handling TeamIssueResolvedEvent for {} (team={})", event.feedbackId(), event.teamName());
        webhookService.dispatchTeamIssueResolved(event);
        emailNotificationService.sendTeamResolutionEmails(event);
    }
}
