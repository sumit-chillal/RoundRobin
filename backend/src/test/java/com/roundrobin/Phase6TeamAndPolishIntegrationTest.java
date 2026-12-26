package com.roundrobin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roundrobin.domain.Board;
import com.roundrobin.domain.BoardMemberRole;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.domain.Vote;
import com.roundrobin.dto.AcceptTeamInviteRequest;
import com.roundrobin.dto.AuthLoginRequest;
import com.roundrobin.dto.CreateChangelogRequest;
import com.roundrobin.dto.CreateTeamInviteRequest;
import com.roundrobin.dto.UpdateFeedbackStatusRequest;
import com.roundrobin.event.FeedbackStatusChangedEvent;
import com.roundrobin.event.NotificationRecipient;
import com.roundrobin.repository.BoardMemberRepository;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.ChangelogRepository;
import com.roundrobin.repository.CommentRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.TeamInviteRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.VoteRepository;
import com.roundrobin.service.EmailNotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase6TeamAndPolishIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private BoardMemberRepository boardMemberRepository;

    @Autowired
    private TeamInviteRepository teamInviteRepository;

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

    @Autowired
    private EmailNotificationService emailNotificationService;

    @MockBean
    private JavaMailSender mailSender;

    private Board demoBoard;
    private User admin;
    private User author;
    private User voterOne;
    private User voterTwo;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        reset(mailSender);
        commentRepository.deleteAll();
        voteRepository.deleteAll();
        changelogRepository.deleteAll();
        teamInviteRepository.deleteAll();
        boardMemberRepository.deleteAll();
        feedbackItemRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        admin = userRepository.save(User.builder()
                .email("admin@roundrobin.local")
                .name("Admin")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .role(UserRole.ADMIN)
                .build());

        author = userRepository.save(User.builder()
                .email("creator@example.com")
                .name("Creator")
                .passwordHash(passwordEncoder.encode("Pass@1234"))
                .role(UserRole.USER)
                .build());

        voterOne = userRepository.save(User.builder()
                .email("voter1@example.com")
                .name("Voter One")
                .passwordHash(passwordEncoder.encode("Pass@1234"))
                .role(UserRole.USER)
                .build());

        voterTwo = userRepository.save(User.builder()
                .email("voter2@example.com")
                .name("Voter Two")
                .passwordHash(passwordEncoder.encode("Pass@1234"))
                .role(UserRole.USER)
                .build());

        demoBoard = boardRepository.save(Board.builder()
                .name("Demo App")
                .slug("demo-app")
                .allowAnonymous(true)
                .whiteLabelEnabled(false)
                .brandColor("#4F46E5")
                .defaultLanguage("en")
                .build());

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthLoginRequest("admin@roundrobin.local", "Admin@123"))))
                .andExpect(status().isOk())
                .andReturn();
        adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void teamInviteLookupAcceptMembersDeleteAndAuthMeFlow() throws Exception {
        // 1. Admin creates invite
        CreateTeamInviteRequest inviteReq = new CreateTeamInviteRequest(
                demoBoard.getId(), null, "newmember@example.com", BoardMemberRole.MEMBER
        );
        MvcResult inviteRes = mockMvc.perform(post("/api/v1/team/invite")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inviteReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("newmember@example.com"))
                .andExpect(jsonPath("$.role").value("MEMBER"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        String token = objectMapper.readTree(inviteRes.getResponse().getContentAsString()).get("token").asText();

        // 2. Public lookup returns valid invite details
        mockMvc.perform(get("/api/v1/team/invite/" + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.boardName").value("Demo App"))
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.status").value("PENDING"));

        // 3. Accept invite creates user, adds board member, marks ACCEPTED, returns JWT
        AcceptTeamInviteRequest acceptReq = new AcceptTeamInviteRequest(token, "New Member", "StrongPass1!");
        MvcResult acceptRes = mockMvc.perform(post("/api/v1/team/invite/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("newmember@example.com"))
                .andReturn();

        JsonNode acceptJson = objectMapper.readTree(acceptRes.getResponse().getContentAsString());
        String memberJwt = acceptJson.get("token").asText();
        String memberUserId = acceptJson.get("user").get("id").asText();

        // Repeat accept fails with 409
        mockMvc.perform(post("/api/v1/team/invite/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isConflict());

        // 4. GET /api/v1/auth/me returns profile + accessible boards
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + memberJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("newmember@example.com"))
                .andExpect(jsonPath("$.boards", hasSize(1)))
                .andExpect(jsonPath("$.boards[0].slug").value("demo-app"));

        // 5. Admin lists members and removes member
        mockMvc.perform(get("/api/v1/team/members")
                        .param("boardId", demoBoard.getId().toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("newmember@example.com"));

        mockMvc.perform(delete("/api/v1/team/member/" + memberUserId)
                        .param("boardId", demoBoard.getId().toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/team/members")
                        .param("boardId", demoBoard.getId().toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void completionEmailDispatchesToCreatorAndAllAuthenticatedVotersDeduplicated() {
        FeedbackStatusChangedEvent event = new FeedbackStatusChangedEvent(
                demoBoard.getId(),
                demoBoard.getName(),
                demoBoard.getSlug(),
                java.util.UUID.randomUUID(),
                "export-pdf",
                "Export PDF",
                "Export roadmap to PDF",
                "Feature",
                SentimentTag.FEATURE_REQUEST,
                3,
                FeedbackStatus.IN_PROGRESS,
                FeedbackStatus.DONE,
                author.getEmail(),
                author.getName(),
                "en",
                List.of(
                        new NotificationRecipient(author.getEmail(), author.getName()), // duplicate of author
                        new NotificationRecipient(voterOne.getEmail(), voterOne.getName()),
                        new NotificationRecipient(voterTwo.getEmail(), voterTwo.getName()),
                        new NotificationRecipient(voterOne.getEmail().toUpperCase(), voterOne.getName()) // case dup
                )
        );

        emailNotificationService.sendStatusChangedEmail(event);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(3)).send(captor.capture());

        Set<String> recipients = captor.getAllValues().stream()
                .flatMap(m -> Arrays.stream(m.getTo()))
                .collect(Collectors.toSet());
        assertThat(recipients).containsExactlyInAnyOrder(
                "creator@example.com",
                "voter1@example.com",
                "voter2@example.com"
        );
        assertThat(captor.getAllValues().get(0).getSubject()).contains("DONE");
    }

    @Test
    void closedStatusPermanentDeleteAndChangelogVersionWorkEndToEnd() throws Exception {
        FeedbackItem item = feedbackItemRepository.save(FeedbackItem.builder()
                .board(demoBoard)
                .author(author)
                .title("Legacy XML API")
                .slug("legacy-xml-api")
                .description("Out of scope XML format")
                .category("Integration")
                .status(FeedbackStatus.NEED_YOUR_OPINION)
                .sentimentTag(SentimentTag.FEATURE_REQUEST)
                .voteCount(2)
                .build());

        voteRepository.save(Vote.builder().feedbackItem(item).user(voterOne).build());
        voteRepository.save(Vote.builder().feedbackItem(item).user(voterTwo).build());

        // Set status to NOT_NOW
        mockMvc.perform(patch("/api/v1/admin/feedback/" + item.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFeedbackStatusRequest(FeedbackStatus.NOT_NOW, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NOT_NOW"));

        mockMvc.perform(get("/api/v1/board/demo-app").param("status", "NOT_NOW"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback.content", hasSize(1)))
                .andExpect(jsonPath("$.feedback.content[0].slug").value("legacy-xml-api"));

        // Permanent delete removes item completely
        mockMvc.perform(delete("/api/v1/admin/feedback/" + item.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/board/demo-app/item/legacy-xml-api"))
                .andExpect(status().isNotFound());

        // Changelog with version and authorName
        CreateChangelogRequest clReq = new CreateChangelogRequest(
                null, "demo-app", "Team Invites Launched", "Invite teammates to manage your board!", "v1.4.0", "Maya Patel", null
        );
        mockMvc.perform(post("/api/v1/announcement")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(clReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value("v1.4.0"))
                .andExpect(jsonPath("$.authorName").value("Maya Patel"));

        mockMvc.perform(get("/api/v1/announcements").param("boardSlug", "demo-app"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].version").value("v1.4.0"))
                .andExpect(jsonPath("$[0].authorName").value("Maya Patel"));
    }

    @Test
    void bulkSeedCreatesRealisticItemsAcrossAllStatusesIdempotently() throws Exception {
        mockMvc.perform(post("/api/v1/admin/seed-bulk")
                        .param("boardSlug", "demo-app")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedbackCreated").value(greaterThanOrEqualTo(20)))
                .andExpect(jsonPath("$.changelogsCreated").value(greaterThanOrEqualTo(4)));

        // Re-running is idempotent (0 duplicates created)
        mockMvc.perform(post("/api/v1/admin/seed-bulk")
                        .param("boardSlug", "demo-app")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedbackCreated").value(0));

        // Analytics verifies NOT_NOW, NEED_YOUR_OPINION, and DONE items exist
        mockMvc.perform(get("/api/v1/admin/boards/" + demoBoard.getId() + "/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.countsByStatus.NOT_NOW").value(greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.countsByStatus.NEED_YOUR_OPINION").value(greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.countsByStatus.DONE").value(greaterThanOrEqualTo(3)));
    }
}
