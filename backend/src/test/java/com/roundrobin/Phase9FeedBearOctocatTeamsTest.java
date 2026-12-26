package com.roundrobin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roundrobin.domain.Board;
import com.roundrobin.domain.ChangelogStatus;
import com.roundrobin.domain.FeedbackItem;
import com.roundrobin.domain.FeedbackStatus;
import com.roundrobin.domain.ProjectViewType;
import com.roundrobin.domain.SentimentTag;
import com.roundrobin.domain.Team;
import com.roundrobin.domain.User;
import com.roundrobin.domain.UserRole;
import com.roundrobin.domain.Vote;
import com.roundrobin.dto.AuthLoginRequest;
import com.roundrobin.dto.CreateChangelogRequest;
import com.roundrobin.dto.CreateFeedbackRequest;
import com.roundrobin.dto.InlineUpdateFeedbackRequest;
import com.roundrobin.dto.ProjectViewRequest;
import com.roundrobin.dto.TeamRequest;
import com.roundrobin.dto.UpdateBoardSettingsRequest;
import com.roundrobin.dto.UpdateFeedbackStatusRequest;
import com.roundrobin.dto.UpdateVisibilityRequest;
import com.roundrobin.event.NotificationRecipient;
import com.roundrobin.event.TeamIssueResolvedEvent;
import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.ChangelogRepository;
import com.roundrobin.repository.CommentRepository;
import com.roundrobin.repository.FeedbackItemRepository;
import com.roundrobin.repository.ProjectViewRepository;
import com.roundrobin.repository.TeamRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.repository.VoteRepository;
import com.roundrobin.service.ChangelogService;
import com.roundrobin.service.DiscordWebhookService;
import com.roundrobin.service.EmailNotificationService;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase9FeedBearOctocatTeamsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BoardRepository boardRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FeedbackItemRepository feedbackItemRepository;

    @Autowired
    private VoteRepository voteRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private ProjectViewRepository projectViewRepository;

    @Autowired
    private ChangelogRepository changelogRepository;

    @Autowired
    private ChangelogService changelogService;

    @Autowired
    private DiscordWebhookService discordWebhookService;

    @Autowired
    private EmailNotificationService emailNotificationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private JavaMailSender mailSender;

    private MockWebServer mockServer;
    private Board board;
    private User admin;
    private User voter;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        mockServer = new MockWebServer();
        mockServer.start();
        reset(mailSender);

        projectViewRepository.deleteAll();
        changelogRepository.deleteAll();
        commentRepository.deleteAll();
        voteRepository.deleteAll();
        feedbackItemRepository.deleteAll();
        teamRepository.deleteAll();
        boardRepository.deleteAll();
        userRepository.deleteAll();

        admin = userRepository.save(User.builder()
                .email("admin@roundrobin.local")
                .name("Admin User")
                .passwordHash(passwordEncoder.encode("Admin@123"))
                .role(UserRole.ADMIN)
                .build());

        voter = userRepository.save(User.builder()
                .email("voter@example.com")
                .name("Active Voter")
                .passwordHash(passwordEncoder.encode("User@123"))
                .role(UserRole.USER)
                .build());

        board = boardRepository.save(Board.builder()
                .name("Octocat Board")
                .slug("octocat-board")
                .allowAnonymous(true)
                .whiteLabelEnabled(false)
                .requireApproval(false)
                .brandColor("#6E56CF")
                .defaultLanguage("en")
                .build());

        adminToken = loginAndGetToken("admin@roundrobin.local", "Admin@123");
    }

    @AfterEach
    void tearDown() throws IOException {
        if (mockServer != null) {
            mockServer.shutdown();
        }
    }

    @Test
    void subIssuesEnforceSingleLevelNestingAndListProperly() throws Exception {
        // Create top-level parent
        MvcResult parentRes = mockMvc.perform(post("/api/v1/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFeedbackRequest(
                                board.getId(), null, "Parent Epic", "Top-level tracking item", "Feature"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEED_YOUR_OPINION"))
                .andReturn();
        String parentId = objectMapper.readTree(parentRes.getResponse().getContentAsString()).get("id").asText();

        // Create 1st-level sub-issue
        MvcResult subRes = mockMvc.perform(post("/api/v1/feedback/" + parentId + "/sub-issues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFeedbackRequest(
                                null, null, "Child Task", "Sub-task description", "Feature"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentFeedbackId").value(parentId))
                .andReturn();
        String subId = objectMapper.readTree(subRes.getResponse().getContentAsString()).get("id").asText();

        // Reject 2nd-level nesting (sub-issue of a sub-issue)
        mockMvc.perform(post("/api/v1/feedback/" + subId + "/sub-issues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFeedbackRequest(
                                null, null, "Grandchild Task", "Should be rejected", "Feature"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("1 level")));

        // Verify listing and subIssueCount on parent
        mockMvc.perform(get("/api/v1/feedback/" + parentId + "/sub-issues"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Child Task"));

        mockMvc.perform(get("/api/v1/board/octocat-board/item/parent-epic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subIssueCount").value(1));
    }

    @Test
    void mergeRejectsMergedTargetAndReparentsSubIssues() throws Exception {
        FeedbackItem source = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Source Epic").slug("source-epic").description("dup")
                .category("Feature").status(FeedbackStatus.NEED_YOUR_OPINION).sentimentTag(SentimentTag.FEATURE_REQUEST)
                .build());
        FeedbackItem target = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Target Epic").slug("target-epic").description("main")
                .category("Feature").status(FeedbackStatus.PLANNED).sentimentTag(SentimentTag.FEATURE_REQUEST)
                .build());
        FeedbackItem mergedTarget = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Already Merged").slug("already-merged").description("old")
                .category("Feature").status(FeedbackStatus.MERGED).sentimentTag(SentimentTag.NEUTRAL)
                .build());
        FeedbackItem child = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).parentFeedback(source).title("Migrating Sub-Issue").slug("migrating-sub")
                .description("belongs to source").category("Feature").status(FeedbackStatus.NEED_YOUR_OPINION)
                .sentimentTag(SentimentTag.FEATURE_REQUEST)
                .build());

        // Reject merging into MERGED target
        mockMvc.perform(post("/api/v1/admin/feedback/" + source.getId() + "/merge/" + mergedTarget.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Merge source into target and verify child is re-parented
        mockMvc.perform(post("/api/v1/admin/feedback/" + source.getId() + "/merge/" + target.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.target.subIssueCount").value(1))
                .andExpect(jsonPath("$.source.status").value("MERGED"));

        FeedbackItem reloadedChild = feedbackItemRepository.findById(child.getId()).orElseThrow();
        assertThat(reloadedChild.getParentFeedback()).isNotNull();
        assertThat(reloadedChild.getParentFeedback().getId()).isEqualTo(target.getId());
    }

    @Test
    void jsoupSanitizesXssFromFeedbackAndChangelogs() throws Exception {
        String dirtyHtml = "<p>Hello <b>world</b></p><script>alert('xss')</script><img src=\"x\" onerror=\"alert(2)\">";

        MvcResult fbRes = mockMvc.perform(post("/api/v1/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFeedbackRequest(
                                board.getId(), null, "Sanitize Check", dirtyHtml, "Security"))))
                .andExpect(status().isCreated())
                .andReturn();
        String fbDesc = objectMapper.readTree(fbRes.getResponse().getContentAsString()).get("description").asText();
        assertThat(fbDesc).contains("<b>world</b>").doesNotContain("<script>").doesNotContain("onerror").doesNotContain("alert(");

        MvcResult clRes = mockMvc.perform(post("/api/v1/announcement")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateChangelogRequest(
                                board.getId(), null, "Release 2.0", dirtyHtml, "v2.0.0", "v2.0.0",
                                "Admin", ChangelogStatus.PUBLISHED, null, "NEW-IN,SECURITY", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versionTag").value("v2.0.0"))
                .andExpect(jsonPath("$.labels").value("NEW-IN,SECURITY"))
                .andReturn();
        String clContent = objectMapper.readTree(clRes.getResponse().getContentAsString()).get("content").asText();
        assertThat(clContent).contains("<b>world</b>").doesNotContain("<script>").doesNotContain("onerror");
    }

    @Test
    void imageUploadAcceptsPngAndRejectsInvalidTypeOrOversize() throws Exception {
        MockMultipartFile validPng = new MockMultipartFile(
                "file", "screenshot.png", "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G', 1, 2, 3});
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/uploads/images").file(validPng))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("image/png"))
                .andExpect(jsonPath("$.url").value(org.hamcrest.Matchers.startsWith("/uploads/")))
                .andReturn();

        // Clean up uploaded file
        String storedName = objectMapper.readTree(uploadRes.getResponse().getContentAsString()).get("fileName").asText();
        Path storedPath = Paths.get("./uploads").resolve(storedName);
        assertThat(Files.exists(storedPath)).isTrue();
        Files.deleteIfExists(storedPath);

        // Reject unsupported type
        MockMultipartFile badType = new MockMultipartFile("file", "payload.svg", "image/svg+xml", "<svg/>".getBytes());
        mockMvc.perform(multipart("/api/v1/uploads/images").file(badType))
                .andExpect(status().isBadRequest());

        // Reject oversize (>5MB)
        MockMultipartFile tooBig = new MockMultipartFile("file", "huge.png", "image/png", new byte[5 * 1024 * 1024 + 10]);
        mockMvc.perform(multipart("/api/v1/uploads/images").file(tooBig))
                .andExpect(status().isBadRequest());
    }

    @Test
    void teamResolutionBroadcastSendsEmeraldDiscordEmbedAndEmailsMembersAndVoters() throws Exception {
        mockServer.enqueue(new MockResponse().setResponseCode(204));
        String webhookUrl = mockServer.url("/discord/platform-team").toString();

        // Team CRUD via Admin API
        MvcResult teamRes = mockMvc.perform(post("/api/v1/admin/boards/" + board.getId() + "/teams")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TeamRequest(
                                "Platform", webhookUrl, "lead@platform.local, dev@platform.local"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Platform"))
                .andReturn();
        UUID teamId = UUID.fromString(objectMapper.readTree(teamRes.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(get("/api/v1/admin/boards/" + board.getId() + "/teams")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Verify direct Discord embed dispatch + email broadcast
        TeamIssueResolvedEvent event = new TeamIssueResolvedEvent(
                board.getId(), board.getName(), board.getSlug(), UUID.randomUUID(), "fix-latency",
                "Fix API latency", "Reduced p95 from 800ms to 90ms", "Performance",
                SentimentTag.BUG, 14, "Platform", webhookUrl,
                "lead@platform.local, dev@platform.local, voter@example.com",
                List.of(new NotificationRecipient(voter.getEmail(), voter.getName())),
                "en"
        );

        discordWebhookService.dispatchTeamIssueResolved(event);
        RecordedRequest req = mockServer.takeRequest();
        JsonNode embed = objectMapper.readTree(req.getBody().readUtf8()).get("embeds").get(0);
        assertThat(embed.get("title").asText()).isEqualTo("Issue Resolved by Platform");
        assertThat(embed.get("color").asInt()).isEqualTo(0x10B981);

        emailNotificationService.sendTeamResolutionEmails(event);
        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(3)).send(mailCaptor.capture());
        Set<String> recipients = mailCaptor.getAllValues().stream()
                .flatMap(m -> Arrays.stream(m.getTo()))
                .collect(Collectors.toSet());
        assertThat(recipients).containsExactlyInAnyOrder(
                "lead@platform.local", "dev@platform.local", "voter@example.com");

        // Cleanup team unassigns without error
        mockMvc.perform(delete("/api/v1/admin/boards/" + board.getId() + "/teams/" + teamId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void moderationQueueApprovalAndRoadmapVisibilityWork() throws Exception {
        // Enable require_approval
        mockMvc.perform(patch("/api/v1/admin/boards/" + board.getId() + "/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateBoardSettingsRequest(
                                null, null, true, null, null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requireApproval").value(true));

        // Anonymous submission goes into moderation queue
        MvcResult fbRes = mockMvc.perform(post("/api/v1/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFeedbackRequest(
                                board.getId(), null, "Needs Approval", "Pending moderation item", "Feature"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.approved").value(false))
                .andReturn();
        String fbId = objectMapper.readTree(fbRes.getResponse().getContentAsString()).get("id").asText();

        // Hidden from public board
        mockMvc.perform(get("/api/v1/board/octocat-board"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback.content", hasSize(0)));

        // Present in admin moderation queue
        mockMvc.perform(get("/api/v1/admin/boards/" + board.getId() + "/moderation-queue")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Approve & move to PLANNED
        mockMvc.perform(post("/api/v1/admin/feedback/" + fbId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(true));

        mockMvc.perform(patch("/api/v1/admin/feedback/" + fbId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFeedbackStatusRequest(FeedbackStatus.PLANNED, null))))
                .andExpect(status().isOk());

        // Visible on roadmap initially
        mockMvc.perform(get("/api/v1/roadmap").param("boardSlug", "octocat-board"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planned", hasSize(1)));

        // Hide from roadmap
        mockMvc.perform(patch("/api/v1/admin/feedback/" + fbId + "/visibility")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateVisibilityRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibleOnRoadmap").value(false));

        mockMvc.perform(get("/api/v1/roadmap").param("boardSlug", "octocat-board"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planned", hasSize(0)));
    }

    @Test
    void projectViewsCrudAndInlineOptimisticLockingWork() throws Exception {
        // Create & list Project Octocat view
        MvcResult viewRes = mockMvc.perform(post("/api/v1/admin/boards/" + board.getId() + "/project-views")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProjectViewRequest(
                                "Triage Grid", ProjectViewType.TABLE, "{\"sort\":\"votes\",\"columns\":[\"status\",\"labels\"]}"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.viewType").value("TABLE"))
                .andReturn();
        String viewId = objectMapper.readTree(viewRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/admin/boards/" + board.getId() + "/project-views")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/v1/admin/boards/" + board.getId() + "/project-views/" + viewId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Inline update with @Version optimistic lock check
        Team team = teamRepository.save(Team.builder().board(board).name("Core").build());
        FeedbackItem item = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Original Title").slug("original-title").description("desc")
                .category("Feature").status(FeedbackStatus.NEED_YOUR_OPINION).sentimentTag(SentimentTag.FEATURE_REQUEST)
                .build());
        long initialVersion = item.getVersion();

        // Valid update advances version
        MvcResult updatedRes = mockMvc.perform(patch("/api/v1/admin/feedback/" + item.getId() + "/inline")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new InlineUpdateFeedbackRequest(
                                "Renamed Title", FeedbackStatus.IN_PROGRESS, null,
                                admin.getId(), false, team.getId(), false,
                                "Q2,UI/UX", "<b>Internal</b><script>bad()</script>", true, initialVersion))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Renamed Title"))
                .andExpect(jsonPath("$.assignedTeamName").value("Core"))
                .andExpect(jsonPath("$.assigneeName").value("Admin User"))
                .andExpect(jsonPath("$.labels").value("Q2,UI/UX"))
                .andReturn();
        JsonNode updatedJson = objectMapper.readTree(updatedRes.getResponse().getContentAsString());
        assertThat(updatedJson.get("notes").asText()).contains("<b>Internal</b>").doesNotContain("<script>");
        assertThat(updatedJson.get("version").asLong()).isGreaterThan(initialVersion);

        // Stale expectedVersion returns 409 Conflict
        mockMvc.perform(patch("/api/v1/admin/feedback/" + item.getId() + "/inline")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new InlineUpdateFeedbackRequest(
                                "Stale Overwrite", null, null, null, false, null, false, null, null, null, initialVersion))))
                .andExpect(status().isConflict());
    }

    @Test
    void scheduledChangelogPublishesWhenDueAndDraftStaysHidden() throws Exception {
        // Draft stays hidden
        mockMvc.perform(post("/api/v1/announcement")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateChangelogRequest(
                                board.getId(), null, "Draft Notes", "Work in progress", "v2.1.0", "v2.1.0",
                                "Admin", ChangelogStatus.DRAFT, null, "IMPROVED", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"));

        // Scheduled in the past becomes due immediately
        mockMvc.perform(post("/api/v1/announcement")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateChangelogRequest(
                                board.getId(), null, "Scheduled Launch", "Ready to ship", "v2.2.0", "v2.2.0",
                                "Admin", ChangelogStatus.SCHEDULED, Instant.now().minus(1, ChronoUnit.MINUTES),
                                "NEW-IN", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        // Before scheduler runs, public feed is empty
        mockMvc.perform(get("/api/v1/announcements").param("boardSlug", "octocat-board"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Run scheduler job deterministically
        int publishedCount = changelogService.publishDueScheduledChangelogs();
        assertThat(publishedCount).isEqualTo(1);

        // Now only the scheduled item is visible (draft still hidden)
        mockMvc.perform(get("/api/v1/announcements").param("boardSlug", "octocat-board"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Scheduled Launch"))
                .andExpect(jsonPath("$[0].status").value("PUBLISHED"));
    }

    @Test
    void csvExportStreamsIdeasWithEscapingAndSubIssueCount() throws Exception {
        FeedbackItem parent = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Export, \"Quoted\" Idea").slug("export-quoted-idea").description("desc")
                .category("Feature").status(FeedbackStatus.PLANNED).sentimentTag(SentimentTag.FEATURE_REQUEST)
                .labels("NEW-IN,PRIORITY").voteCount(9).build());
        feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).parentFeedback(parent).title("Sub Task A").slug("sub-task-a").description("child")
                .category("Feature").status(FeedbackStatus.NEED_YOUR_OPINION).sentimentTag(SentimentTag.NEUTRAL)
                .voteCount(1).build());
        voteRepository.save(Vote.builder().feedbackItem(parent).user(voter).build());

        MvcResult res = mockMvc.perform(get("/api/v1/admin/boards/" + board.getId() + "/export.csv")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();

        String csv = res.getResponse().getContentAsString();
        assertThat(csv).startsWith("id,title,status,category,sentiment,votes,sub_issue_count,labels,assignee,team,approved,visible_on_roadmap,created_at\n");
        assertThat(csv).contains("\"Export, \"\"Quoted\"\" Idea\",PLANNED,Feature,FEATURE_REQUEST,9,1,\"NEW-IN,PRIORITY\"");
    }

    @Test
    void analyticsTimeseriesAndPagedAdminFeedbackWork() throws Exception {
        FeedbackItem first = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Idea One").slug("idea-one").description("d1")
                .category("Feature").status(FeedbackStatus.PLANNED).sentimentTag(SentimentTag.FEATURE_REQUEST)
                .voteCount(3).build());
        feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Idea Two").slug("idea-two").description("d2")
                .category("Bug").status(FeedbackStatus.IN_PROGRESS).sentimentTag(SentimentTag.BUG)
                .voteCount(1).build());
        feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Idea Three").slug("idea-three").description("d3")
                .category("UX").status(FeedbackStatus.NEED_YOUR_OPINION).sentimentTag(SentimentTag.POSITIVE)
                .voteCount(0).build());
        feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Merged Idea").slug("merged-idea").description("d4")
                .category("Feature").status(FeedbackStatus.MERGED).sentimentTag(SentimentTag.NEUTRAL)
                .voteCount(0).build());
        voteRepository.save(Vote.builder().feedbackItem(first).user(voter).build());

        mockMvc.perform(get("/api/v1/admin/boards/" + board.getId() + "/analytics/timeseries")
                        .param("days", "14")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(14))
                .andExpect(jsonPath("$.points", hasSize(14)))
                .andExpect(jsonPath("$.points[13].feedbackCount").value(3))
                .andExpect(jsonPath("$.points[13].voteCount").value(1));

        mockMvc.perform(get("/api/v1/admin/boards/" + board.getId() + "/feedback/paged")
                        .param("page", "0")
                        .param("size", "2")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void votedByCurrentUserPersistsForFingerprintAndJwtAndClearsOnUnvote() throws Exception {
        FeedbackItem item = feedbackItemRepository.save(FeedbackItem.builder()
                .board(board).title("Persistent Upvote").slug("persistent-upvote").description("d")
                .category("Feature").status(FeedbackStatus.PLANNED).sentimentTag(SentimentTag.FEATURE_REQUEST)
                .voteCount(0).build());

        String fp = "web_fp_qa_test_123";

        // Initially false for anonymous fingerprint
        mockMvc.perform(get("/api/v1/feedback/" + item.getId()).header("X-Voter-Fingerprint", fp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votedByCurrentUser").value(false));

        // Vote via X-Voter-Fingerprint
        mockMvc.perform(post("/api/v1/vote/" + item.getId()).header("X-Voter-Fingerprint", fp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voted").value(true))
                .andExpect(jsonPath("$.voteCount").value(1));

        // Persists true across board, item slug, feedback id, and roadmap
        mockMvc.perform(get("/api/v1/board/octocat-board").header("X-Voter-Fingerprint", fp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback.content[0].votedByCurrentUser").value(true));
        mockMvc.perform(get("/api/v1/board/octocat-board/item/persistent-upvote").header("X-Voter-Fingerprint", fp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votedByCurrentUser").value(true));
        mockMvc.perform(get("/api/v1/roadmap").param("boardSlug", "octocat-board").header("X-Voter-Fingerprint", fp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.planned[0].votedByCurrentUser").value(true));

        // Different fingerprint sees false
        mockMvc.perform(get("/api/v1/feedback/" + item.getId()).header("X-Voter-Fingerprint", "other_fp"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votedByCurrentUser").value(false));

        // Unvote clears votedByCurrentUser back to false
        mockMvc.perform(post("/api/v1/vote/" + item.getId()).header("X-Voter-Fingerprint", fp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voted").value(false))
                .andExpect(jsonPath("$.voteCount").value(0));

        mockMvc.perform(get("/api/v1/feedback/" + item.getId()).header("X-Voter-Fingerprint", fp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votedByCurrentUser").value(false));

        // Authenticated JWT vote flow
        String voterToken = loginAndGetToken("voter@example.com", "User@123");
        mockMvc.perform(post("/api/v1/vote/" + item.getId()).header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voted").value(true));
        mockMvc.perform(get("/api/v1/feedback/" + item.getId()).header("Authorization", "Bearer " + voterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.votedByCurrentUser").value(true));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthLoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
