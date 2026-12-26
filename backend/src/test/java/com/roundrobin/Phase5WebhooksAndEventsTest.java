package com.roundrobin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roundrobin.domain.Board;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.domain.Webhook;
import com.roundrobin.domain.WebhookChannelType;
import com.roundrobin.dto.AuthLoginRequest;
import com.roundrobin.dto.CreateWebhookRequest;
import com.roundrobin.event.FeedbackCreatedEvent;
import com.roundrobin.event.FeedbackStatusChangedEvent;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.WebhookRepository;
import com.roundrobin.service.DiscordWebhookService;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.MessageSource;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase5WebhooksAndEventsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WebhookRepository webhookRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DiscordWebhookService discordWebhookService;

    @Autowired
    private MessageSource messageSource;

    private MockWebServer mockServer;
    private Board board;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        mockServer = new MockWebServer();
        mockServer.start();

        webhookRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(User.builder()
                .email("admin@roundrobin.local")
                .name("Admin")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .role(UserRole.ADMIN)
                .build());

        board = boardRepository.save(Board.builder()
                .name("Demo App")
                .slug("demo-app")
                .allowAnonymous(true)
                .whiteLabelEnabled(false)
                .brandColor("#4F46E5")
                .defaultLanguage("en")
                .build());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthLoginRequest("admin@roundrobin.local", "Admin@123"))))
                .andExpect(status().isOk())
                .andReturn();
        adminToken = objectMapper.readTree(login.getResponse().getContentAsString()).get("token").asText();
    }

    @AfterEach
    void tearDown() throws IOException {
        mockServer.shutdown();
    }

    @Test
    void discordWebhookSendsRichEmbedWithExpectedColorAndFields() throws Exception {
        mockServer.enqueue(new MockResponse().setResponseCode(204));
        mockServer.enqueue(new MockResponse().setResponseCode(204));

        webhookRepository.save(Webhook.builder()
                .board(board)
                .name("Discord Updates")
                .targetUrl(mockServer.url("/discord/hook").toString())
                .channelType(WebhookChannelType.DISCORD)
                .events("FEEDBACK_CREATED,STATUS_CHANGED")
                .active(true)
                .build());

        discordWebhookService.dispatchFeedbackCreated(new FeedbackCreatedEvent(
                board.getId(), board.getName(), board.getSlug(), UUID.randomUUID(), "dark-mode",
                "Dark Mode", "Add a sleek dark mode theme", "Feature", SentimentTag.FEATURE_REQUEST, 5, "en"
        ));

        RecordedRequest createdReq = mockServer.takeRequest();
        assertThat(createdReq.getMethod()).isEqualTo("POST");
        JsonNode createdBody = objectMapper.readTree(createdReq.getBody().readUtf8());
        JsonNode embed = createdBody.get("embeds").get(0);
        assertThat(embed.get("title").asText()).isEqualTo("New Feedback: Dark Mode");
        assertThat(embed.get("description").asText()).contains("sleek dark mode");
        assertThat(embed.get("color").asInt()).isEqualTo(DiscordWebhookService.COLOR_NEW_FEEDBACK);
        assertThat(embed.get("url").asText()).endsWith("/b/demo-app/item/dark-mode");
        assertThat(embed.get("fields")).hasSize(4);

        discordWebhookService.dispatchStatusChanged(new FeedbackStatusChangedEvent(
                board.getId(), board.getName(), board.getSlug(), UUID.randomUUID(), "dark-mode",
                "Dark Mode", "Add a sleek dark mode theme", "Feature", SentimentTag.FEATURE_REQUEST, 12,
                FeedbackStatus.NEED_YOUR_OPINION, FeedbackStatus.IN_PROGRESS, "user@example.com", "Alex", "en"
        ));

        RecordedRequest statusReq = mockServer.takeRequest();
        JsonNode statusEmbed = objectMapper.readTree(statusReq.getBody().readUtf8()).get("embeds").get(0);
        assertThat(statusEmbed.get("color").asInt()).isEqualTo(DiscordWebhookService.COLOR_IN_PROGRESS);
        assertThat(statusEmbed.get("url").asText()).endsWith("/b/demo-app/roadmap");
        assertThat(DiscordWebhookService.COLOR_PLANNED).isEqualTo(0x3B82F6);
        assertThat(DiscordWebhookService.COLOR_COMPLETED).isEqualTo(0x10B981);
    }

    @Test
    void genericWebhookSignsPayloadWithHmacSha256AndRetriesOn5xx() throws Exception {
        String secret = "whsec_test_secret_123";
        mockServer.enqueue(new MockResponse().setResponseCode(500).setBody("temp fail 1"));
        mockServer.enqueue(new MockResponse().setResponseCode(502).setBody("temp fail 2"));
        mockServer.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));

        webhookRepository.save(Webhook.builder()
                .board(board)
                .name("Zapier Catch Hook")
                .targetUrl(mockServer.url("/zapier/hook").toString())
                .channelType(WebhookChannelType.GENERIC)
                .events("FEEDBACK_CREATED")
                .secret(secret)
                .active(true)
                .build());

        discordWebhookService.dispatchFeedbackCreated(new FeedbackCreatedEvent(
                board.getId(), board.getName(), board.getSlug(), UUID.randomUUID(), "hubspot-sync",
                "HubSpot Sync", "Export deals automatically", "Integration", SentimentTag.FEATURE_REQUEST, 3, "en"
        ));

        assertThat(mockServer.getRequestCount()).isEqualTo(3);

        // Drain the first two failed attempts and inspect the 3rd successful request
        mockServer.takeRequest();
        mockServer.takeRequest();
        RecordedRequest okReq = mockServer.takeRequest();
        String rawBody = okReq.getBody().readUtf8();
        String actualSig = okReq.getHeader("X-RoundRobin-Signature");
        String expectedSig = discordWebhookService.computeHmacSha256(secret, rawBody);

        assertThat(actualSig).isNotNull().startsWith("sha256=").isEqualTo(expectedSig);
        JsonNode json = objectMapper.readTree(rawBody);
        assertThat(json.get("event").asText()).isEqualTo("FEEDBACK_CREATED");
        assertThat(json.get("boardSlug").asText()).isEqualTo("demo-app");
    }

    @Test
    void adminTestWebhookEndpointDelivers2xxToMockServer() throws Exception {
        mockServer.enqueue(new MockResponse().setResponseCode(204));

        CreateWebhookRequest createReq = new CreateWebhookRequest(
                "Mock Discord",
                mockServer.url("/discord/test").toString(),
                WebhookChannelType.DISCORD,
                "FEEDBACK_CREATED,STATUS_CHANGED",
                null
        );
        MvcResult created = mockMvc.perform(post("/api/v1/admin/boards/" + board.getId() + "/webhooks")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();

        String webhookId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/admin/webhooks/" + webhookId + "/test")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.delivered").value(true))
                .andExpect(jsonPath("$.statusCode").value(204));

        RecordedRequest recorded = mockServer.takeRequest();
        JsonNode payload = objectMapper.readTree(recorded.getBody().readUtf8());
        assertThat(payload.get("embeds").get(0).get("title").asText()).contains("Test Notification");
    }

    @Test
    void messageBundlesResolveEnglishAndHindiLocalization() {
        String enSubject = messageSource.getMessage(
                "email.status.subject",
                new Object[]{"Demo App", "Dark Mode", "IN_PROGRESS"},
                Locale.ENGLISH
        );
        String hiSubject = messageSource.getMessage(
                "email.status.subject",
                new Object[]{"Demo App", "Dark Mode", "IN_PROGRESS"},
                Locale.forLanguageTag("hi")
        );
        String hiError = messageSource.getMessage("error.validation.failed", null, Locale.forLanguageTag("hi"));

        assertThat(enSubject).contains("is now IN_PROGRESS");
        assertThat(hiSubject).contains("आपका फ़ीडबैक");
        assertThat(hiError).contains("अमान्य");
    }
}
