package com.roundrobin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roundrobin.domain.Board;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.dto.AuthLoginRequest;
import com.roundrobin.dto.AuthRegisterRequest;
import com.roundrobin.dto.CreateBoardRequest;
import com.roundrobin.dto.CreateChangelogRequest;
import com.roundrobin.dto.CreateCommentRequest;
import com.roundrobin.dto.CreateFeedbackRequest;
import com.roundrobin.dto.VoteRequest;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.ChangelogRepository;
import com.roundrobin.repository.CommentRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.VoteRepository;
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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoundRobinApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private FeedbackItemRepository feedbackItemRepository;

    @Autowired
    private VoteRepository voteRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private ChangelogRepository changelogRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Board openBoard;
    private Board closedBoard;
    private FeedbackItem plannedItem;
    private FeedbackItem inProgressItem;
    private FeedbackItem completedItem;

    @BeforeEach
    void setUp() {
        commentRepository.deleteAll();
        voteRepository.deleteAll();
        changelogRepository.deleteAll();
        feedbackItemRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(User.builder()
                .email("admin@roundrobin.local")
                .name("Admin")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .role(UserRole.ADMIN)
                .build());

        openBoard = boardRepository.save(Board.builder()
                .name("Demo App")
                .slug("demo-app")
                .allowAnonymous(true)
                .whiteLabelEnabled(false)
                .brandColor("#4F46E5")
                .defaultLanguage("en")
                .build());

        closedBoard = boardRepository.save(Board.builder()
                .name("Private Board")
                .slug("private-board")
                .allowAnonymous(false)
                .whiteLabelEnabled(true)
                .brandColor("#0EA5E9")
                .defaultLanguage("en")
                .build());

        Instant now = Instant.now();
        plannedItem = feedbackItemRepository.save(FeedbackItem.builder()
                .board(openBoard)
                .title("Dark Mode")
                .slug("dark-mode")
                .description("Support dark mode")
                .category("Feature")
                .status(FeedbackStatus.PLANNED)
                .voteCount(10)
                .createdAt(now.minus(5, ChronoUnit.DAYS))
                .updatedAt(now.minus(5, ChronoUnit.DAYS))
                .build());

        inProgressItem = feedbackItemRepository.save(FeedbackItem.builder()
                .board(openBoard)
                .title("Webhooks")
                .slug("webhooks")
                .description("Real-time webhooks")
                .category("Integration")
                .status(FeedbackStatus.IN_PROGRESS)
                .voteCount(5)
                .createdAt(now.minus(2, ChronoUnit.DAYS))
                .updatedAt(now.minus(2, ChronoUnit.DAYS))
                .build());

        completedItem = feedbackItemRepository.save(FeedbackItem.builder()
                .board(openBoard)
                .title("CSV Export")
                .slug("csv-export")
                .description("Export data to CSV")
                .category("Feature")
                .status(FeedbackStatus.DONE)
                .voteCount(20)
                .createdAt(now.minus(1, ChronoUnit.DAYS))
                .updatedAt(now.minus(1, ChronoUnit.DAYS))
                .build());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthLoginRequest(email, password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void registerLoginAndCreateBoardGeneratesUniqueSlug() throws Exception {
        AuthRegisterRequest registerRequest = new AuthRegisterRequest("Jane Doe", "jane@example.com", "Password123!");
        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andReturn();

        String userToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .get("token").asText();

        // Duplicate email returns 409
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isConflict());

        // Board creation without JWT returns 401
        CreateBoardRequest boardRequest = new CreateBoardRequest("Demo App", null, null, true, false, null, "#111827", "en");
        mockMvc.perform(post("/api/v1/boards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(boardRequest)))
                .andExpect(status().isUnauthorized());

        // Board creation with colliding name auto-generates unique slug "demo-app-2"
        mockMvc.perform(post("/api/v1/boards")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(boardRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("demo-app-2"));
    }

    @Test
    void getBoardSupportsFiltersAndSorting() throws Exception {
        mockMvc.perform(get("/api/v1/board/demo-app").param("sort", "votes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.board.slug").value("demo-app"))
                .andExpect(jsonPath("$.feedback.content", hasSize(3)))
                .andExpect(jsonPath("$.feedback.content[0].title").value("CSV Export"));

        mockMvc.perform(get("/api/v1/board/demo-app")
                        .param("status", "PLANNED")
                        .param("category", "feature"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback.content", hasSize(1)))
                .andExpect(jsonPath("$.feedback.content[0].slug").value("dark-mode"));

        mockMvc.perform(get("/api/v1/board/demo-app").param("sort", "trending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback.totalElements").value(3));

        mockMvc.perform(get("/api/v1/board/non-existent-board"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anonymousFeedbackRespectsBoardSetting() throws Exception {
        // Allowed on openBoard
        CreateFeedbackRequest openRequest = new CreateFeedbackRequest(
                null, "demo-app", "Keyboard Shortcuts", "Add vim-style keys", "UX"
        );
        mockMvc.perform(post("/api/v1/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(openRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("keyboard-shortcuts"))
                .andExpect(jsonPath("$.voteCount").value(0));

        // Rejected on closedBoard when anonymous
        CreateFeedbackRequest closedRequest = new CreateFeedbackRequest(
                null, "private-board", "Secret Idea", "Only authenticated users", "Feature"
        );
        mockMvc.perform(post("/api/v1/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(closedRequest)))
                .andExpect(status().isForbidden());

        // Allowed on closedBoard when authenticated
        String adminToken = loginAndGetToken("admin@roundrobin.local", "Admin@123");
        mockMvc.perform(post("/api/v1/feedback")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(closedRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.boardSlug").value("private-board"));
    }

    @Test
    void toggleVoteIsIdempotentPerFingerprintAndPerUser() throws Exception {
        VoteRequest fpRequest = new VoteRequest("device-abc-123");

        // First anonymous vote increments 10 -> 11
        mockMvc.perform(post("/api/v1/vote/" + plannedItem.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fpRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voted").value(true))
                .andExpect(jsonPath("$.voteCount").value(11));

        // Second identical fingerprint toggles off 11 -> 10
        mockMvc.perform(post("/api/v1/vote/" + plannedItem.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fpRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voted").value(false))
                .andExpect(jsonPath("$.voteCount").value(10));

        // Authenticated user vote toggle
        String adminToken = loginAndGetToken("admin@roundrobin.local", "Admin@123");
        mockMvc.perform(post("/api/v1/vote/" + plannedItem.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voted").value(true))
                .andExpect(jsonPath("$.voteCount").value(11));

        mockMvc.perform(post("/api/v1/vote/" + plannedItem.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voted").value(false))
                .andExpect(jsonPath("$.voteCount").value(10));
    }

    @Test
    void commentsRoadmapAndAnnouncementsWorkEndToEnd() throws Exception {
        String adminToken = loginAndGetToken("admin@roundrobin.local", "Admin@123");

        // Anonymous comment
        mockMvc.perform(post("/api/v1/feedback/" + plannedItem.getId() + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCommentRequest("Sam", "Count me in!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isOfficial").value(false));

        // Admin official comment
        mockMvc.perform(post("/api/v1/feedback/" + plannedItem.getId() + "/comments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCommentRequest(null, "Coming soon!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isOfficial").value(true));

        mockMvc.perform(get("/api/v1/feedback/" + plannedItem.getId() + "/comments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Roadmap grouped by status
        mockMvc.perform(get("/api/v1/roadmap").param("boardSlug", "demo-app"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planned", hasSize(1)))
                .andExpect(jsonPath("$.inProgress", hasSize(1)))
                .andExpect(jsonPath("$.completed", hasSize(1)));

        // Announcements (ADMIN create + public list)
        CreateChangelogRequest changelogRequest = new CreateChangelogRequest(
                null, "demo-app", "Release 1.0", "Initial public release!", "v1.0.0", "Admin", null
        );
        mockMvc.perform(post("/api/v1/announcement")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changelogRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Release 1.0"));

        mockMvc.perform(get("/api/v1/announcements").param("boardSlug", "demo-app"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Release 1.0"));
    }

    @Test
    void validationErrorsReturnStructured400Response() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }
}
