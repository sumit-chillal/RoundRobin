package com.roundrobin.service;

import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.event.FeedbackStatusChangedEvent;
import com.roundrobin.event.NotificationRecipient;
import com.roundrobin.event.TeamInviteCreatedEvent;
import com.roundrobin.event.TeamIssueResolvedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;
    private final MessageSource messageSource;

    @Value("${app.mail.from:noreply@roundrobin.local}")
    private String fromAddress;

    @Value("${app.public-base-url:http://localhost:5173}")
    private String publicBaseUrl;

    public void sendStatusChangedEmail(FeedbackStatusChangedEvent event) {
        Locale locale = resolveLocale(event.defaultLanguage());
        String baseUrl = publicBaseUrl.replaceAll("/+$", "");
        String link = baseUrl + "/b/" + event.boardSlug() + "/item/" + event.feedbackSlug();

        if (event.newStatus() == FeedbackStatus.DONE) {
            Map<String, String> uniqueRecipients = new LinkedHashMap<>();
            if (event.authorEmail() != null && !event.authorEmail().isBlank()) {
                uniqueRecipients.put(event.authorEmail().trim().toLowerCase(Locale.ROOT),
                        event.authorName() == null ? "there" : event.authorName());
            }
            if (event.completionRecipients() != null) {
                for (NotificationRecipient recipient : event.completionRecipients()) {
                    if (recipient.email() != null && !recipient.email().isBlank()) {
                        String key = recipient.email().trim().toLowerCase(Locale.ROOT);
                        uniqueRecipients.putIfAbsent(key, recipient.name() == null ? "there" : recipient.name());
                    }
                }
            }
            if (uniqueRecipients.isEmpty()) {
                return;
            }
            String subject = messageSource.getMessage(
                    "email.completed.subject",
                    new Object[]{event.boardName(), event.title()},
                    locale
            );
            for (Map.Entry<String, String> entry : uniqueRecipients.entrySet()) {
                String body = messageSource.getMessage(
                        "email.completed.body",
                        new Object[]{entry.getValue(), event.title(), event.boardName(), link},
                        locale
                );
                sendSimpleMail(entry.getKey(), subject, body, "completion email for '" + event.title() + "'");
            }
            return;
        }

        if (event.authorEmail() == null || event.authorEmail().isBlank()) {
            return;
        }
        String subject = messageSource.getMessage(
                "email.status.subject",
                new Object[]{event.boardName(), event.title(), event.newStatus().name()},
                locale
        );
        String body = messageSource.getMessage(
                "email.status.body",
                new Object[]{
                        event.authorName() == null ? "there" : event.authorName(),
                        event.title(),
                        event.boardName(),
                        event.oldStatus().name(),
                        event.newStatus().name(),
                        link
                },
                locale
        );
        sendSimpleMail(event.authorEmail(), subject, body, "status update email for '" + event.title() + "'");
    }

    public void sendTeamResolutionEmails(TeamIssueResolvedEvent event) {
        Map<String, String> uniqueRecipients = new LinkedHashMap<>();
        if (event.memberEmails() != null && !event.memberEmails().isBlank()) {
            for (String raw : event.memberEmails().split("[,;\\s]+")) {
                String trimmed = raw.trim().toLowerCase(Locale.ROOT);
                if (!trimmed.isEmpty() && trimmed.contains("@")) {
                    uniqueRecipients.putIfAbsent(trimmed, event.teamName() + " Team");
                }
            }
        }
        if (event.voterRecipients() != null) {
            for (NotificationRecipient recipient : event.voterRecipients()) {
                if (recipient.email() != null && !recipient.email().isBlank()) {
                    String key = recipient.email().trim().toLowerCase(Locale.ROOT);
                    uniqueRecipients.putIfAbsent(key, recipient.name() == null ? "there" : recipient.name());
                }
            }
        }
        if (uniqueRecipients.isEmpty()) {
            return;
        }
        Locale locale = resolveLocale(event.defaultLanguage());
        String baseUrl = publicBaseUrl.replaceAll("/+$", "");
        String link = baseUrl + "/b/" + event.boardSlug() + "/item/" + event.feedbackSlug();
        String subject = messageSource.getMessage(
                "email.team.resolved.subject",
                new Object[]{event.boardName(), event.teamName(), event.title()},
                locale
        );
        for (Map.Entry<String, String> entry : uniqueRecipients.entrySet()) {
            String body = messageSource.getMessage(
                    "email.team.resolved.body",
                    new Object[]{entry.getValue(), event.teamName(), event.title(), event.boardName(), link},
                    locale
            );
            sendSimpleMail(entry.getKey(), subject, body, "team resolution email for '" + event.title() + "'");
        }
    }

    public void sendTeamInviteEmail(TeamInviteCreatedEvent event) {
        Locale locale = resolveLocale(event.defaultLanguage());
        String baseUrl = publicBaseUrl.replaceAll("/+$", "");
        String acceptLink = baseUrl + "/accept-invite?token=" + event.token();
        String subject = messageSource.getMessage(
                "email.invite.subject",
                new Object[]{event.boardName(), event.role().name()},
                locale
        );
        String body = messageSource.getMessage(
                "email.invite.body",
                new Object[]{event.boardName(), event.role().name(), acceptLink, event.expiresAt().toString()},
                locale
        );
        sendSimpleMail(event.email(), subject, body, "team invite email for '" + event.boardName() + "'");
    }

    private Locale resolveLocale(String languageTag) {
        return Locale.forLanguageTag(languageTag == null || languageTag.isBlank() ? "en" : languageTag);
    }

    private void sendSimpleMail(String to, String subject, String body, String context) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Sent {} to {}", context, to);
        } catch (MailException ex) {
            log.warn("Failed to send {} to {}: {}", context, to, ex.getMessage());
        }
    }
}
