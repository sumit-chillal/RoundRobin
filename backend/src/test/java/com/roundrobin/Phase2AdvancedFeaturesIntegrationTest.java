package com.roundrobin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roundrobin.domain.Board;
import com.roundrobin.domain.Comment;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.domain.Vote;
import com.roundrobin.dto.AuthLoginRequest;
import com.roundrobin.dto.CreateApiKeyRequest;
import com.roundrobin.dto.CreateFeedbackRequest;
import com.roundrobin.dto.ToggleSpamRequest;
import com.roundrobin.dto.UpdateBoardSettingsRequest;
import com.roundrobin.dto.UpdateFeedbackStatusRequest;
import com.roundrobin.repository.ApiKeyRepository;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.CommentRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.VoteRepository;
import com.roundrobin.security.RateLimitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase2AdvancedFeaturesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private ApiKeyRepository apiKeyRepository;

    @Autowired
    private FeedbackItemRepository feedbackItemRepository;

    @Autowired
    private VoteRepository voteRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RateLimitService rateLimitService;

    private User admin;
    private User userAlice;
    private User userBob;
    private Board primaryBoard;
    private Board otherBoard;
    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() throws Exception {
        rateLimitService.reset();
        commentRepository.deleteAll();
        voteRepository.deleteAll();
        apiKeyRepository.deleteAll();
        feedbackItemRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        admin = userRepository.save(User.builder()
                .email("admin@roundrobin.local")
                .name("Admin")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .role(UserRole.ADMIN)
                .build());

        userAlice = userRepository.save(User.builder()
                .email("alice@example.com")
                .name("Alice")
                .passwordHash(passwordEncoder.encode("Alice@123"))
                .role(UserRole.USER)
                .build());

        userBob = userRepository.save(User.builder()
                .email("bob@example.com")
                .name("Bob")
                .passwordHash(passwordEncoder.encode("Bob@123"))
                .role(UserRole.USER)
                .build());

        primaryBoard = boardRepository.save(Board.builder()
                .name("Acme Feedback")
                .slug("acme-feedback")
                .customDomain("feedback.acme.io")
                .allowAnonymous(false)
                .whiteLabelEnabled(true)
                .brandColor("#0F172A")
                .defaultLanguage("en")
                .build());

        otherBoard = boardRepository.save(Board.builder()
                .name("Other Product")
                .slug("other-product")
                .allowAnonymous(true)
                .whiteLabelEnabled(false)
                .brandColor("#4F46E5")
                .defaultLanguage("en")
                .build());

        adminToken = login("admin@roundrobin.local", "Admin@123");
        userToken = login("alice@example.com", "Alice@123");
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthLoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void mergeDeduplicatesUserAndFingerprintVotesAndTransfersComments() throws Exception {
        FeedbackItem source = feedbackItemRepository.save(FeedbackItem.builder()
                .board(primaryBoard)
                .title("Add dark theme")
                .slug("add-dark-theme")
                .description("Duplicate request")
                .category("Feature")
                .status(FeedbackStatus.NEED_YOUR_OPINION)
                .sentimentTag(SentimentTag.FEATURE_REQUEST)
                .voteCount(3)
                .build());

        FeedbackItem target = feedbackItemRepository.save(FeedbackItem.builder()
                .board(primaryBoard)
                .title("Dark mode")
                .slug("dark-mode")
                .description("Canonical request")
                .category("Feature")
                .status(FeedbackStatus.PLANNED)
                .sentimentTag(SentimentTag.FEATURE_REQUEST)
                .voteCount(2)
                .build());

        // Overlapping userAlice + unique userBob on source; userAlice already on target
        voteRepository.save(Vote.builder().feedbackItem(target).user(userAlice).build());
        voteRepository.save(Vote.builder().feedbackItem(target).voterFingerprint("fp-shared").build());

        voteRepository.save(Vote.builder().feedbackItem(source).user(userAlice).build());       // dup user
        voteRepository.save(Vote.builder().feedbackItem(source).voterFingerprint("fp-shared").build()); // dup fp
        voteRepository.save(Vote.builder().feedbackItem(source).user(userBob).build());         // unique user
        voteRepository.save(Vote.builder().feedbackItem(source).voterFingerprint("fp-unique").build()); // unique fp

        commentRepository.save(Comment.builder()
                .feedbackItem(source)
                .authorName("Carol")
                .body("Please merge this with dark mode!")
                .official(false)
                .build());

        mockMvc.perform(post("/api/v1/admin/feedback/" + source.getId() + "/merge/" + target.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transferredVotes").value(2))
                .andExpect(jsonPath("$.deduplicatedVotes").value(2))
                .andExpect(jsonPath("$.transferredComments").value(1))
                .andExpect(jsonPath("$.source.status").value("MERGED"))
                .andExpect(jsonPath("$.source.mergedIntoId").value(target.getId().toString()))
                .andExpect(jsonPath("$.source.voteCount").value(0))
                .andExpect(jsonPath("$.target.voteCount").value(4));

        assertThat(voteRepository.countByFeedbackItemId(source.getId())).isZero();
        assertThat(voteRepository.countByFeedbackItemId(target.getId())).isEqualTo(4);
        assertThat(commentRepository.findByFeedbackItemIdOrderByCreatedAtAsc(target.getId())).hasSize(1);
    }

    @Test
    void apiKeyAuthAllowsValidKeyRejectsInvalidAndCrossBoardAndRevoked() throws Exception {
        // Create key scoped to primaryBoard (where allowAnonymous=false!)
        MvcResult createKeyResult = mockMvc.perform(post("/api/v1/admin/boards/" + primaryBoard.getId() + "/api-keys")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateApiKeyRequest("Widget Key"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rawKey").isNotEmpty())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();

        JsonNode keyJson = objectMapper.readTree(createKeyResult.getResponse().getContentAsString());
        String keyId = keyJson.get("id").asText();
        String rawKey = keyJson.get("rawKey").asText();

        // Only SHA-256 hash is stored, never the raw key
        var storedKey = apiKeyRepository.findById(java.util.UUID.fromString(keyId)).orElseThrow();
        assertThat(storedKey.getKeyHash()).isNotEqualTo(rawKey).hasSize(64);

        // Valid X-API-Key can post feedback even though allowAnonymous=false and gets auto sentiment_tag=BUG
        CreateFeedbackRequest bugRequest = new CreateFeedbackRequest(
                null, "acme-feedback", "Login button crashes", "Throws a 500 error when clicked", "Bug"
        );
        mockMvc.perform(post("/api/v1/feedback")
                        .header("X-API-Key", rawKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bugRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.boardSlug").value("acme-feedback"))
                .andExpect(jsonPath("$.sentimentTag").value("BUG"));

        // Valid X-API-Key can GET its own board
        mockMvc.perform(get("/api/v1/board/acme-feedback").header("X-API-Key", rawKey))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.board.slug").value("acme-feedback"));

        // Cross-board access with X-API-Key is forbidden (403)
        mockMvc.perform(get("/api/v1/board/other-product").header("X-API-Key", rawKey))
                .andExpect(status().isForbidden());

        // Invalid X-API-Key is rejected (401)
        mockMvc.perform(post("/api/v1/feedback")
                        .header("X-API-Key", "rr_live_invalidkey")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bugRequest)))
                .andExpect(status().isUnauthorized());

        // Revoke key -> subsequent calls fail with 401
        mockMvc.perform(delete("/api/v1/admin/api-keys/" + keyId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/board/acme-feedback").header("X-API-Key", rawKey))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminModerationSettingsAndAnalyticsEndpointsWorkAndBlockNonAdmins() throws Exception {
        FeedbackItem bug = feedbackItemRepository.save(FeedbackItem.builder()
                .board(primaryBoard)
                .title("Crash on export")
                .slug("crash-on-export")
                .description("App crashes with exception")
                .category("Bug")
                .status(FeedbackStatus.NEED_YOUR_OPINION)
                .sentimentTag(SentimentTag.BUG)
                .voteCount(12)
                .createdAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .updatedAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .build());

        FeedbackItem spamItem = feedbackItemRepository.save(FeedbackItem.builder()
                .board(primaryBoard)
                .title("Buy cheap links")
                .slug("buy-cheap-links")
                .description("spam post")
                .category("General")
                .status(FeedbackStatus.NEED_YOUR_OPINION)
                .sentimentTag(SentimentTag.NEUTRAL)
                .voteCount(0)
                .build());

        // Non-admin blocked with 403
        mockMvc.perform(get("/api/v1/admin/boards/" + primaryBoard.getId() + "/analytics")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Update status
        mockMvc.perform(patch("/api/v1/admin/feedback/" + bug.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFeedbackStatusRequest(FeedbackStatus.IN_PROGRESS, "Stability"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.category").value("Stability"));

        // Mark spam -> hidden from public board
        mockMvc.perform(patch("/api/v1/admin/feedback/" + spamItem.getId() + "/spam")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ToggleSpamRequest(true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spam").value(true));

        mockMvc.perform(get("/api/v1/board/acme-feedback"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback.content", hasSize(1)));

        // Analytics excludes spam
        mockMvc.perform(get("/api/v1/admin/boards/" + primaryBoard.getId() + "/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFeedback").value(1))
                .andExpect(jsonPath("$.mostVoted", hasSize(1)))
                .andExpect(jsonPath("$.trending", hasSize(1)))
                .andExpect(jsonPath("$.countsByStatus.IN_PROGRESS").value(1))
                .andExpect(jsonPath("$.countsBySentiment.BUG").value(1));

        // Update board settings
        mockMvc.perform(patch("/api/v1/admin/boards/" + primaryBoard.getId() + "/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateBoardSettingsRequest(true, true, "https://acme.io/logo.png", "#123456", "ideas.acme.io", "fr"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowAnonymous").value(true))
                .andExpect(jsonPath("$.customDomain").value("ideas.acme.io"))
                .andExpect(jsonPath("$.defaultLanguage").value("fr"));
    }

    @Test
    void hostHeaderResolvesCustomDomainAndVerifyDomainReturns200Or404() throws Exception {
        mockMvc.perform(get("/api/v1/board/resolve").header("Host", "feedback.acme.io:8080"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("acme-feedback"))
                .andExpect(jsonPath("$.whiteLabelEnabled").value(true));

        mockMvc.perform(get("/api/v1/board/resolve").header("X-Forwarded-Host", "feedback.acme.io"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("acme-feedback"));

        mockMvc.perform(get("/api/v1/board/resolve").header("Host", "unknown.example.com"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/internal/verify-domain").param("domain", "feedback.acme.io"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));

        mockMvc.perform(get("/api/v1/internal/verify-domain").param("domain", "unregistered.example.com"))
                .andExpect(status().isNotFound());
    }

    @Test
    void bucket4jRateLimitReturns429WhenExhausted() {
        RateLimitService tightLimiter = new RateLimitService(2, 2);
        assertThat(tightLimiter.tryConsumeFeedback("127.0.0.1")).isTrue();
        assertThat(tightLimiter.tryConsumeFeedback("127.0.0.1")).isTrue();
        assertThat(tightLimiter.tryConsumeFeedback("127.0.0.1")).isFalse();
        assertThat(tightLimiter.tryConsumeVote("127.0.0.1")).isTrue();
        assertThat(tightLimiter.tryConsumeVote("127.0.0.1")).isTrue();
        assertThat(tightLimiter.tryConsumeVote("127.0.0.1")).isFalse();
    }

    @Test
    void embeddingHeadersAllowPublicRoutesAndProtectAdminRoutes() throws Exception {
        mockMvc.perform(get("/api/v1/board/acme-feedback"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Security-Policy", "frame-ancestors *"));

        mockMvc.perform(get("/api/v1/admin/boards")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Security-Policy", "frame-ancestors 'none'"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("X-Frame-Options", "DENY"));

        // Public endpoints must allow Authorization preflight when signed-in users visit /b/:slug or /admin
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/api/v1/announcements")
                        .param("boardSlug", "acme-feedback")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
