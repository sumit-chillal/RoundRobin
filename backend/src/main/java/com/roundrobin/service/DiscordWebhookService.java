package com.roundrobin.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.domain.Webhook;
import com.roundrobin.domain.WebhookChannelType;
import com.roundrobin.dto.WebhookTestResponse;
import com.roundrobin.event.AnnouncementPublishedEvent;
import com.roundrobin.event.FeedbackCreatedEvent;
import com.roundrobin.event.FeedbackStatusChangedEvent;
import com.roundrobin.event.TeamIssueResolvedEvent;
import com.roundrobin.repository.WebhookRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class DiscordWebhookService {

    public static final int COLOR_NEW_FEEDBACK = 0x8B5CF6; // Purple
    public static final int COLOR_PLANNED = 0x3B82F6;      // Blue
    public static final int COLOR_IN_PROGRESS = 0xF59E0B;  // Amber
    public static final int COLOR_COMPLETED = 0x10B981;    // Green
    public static final int COLOR_ANNOUNCEMENT = 0x4F46E5; // Indigo
    private static final int MAX_RETRIES = 3;

    private final WebhookRepository webhookRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final String publicBaseUrl;

    public DiscordWebhookService(
            WebhookRepository webhookRepository,
            ObjectMapper objectMapper,
            @Value("${app.public-base-url:http://localhost:5173}") String publicBaseUrl
    ) {
        this.webhookRepository = webhookRepository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.create();
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    public void dispatchFeedbackCreated(FeedbackCreatedEvent event) {
        List<Webhook> webhooks = findSubscribed(event.boardId(), "FEEDBACK_CREATED");
        for (Webhook webhook : webhooks) {
            Map<String, Object> payload = webhook.getChannelType() == WebhookChannelType.DISCORD
                    ? buildDiscordEmbed(
                            "New Feedback: " + event.title(),
                            truncate(event.description(), 300),
                            publicBaseUrl + "/b/" + event.boardSlug() + "/item/" + event.feedbackSlug(),
                            COLOR_NEW_FEEDBACK,
                            event.boardName(),
                            event.category(),
                            event.sentimentTag(),
                            event.voteCount(),
                            "NEED_YOUR_OPINION"
                    )
                    : buildGenericPayload("FEEDBACK_CREATED", event.boardSlug(), event.boardName(), Map.of(
                            "feedbackId", event.feedbackId().toString(),
                            "title", event.title(),
                            "description", event.description(),
                            "category", event.category(),
                            "sentimentTag", event.sentimentTag() != null ? event.sentimentTag().name() : "NEUTRAL",
                            "voteCount", event.voteCount(),
                            "url", publicBaseUrl + "/b/" + event.boardSlug() + "/item/" + event.feedbackSlug()
                    ));
            deliverWithRetry(webhook, payload, false);
        }
    }

    public void dispatchStatusChanged(FeedbackStatusChangedEvent event) {
        List<Webhook> webhooks = findSubscribed(event.boardId(), "STATUS_CHANGED");
        int color = colorForStatus(event.newStatus());
        String targetUrl = event.newStatus() == FeedbackStatus.PLANNED
                || event.newStatus() == FeedbackStatus.IN_PROGRESS
                || event.newStatus() == FeedbackStatus.DONE
                ? publicBaseUrl + "/b/" + event.boardSlug() + "/roadmap"
                : publicBaseUrl + "/b/" + event.boardSlug() + "/item/" + event.feedbackSlug();

        for (Webhook webhook : webhooks) {
            Map<String, Object> payload = webhook.getChannelType() == WebhookChannelType.DISCORD
                    ? buildDiscordEmbed(
                            "Status Updated: " + event.title(),
                            truncate(event.description(), 300),
                            targetUrl,
                            color,
                            event.boardName(),
                            event.category(),
                            event.sentimentTag(),
                            event.voteCount(),
                            event.oldStatus() + " -> " + event.newStatus()
                    )
                    : buildGenericPayload("STATUS_CHANGED", event.boardSlug(), event.boardName(), Map.of(
                            "feedbackId", event.feedbackId().toString(),
                            "title", event.title(),
                            "oldStatus", event.oldStatus().name(),
                            "newStatus", event.newStatus().name(),
                            "category", event.category(),
                            "sentimentTag", event.sentimentTag() != null ? event.sentimentTag().name() : "NEUTRAL",
                            "voteCount", event.voteCount(),
                            "url", targetUrl
                    ));
            deliverWithRetry(webhook, payload, false);
        }
    }

    public void dispatchAnnouncementPublished(AnnouncementPublishedEvent event) {
        List<Webhook> webhooks = findSubscribed(event.boardId(), "ANNOUNCEMENT_PUBLISHED");
        String url = publicBaseUrl + "/b/" + event.boardSlug() + "/changelog";
        for (Webhook webhook : webhooks) {
            Map<String, Object> payload = webhook.getChannelType() == WebhookChannelType.DISCORD
                    ? Map.of(
                            "username", "RoundRobin",
                            "embeds", List.of(Map.of(
                                    "title", "Announcement: " + event.title(),
                                    "description", truncate(event.content(), 350),
                                    "url", url,
                                    "color", COLOR_ANNOUNCEMENT,
                                    "footer", Map.of("text", event.boardName() + " • Changelog"),
                                    "timestamp", Instant.now().toString()
                            ))
                    )
                    : buildGenericPayload("ANNOUNCEMENT_PUBLISHED", event.boardSlug(), event.boardName(), Map.of(
                            "announcementId", event.announcementId().toString(),
                            "title", event.title(),
                            "content", event.content(),
                            "url", url
                    ));
            deliverWithRetry(webhook, payload, false);
        }
    }

    public void dispatchTeamIssueResolved(TeamIssueResolvedEvent event) {
        if (event.discordWebhookUrl() == null || event.discordWebhookUrl().isBlank()) {
            return;
        }
        String url = publicBaseUrl + "/b/" + event.boardSlug() + "/item/" + event.feedbackSlug();
        Map<String, Object> payload = buildDiscordEmbed(
                "Issue Resolved by " + event.teamName(),
                event.title() + (event.description() == null || event.description().isBlank()
                        ? ""
                        : "\n\n" + truncate(event.description(), 240)),
                url,
                COLOR_COMPLETED,
                event.boardName() + " • " + event.teamName(),
                event.category(),
                event.sentimentTag(),
                event.voteCount(),
                "DONE"
        );
        Webhook ephemeral = Webhook.builder()
                .id(event.feedbackId())
                .name("Team: " + event.teamName())
                .targetUrl(event.discordWebhookUrl().trim())
                .channelType(WebhookChannelType.DISCORD)
                .events("TEAM_ISSUE_RESOLVED")
                .active(true)
                .build();
        deliverWithRetry(ephemeral, payload, false);
    }

    public WebhookTestResponse sendTestMessage(Webhook webhook) {
        String boardName = webhook.getBoard().getName();
        String boardSlug = webhook.getBoard().getSlug();
        String boardUrl = publicBaseUrl + "/b/" + boardSlug;

        Map<String, Object> payload = webhook.getChannelType() == WebhookChannelType.DISCORD
                ? buildDiscordEmbed(
                        "Test Notification — " + boardName,
                        "Your Discord webhook is connected to RoundRobin and ready to deliver rich embeds!",
                        boardUrl,
                        COLOR_NEW_FEEDBACK,
                        boardName,
                        "Test",
                        SentimentTag.POSITIVE,
                        1,
                        "TEST"
                )
                : buildGenericPayload("WEBHOOK_TEST", boardSlug, boardName, Map.of(
                        "webhookName", webhook.getName(),
                        "message", "RoundRobin generic webhook test delivery",
                        "url", boardUrl
                ));

        return deliverWithRetry(webhook, payload, true);
    }

    public Map<String, Object> buildDiscordEmbed(
            String title,
            String description,
            String url,
            int color,
            String boardName,
            String category,
            SentimentTag sentimentTag,
            int voteCount,
            String statusLabel
    ) {
        Map<String, Object> embed = new LinkedHashMap<>();
        embed.put("title", title);
        embed.put("description", description);
        embed.put("url", url);
        embed.put("color", color);
        embed.put("fields", List.of(
                Map.of("name", "Category", "value", category == null ? "General" : category, "inline", true),
                Map.of("name", "Sentiment", "value", sentimentTag == null ? "NEUTRAL" : sentimentTag.name(), "inline", true),
                Map.of("name", "Votes", "value", String.valueOf(voteCount), "inline", true),
                Map.of("name", "Status", "value", statusLabel == null ? "NEED_YOUR_OPINION" : statusLabel, "inline", true)
        ));
        embed.put("footer", Map.of("text", boardName + " • RoundRobin"));
        embed.put("timestamp", Instant.now().toString());

        return Map.of(
                "username", "RoundRobin",
                "embeds", List.of(embed)
        );
    }

    public String computeHmacSha256(String secret, String rawBody) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] signature = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            return "sha256=" + HexFormat.of().formatHex(signature);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256 signature", ex);
        }
    }

    public int colorForStatus(FeedbackStatus status) {
        if (status == null) {
            return COLOR_NEW_FEEDBACK;
        }
        return switch (status) {
            case PLANNED -> COLOR_PLANNED;
            case IN_PROGRESS -> COLOR_IN_PROGRESS;
            case DONE -> COLOR_COMPLETED;
            default -> COLOR_NEW_FEEDBACK;
        };
    }

    private WebhookTestResponse deliverWithRetry(Webhook webhook, Map<String, Object> payload, boolean isTest) {
        String rawJson;
        try {
            rawJson = objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            return new WebhookTestResponse(false, 0, "Failed to serialize payload: " + ex.getMessage());
        }

        int maxAttempts = webhook.getChannelType() == WebhookChannelType.GENERIC ? 1 + MAX_RETRIES : 1;
        int lastStatus = 0;
        String lastError = "Delivery failed";

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                RestClient.RequestBodySpec req = restClient.post()
                        .uri(webhook.getTargetUrl())
                        .contentType(MediaType.APPLICATION_JSON);

                if (webhook.getChannelType() == WebhookChannelType.GENERIC
                        && webhook.getSecret() != null && !webhook.getSecret().isBlank()) {
                    req = req.header("X-RoundRobin-Signature", computeHmacSha256(webhook.getSecret(), rawJson));
                }

                ResponseEntity<String> response = req.body(rawJson).retrieve().toEntity(String.class);
                int status = response.getStatusCode().value();
                if (status >= 200 && status < 300) {
                    return new WebhookTestResponse(true, status, isTest
                            ? "Test message delivered successfully (HTTP " + status + ")."
                            : "Delivered (HTTP " + status + ").");
                }
                lastStatus = status;
                lastError = "Endpoint returned HTTP " + status;
                if (status < 500) {
                    break;
                }
            } catch (RestClientResponseException ex) {
                lastStatus = ex.getStatusCode().value();
                lastError = "Endpoint responded with HTTP " + lastStatus + ": " + truncate(ex.getResponseBodyAsString(), 160);
                if (lastStatus < 500) {
                    break;
                }
            } catch (Exception ex) {
                lastStatus = 0;
                lastError = "Failed to reach target URL: " + ex.getMessage();
            }

            if (attempt < maxAttempts) {
                log.warn("Webhook {} attempt {}/{} failed ({}), retrying...", webhook.getId(), attempt, maxAttempts, lastError);
                try {
                    Thread.sleep(150L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        log.warn("Webhook {} delivery failed after attempts: {}", webhook.getId(), lastError);
        return new WebhookTestResponse(false, lastStatus, lastError);
    }

    private List<Webhook> findSubscribed(UUID boardId, String eventName) {
        return webhookRepository.findByBoardIdAndActiveTrue(boardId).stream()
                .filter(w -> Arrays.stream(w.getEvents().split(","))
                        .map(s -> s.trim().toUpperCase(Locale.ROOT))
                        .anyMatch(eventName::equals))
                .toList();
    }

    private Map<String, Object> buildGenericPayload(
            String event,
            String boardSlug,
            String boardName,
            Map<String, Object> data
    ) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("event", event);
        body.put("boardSlug", boardSlug);
        body.put("boardName", boardName);
        body.put("timestamp", Instant.now().toString());
        body.put("data", data);
        return body;
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max - 3) + "...";
    }
}
