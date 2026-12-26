# RoundRobin Progress Tracker

Status legend: `[ ]` Pending · `[x]` Complete

## Phase Checklist

### Phase 0: Foundation & Local Infrastructure
- [x] Create monorepo folders (`backend/`, `frontend/`, `widget/`, `demo-site/`)
- [x] Create `docker-compose.yml` (PostgreSQL 16 + Mailpit; PostgreSQL mapped to host `5433:5432` to avoid conflict with `convoy_postgres`)
- [x] Create `ARCHITECTURE.md` with strict technical and multi-tenancy rules
- [x] Create `PROGRESS.md` with Phases 0–5 checklist and Verification Log
- [x] Start Docker containers (`docker compose up -d`) and verify PostgreSQL & Mailpit are running and healthy
- [x] Confirm all 4 folders, `ARCHITECTURE.md`, and `PROGRESS.md` exist

### Phase 1: Backend Core, Database Schema & Security
- [x] Scaffold Spring Boot (Java 21, Maven) project in `backend/` (`pom.xml`, `application.yml`, `application-test.yml`)
- [x] Configure PostgreSQL connection (`localhost:5433/roundrobin`), Flyway (`ddl-auto=validate`), and H2 test profile
- [x] Create initial Flyway migration (`V1__init_schema.sql`: `boards`, `users`, `api_keys`, `feedback_items`, `votes`, `comments`, `changelogs`)
- [x] Implement Spring Security stateless filter chain (JWT + `X-API-Key`), CORS, and JSON auth error handlers
- [x] Add global `@RestControllerAdvice` (`GlobalExceptionHandler`) with standardized `ErrorResponse` record
- [x] Configure SpringDoc OpenAPI (`bearerAuth` + `apiKeyAuth` schemes) and Swagger UI (`/swagger-ui.html`)
- [x] Implement auth, boards, feedback, idempotent voting, comments, roadmap, changelog APIs, and `DataSeeder` (`demo-app` + `admin@roundrobin.local`)

### Phase 2: Admin Moderation, Analytics, API Keys, Rate Limiting & White-Label
- [x] Add Flyway migration `V2__advanced_features.sql` (`api_keys` evolved with `active` + `last_used_at`, `webhooks` table, `feedback_items.sentiment_tag`)
- [x] Implement Admin moderation & settings endpoints (`PATCH /status`, `POST /merge`, `PATCH /spam`, `PATCH /boards/{id}/settings`) protected by `ADMIN` role
- [x] Implement keyword-based `SentimentClassifier` and `GET /api/v1/admin/boards/{id}/analytics` (PostgreSQL native SQL time-decay trending)
- [x] Implement board-scoped `X-API-Key` lifecycle (`POST /api/v1/admin/boards/{id}/api-keys`, `DELETE /api/v1/admin/api-keys/{keyId}`), SHA-256 hashing, and `ApiKeyAuthenticationFilter`
- [x] Add Bucket4j rate limiting on public `POST /api/v1/feedback` and `POST /api/v1/vote/{feedback_id}`
- [x] Add white-label host resolution (`GET /api/v1/board/resolve`) and TLS ask endpoint (`GET /api/v1/internal/verify-domain`)

### Phase 3: Frontend Dashboard & Public Board UI
- [x] Scaffold React + Vite + Bootstrap 5 app in `frontend/` (`npm run build` zero errors)
- [x] Multilingual UI via `react-i18next` (`en` and `hi` with navbar language toggle)
- [x] Implement auth views (register/login, JWT session handling) and JWT-protected `/admin` dashboard (Board creation, Moderation, Analytics, Changelog, White-Label/CNAME Settings, API Keys copy-once manager, Discord/Generic Webhooks + Send Test Message, Embed snippet generator)
- [x] Implement public white-label board (`/b/:slug`), item detail (`/b/:slug/item/:itemSlug`), 3-column Kanban roadmap (`/b/:slug/roadmap`), and changelog (`/b/:slug/changelog`)
- [x] Verify end-to-end with Antigravity Browser Agent (all 4 checks passed with zero console/CORS errors)

### Phase 4: Embeddable Widget & Demo Site
- [x] Configure backend CORS and `Content-Security-Policy: frame-ancestors *` on `/embed/**` and public `/api/v1/**` routes while protecting `/admin` and `/api/v1/admin/**` (`frame-ancestors 'none'`, `X-Frame-Options: DENY`)
- [x] Add chromeless `/embed/:slug` route (Feedback, Roadmap, Changelog tabs sized for `420px × 600px` modal iframe)
- [x] Create `RoundRobin/widget/widget.js` loader script and reusable `RoundRobin/widget/src/RoundRobinWidget.jsx` component
- [x] Build standalone PulseCRM demo storefront (`RoundRobin/demo-site/index.html`) embedding `widget.js` and a "Push Feedback via Public API" (`X-API-Key`) form
- [x] Verify end-to-end with Antigravity Browser Agent (widget modal iframe loads without CORS/CSP errors, submits feedback visible on `/b/demo-app`, Public API form returns `HTTP 201` with `sentimentTag: BUG`)

### Phase 5: Event-Driven Webhooks, Email Notifications, i18n & Production Packaging
- [x] Enable `@EnableAsync` and publish `FeedbackCreatedEvent`, `FeedbackStatusChangedEvent`, `AnnouncementPublishedEvent` (`AFTER_COMMIT` async listeners)
- [x] Implement `DiscordWebhookService` using Spring `RestClient` with color-coded Rich Embeds (`NEW FEEDBACK`: purple, `PLANNED`: blue, `IN_PROGRESS`: amber, `COMPLETED`: green), `GENERIC` HMAC-SHA256 (`X-RoundRobin-Signature`) + 3× retry on 5xx, and `POST /api/v1/admin/webhooks/{id}/test`
- [x] Implement `EmailNotificationService` (`JavaMailSender` → Mailpit `localhost:1025`) with `messages.properties`, `messages_en.properties`, and `messages_hi.properties`
- [x] Add `backend/Dockerfile`, `frontend/Dockerfile`, `Caddyfile.example` (`on_demand_tls` → `/api/v1/internal/verify-domain`), and root `README.md`
- [x] Verify with MockWebServer JUnit tests (`19/19`), `npm run build`, live webhook delivery (`HTTP 204`), and Browser Agent Mailpit email check (`http://localhost:8025`)

### Phase 6: Backend SaaS Parity (Team Invites, Voter Emails, Moderation & Bulk Seeder)
- [x] Add Flyway migration `V3__team_invites_and_polish.sql` (`team_invites`, `board_members`, `changelogs.version`/`author_name`, `CLOSED` status in `feedback_items`)
- [x] Implement team management endpoints (`POST /api/v1/team/invite`, `GET /api/v1/team/invite/{token}`, `POST /api/v1/team/invite/accept`, `GET /api/v1/team/members`, `DELETE /api/v1/team/member/{userId}`) with async Mailpit invite email
- [x] Upgrade `EmailNotificationService` to email deduplicated creator + all authenticated voters on transition to `COMPLETED`
- [x] Add `DELETE /api/v1/admin/feedback/{id}` (clears `merged_into_id` FKs before deleting), `version`/`authorName` on changelog APIs, and `GET /api/v1/auth/me`
- [x] Add idempotent `BulkSeedService` (`DataSeeder` + `POST /api/v1/admin/seed-bulk`) populating 22 realistic items across `OPEN`/`PLANNED`/`IN_PROGRESS`/`COMPLETED`/`CLOSED`, authenticated votes, comments, and versioned changelogs
- [x] Verify `mvn test` (`23/23` passed) and live `POST /api/v1/team/invite` email arrival in Mailpit (`http://localhost:8025`)

### Phase 7: Linear-Inspired Tailwind CSS & Flux Purple UI Redesign
- [x] Remove Bootstrap 5 & `bootstrap-icons`; install `tailwindcss`, `postcss`, `autoprefixer`, `lucide-react`, `sonner`, `clsx`, `tailwind-merge`
- [x] Add Manrope, Inter, and JetBrains Mono fonts, Flux Purple (`#6E56CF`), Obsidian dark / Crisp light dual-theme `ThemeProvider`, `.dark .noise-bg` overlay, and status pill palettes (`blue-500/10`, `amber-500/10`, `emerald-500/10`, `zinc-500/10`)
- [x] Add SaaS `LandingPage` (`/`), `AuthPage` (`/login`, `/register`), and `AcceptInvitePage` (`/accept-invite?token=...`)
- [x] Refactor admin into fixed `240px` dark sidebar `AdminLayout` with 7 dedicated routes (`/admin/dashboard`, `/admin/feedback`, `/admin/roadmap`, `/admin/changelog`, `/admin/team`, `/admin/integrations`, `/admin/settings`)
- [x] Rebuild public white-label views (`/b/:slug`, `/b/:slug/item/:itemSlug`, `/b/:slug/roadmap`, `/b/:slug/changelog` with version badges, `/embed/:slug`) preserving `EN`/`हिन्दी` toggle
- [x] Confirm `npm run build` passes with zero errors (`35.37 kB` CSS / `6.82 kB` gzipped)
- [ ] Complete Browser Agent visual check on `localhost:5173` (paused: `execute_url` permission prompt timed out after 60s)

### Phase 8: Widget Design Alignment, Ops Scripts & Documentation
- [x] Align `/embed/:slug` with Tailwind/Manrope/Inter/Flux Purple aesthetic and polish `widget/widget.js` (modern shadow, hover scale, SVG close icon, smooth modal transitions, Escape-key close, mobile bottom-sheet drawer)
- [x] Update `demo-site/index.html` default widget color to `#6E56CF`
- [x] Create executable `scripts/check_services.sh` and `scripts/dev-up.sh`
- [x] Update root `README.md` with all routes, team invite workflow, Discord/HMAC webhook setup, and script usage
- [x] Verify `./scripts/check_services.sh` (all 6 services UP & healthy), `mvn test` (`23/23` passed), and `npm run build` (0 errors)
- [ ] Complete Browser Agent widget check on `http://localhost:5175/index.html` (paused: `execute_url` permission prompt timed out after 60s)

## Phase 9: FeedBear Workflows, Sub-Issues, Team Resolution Broadcasts & Project Octocat (`V4`) `[x]`
*(Note: Because `V3__team_invites_and_polish.sql` was already applied in Phase 6, this backend upgrade ships as non-destructive migration `V4__feedbear_octocat_teams.sql` to preserve Flyway checksums.)*
- [x] Flyway `V4__feedbear_octocat_teams.sql`: expanded `feedback_items.status` (`NOT_SET`, `NOT_NOW`, `NEED_YOUR_OPINION`, `PLANNED`, `IN_PROGRESS`, `DONE`, `MERGED`, migrating `OPEN` → `NEED_YOUR_OPINION`, `COMPLETED` → `DONE`, `CLOSED` → `NOT_NOW`), added `parent_feedback_id`, `assigned_team_id`, `assignee_id`, `notes`, `labels`, `approved`, `visible_on_roadmap`, `@Version version`; added `boards.require_approval`, `teams`, `project_views`, `feedback_attachments`; updated `changelogs` with `status` (`DRAFT`/`SCHEDULED`/`PUBLISHED`), `scheduled_at`, `labels`, `version_tag`
- [x] Sub-issues (`POST/GET /api/v1/feedback/{parentId}/sub-issues`) enforcing max 1-level nesting; duplicate merge rejects `MERGED` targets and automatically re-parents sub-issues
- [x] Jsoup (`org.jsoup:jsoup:1.18.3`, `Safelist.relaxed()`) HTML sanitization on feedback descriptions, inline notes, and changelog content; validated image upload (`POST /api/v1/uploads/images`, PNG/JPEG/WEBP, max 5MB, served under `/uploads/**`)
- [x] Team CRUD (`/api/v1/admin/boards/{id}/teams`) + `TeamIssueResolvedEvent` (`AFTER_COMMIT`, `@Async`) sending emerald-green (`0x10B981`) Discord Rich Embed (`"Issue Resolved by [Team Name]"`) and emails to `team.member_emails` + creator + authenticated voters
- [x] Moderation queue (`GET /api/v1/admin/boards/{id}/moderation-queue`), approve (`POST /api/v1/admin/feedback/{id}/approve`), reject/delete (`DELETE /api/v1/admin/feedback/{id}` clearing parent refs), and roadmap visibility (`PATCH /api/v1/admin/feedback/{id}/visibility`)
- [x] Project Octocat saved views (`GET/POST/PATCH/DELETE /api/v1/admin/boards/{id}/project-views`), inline patch (`PATCH /api/v1/admin/feedback/{id}/inline`) with `@Version` optimistic locking (`409 Conflict`), 60s `@EnableScheduling` changelog publisher (`ChangelogScheduler`), and RFC 4180 CSV export (`GET /api/v1/admin/boards/{id}/export.csv`)
- [x] Full `mvn test` (`32/32` passed) and live PostgreSQL 16 Flyway `v4` migration verified

## Phase 10: SurveySparrow UI, FeedBear Portal, Tiptap Editor & Project Octocat Frontend
- [x] Removed Bootstrap completely (`NO_BOOTSTRAP_FOUND`); installed `framer-motion`, `@tiptap/react`, `@tiptap/starter-kit`, `@tiptap/extension-link`, `@tiptap/extension-image`, `@tiptap/pm`
- [x] SurveySparrow aesthetic: `Plus Jakarta Sans` + `Inter` + `JetBrains Mono`, `#FFFFFF` / `#0F172A` / `#111827` CTAs / `#00BFA6`–`#0EA5E9` accents / `#0B1120` dark contrast sections
- [x] Landing Page (`/`): sticky white navbar + dark 2-column `#111827` language popover (`ENG ⌄`), interactive hero upvote card, sticky stacked pastel feature cards (mint/sky/blue/lavender), **"Go from zero to insight in minutes"** dark glowing-orb Framer Motion flow, floating 3D tool cloud, dark footer with `Press [Space] to start`
- [x] FeedBear Public Portal (`/b/:slug`, `/item/:itemSlug`, `/roadmap`, `/changelog`): emoji status filter dropdown (`All`, `Not done`, `Not set`, `Not now`, `Need your opinion`, `Planned`, `In progress`, `Done`), Tiptap rich-text rendering, image gallery, Sub-Issues with live completion progress bar, 4-column roadmap respecting `visibleOnRoadmap`, colored changelog pills (`NEW-IN`, `FIXED`, `IMPROVED`, `UI/UX`, `SECURITY`, `INTEGRATIONS`)
- [x] Admin Workspace: `/admin/projects` (Project Octocat table with saved view tabs, inline editing, optimistic locking, `Ctrl + Space` quick-add), `/admin/moderation` (approve/reject queue, merge modal, visibility toggle, CSV export), `/admin/changelog` (Tiptap editor, image upload, colored labels, draft/publish/scheduled), `/admin/teams` (resolving teams + test broadcast + invites), `/admin/analytics`, `/admin/integrations`, `/admin/settings` (`requireApproval`, white-label, CNAME)
- [x] `npm run build` (`vite build`: 0 errors, `1.44s`) and live backend API + Mailpit team broadcast verification
- [ ] Complete Browser Agent visual check on `http://localhost:5173` (paused: `execute_url` permission prompt timed out after 60s)

## Phase 11: SurveySparrow Widget Sync & Final Full-Stack Verification
- [x] Restyled `/embed/:slug` to crisp white + `#111827` + `#00BFA6` teal SurveySparrow design with FeedBear **Attach Images** upload (`POST /api/v1/uploads/images`, PNG/JPEG/WEBP, max 5MB, thumbnails & remove)
- [x] Polished `widget/widget.js` (spring `cubic-bezier(.34,1.56,.64,1)` transitions, Escape close, responsive mobile bottom-sheet drawer, `#111827` trigger + `#00BFA6` dot) and updated `widget/src/RoundRobinWidget.jsx` + `demo-site/index.html` defaults to `#00BFA6`
- [x] Verified `scripts/check_services.sh` & `scripts/dev-up.sh` executable (`chmod +x`) and updated root `README.md` with Project Octocat, Sub-Issues, Team Resolution Broadcasts, Tiptap Editor, and SurveySparrow UI
- [x] Verified `mvn test` (`32/32` passed), `npm run build` (0 errors, `1.46s`), `./scripts/check_services.sh` (all 6 services UP), `widget.js` (`200`), `/embed/demo-app` (`200`, `CSP: frame-ancestors *`), and `POST /api/v1/uploads/images` → `GET /uploads/...` (`201` / `200`)
- [ ] Complete Browser Agent widget check on `http://localhost:5175/index.html` (paused: `execute_url` permission prompt timed out after 60s)

## Phase 12 (Requested as Brand & Polish Phase 9): Official Brand Assets, SurveySparrow Deck, Live Demo Chooser, Recharts Analytics & Project Octocat Pagination
- [x] Sliced `RoundRobin/assets/RoundRobin.png` (`1536×1024`) into transparent PNGs in `frontend/public/brand/` (`logo-light.png`, `icon-teal.png`, `logo-dark.png`, `icon-dark.png`, `favicon.png`, `favicon-64.png`, `favicon-192.png`) and copied `favicon.png` & `icon-teal.png` to `widget/assets/`; wired into `frontend/index.html` and `widget/widget.js`
- [x] Rebuilt SurveySparrow `/` with `logo-light.png` sticky navbar (`h-[72px]`), exact hero proportions, 5-tab sticky folder-card deck (`min-h-[420vh]`), rich `#0B1120` glowing-orb flow (`icon-teal.png`, SVG energy beams, sonar rings), floating 3D tool cloud, and dark footer with `logo-dark.png`
- [x] Separated general platform showcase pages `/roadmap` and `/changelog` (no `demo-app` login) + built 2-path `/live-demo` chooser (`Dummy Demo Workspace` → login vs. `Test with Your Own Website` → auto-creates custom board on signup/login)
- [x] Added backend `GET /api/v1/admin/boards/{id}/analytics/timeseries?days=30` (excludes `MERGED`) and `GET /api/v1/admin/boards/{id}/feedback/paged?page=&size=&status=&q=` with JUnit test coverage
- [x] Redesigned `/admin/*` with `240px` Linear × Stripe sidebar, `logo-light.png`/`logo-dark.png`, Dark/Light theme toggle (`localStorage`), and **Recharts** dashboard (`AreaChart`, Donut `PieChart`, horizontal `BarChart`, vote-share leaderboard)
- [x] Upgraded `/admin/projects` with **Paginated List** vs. **Structured Table** view switcher, `Ctrl + Space` quick-add, and backend pagination (`10`/`25`/`50` per page)
- [x] Fixed `/changelog` timeline dot overlap and added `<ScrollToTop />` on route navigation
- [x] `mvn test` (`33/33` passed), `vite build` (0 errors), live API & asset probes (`200`), and Browser Agent verified `/`, `/roadmap`, `/changelog`, `/live-demo`, and login (0 console errors)
- [ ] Complete Browser Agent visual check on `/admin/dashboard` & `/admin/projects` (paused: `execute_url` permission timeout after 60s)

## Phase 13 (Requested as Phase 10): Liquid Glass Polish, Curved Folder Deck, Magnetic Portal, Upvote Persistence & Final QA `[x]`
- [x] Rebuilt `#features` into full-viewport (`min-h-[calc(100vh-140px)]`) curved-shoulder SVG folder tabs (`#EDFCF8`, `#ECF9FD`, `#EFF6FF`, `#F3F4FF`, `#F8F2FF`) with rich multi-layer right mockups and bottom `✦` sparkle pills
- [x] Rebuilt **"Go from zero to insight in minutes"** (`#0B1120`) into a **thread-free magnetic portal animation** (zero lines/wires; floating chips & app tiles absorbed into the glowing `icon-teal.png` hub, structured insight cards emerging rightward)
- [x] Fixed upvote button persistence end-to-end: added batched `votedByCurrentUser` on `FeedbackItemResponse` (`BoardService`, `RoadmapService`, `GET /api/v1/feedback/{id}`, `VoteRepository`), automatic `X-Voter-Fingerprint` header in `api.js`, and reusable spring-pop solid `#00BFA6` teal `<UpvoteButton>` (verified persisted across hard refresh in Chrome!)
- [x] Added Liquid Glass utilities (`.liquid-glass`, `.liquid-glass-dark`, `.liquid-glass-pill`, `.admin-mesh-canvas`) across `/admin/*` sidebar, top command bar, KPI cards, and Recharts panels + silenced React Router v7 future warnings
- [x] Fixed `ASSIGNEE`/`TEAM` column widths in `AdminProjectsPage.jsx` and `LanguageToggle.jsx` popover width
- [x] Full verification: **`mvn test` (`34/34` passed)**, **`vite build` (0 errors, `2.00s`)**, `./scripts/check_services.sh` (`6/6 UP`), live edge-case QA matrix PASS, Browser Agent E2E **PASS (`0 errors, 0 warnings`)**, and published `FINAL_QA_REPORT.md`

---

## Verification Log

### Phase 0 — Completed (`2026-12-25 23:27:02 IST` / `2026-12-25T17:57:02Z`)

**Note:** Host port `5432` was already allocated by existing container `convoy_postgres`. Per user approval, `roundrobin-postgres` is mapped to host port `5433:5432` so `convoy_postgres` remains running untouched.

#### 1. Workspace Structure Check (`ls -la`)
```text
total 32
drwxr-xr-x@  9 sumit  staff   288 Dec 25 23:19 .
drwx------+ 35 sumit  staff  1120 Dec 25 23:08 ..
-rw-r--r--@  1 sumit  staff  7976 Dec 25 23:26 ARCHITECTURE.md
-rw-r--r--@  1 sumit  staff  2759 Dec 25 23:19 PROGRESS.md
drwxr-xr-x@  3 sumit  staff    96 Dec 25 23:19 backend
drwxr-xr-x@  3 sumit  staff    96 Dec 25 23:19 demo-site
-rw-r--r--@  1 sumit  staff   877 Dec 25 23:26 docker-compose.yml
drwxr-xr-x@  3 sumit  staff    96 Dec 25 23:19 frontend
drwxr-xr-x@  3 sumit  staff    96 Dec 25 23:19 widget
```

#### 2. Container Startup (`docker compose up -d`)
```text
[+] up 2/2
 ✔ Container roundrobin-mailpit  Running                                    0.0s
 ✔ Container roundrobin-postgres Recreated                                  0.0s
[+] up 2/2
 ✔ Container roundrobin-mailpit  Running                                    0.0s
 ✔ Container roundrobin-postgres Started                                    0.1s
```

#### 3. Container Health Verification (`docker ps --filter "name=roundrobin-" --format "table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}"`)
```text
NAMES                 IMAGE                    STATUS                   PORTS
roundrobin-postgres   postgres:16-alpine       Up 6 seconds (healthy)   0.0.0.0:5433->5432/tcp, [::]:5433->5432/tcp
roundrobin-mailpit    axllent/mailpit:latest   Up 5 minutes (healthy)   0.0.0.0:1025->1025/tcp, [::]:1025->1025/tcp, 0.0.0.0:8025->8025/tcp, [::]:8025->8025/tcp
```

**Result:** Both PostgreSQL 16 and Mailpit are running and `(healthy)`. All 4 monorepo folders, `docker-compose.yml`, `ARCHITECTURE.md`, and `PROGRESS.md` are present.

### Phase 1 — Completed (`2026-12-25 23:38:44 IST` / `2026-12-25T18:08:44Z`)

**Environment Notes:**
- Installed Maven `3.10.3` via Homebrew; invoked with `JAVA_HOME=/opt/homebrew/opt/openjdk@21` to target Java 21 LTS (since Homebrew's default `mvn` pointed to OpenJDK 27).
- Live PostgreSQL testing caught Hibernate 6's `ERROR: function lower(bytea) does not exist` when binding a `NULL` category parameter in JPQL; replaced with `JpaSpecificationExecutor<FeedbackItem>` criteria predicates in `BoardService`.

#### 1. Test Suite (`JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml test`)
```text
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.util.SlugUtilsTest
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.RoundRobinApiIntegrationTest
Results:
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS (Total time: 4.463 s)
```

#### 2. Live Server & Endpoint Checks (`http://localhost:8080`, PostgreSQL 16 on `localhost:5433`)
- Spring Boot started cleanly (`Tomcat started on port 8080`, Flyway `V1__init_schema.sql` validated/applied, `DataSeeder` seeded `demo-app` board, `admin@roundrobin.local`, 6 feedback items, 2 comments, 2 changelogs; idempotent skip confirmed on restart).
- `GET /api/v1/board/demo-app` → `HTTP 200` (`totalElements: 6`, sorted by `votes`).
- `GET /api/v1/board/demo-app?status=PLANNED&category=Feature&sort=votes` → `HTTP 200` (`totalElements: 1`, `Dark mode support`).
- `GET /api/v1/board/demo-app?sort=trending` → `HTTP 200`.
- `POST /api/v1/feedback` (anonymous on `demo-app`) → `HTTP 201` (`id: ab078b7a-429c-4708-b22a-a397ca290234`, `slug: live-api-smoke-test-idea`, `voteCount: 0`).
- `POST /api/v1/vote/ab078b7a-429c-4708-b22a-a397ca290234` (`voterFingerprint: verify-fp-1`) → `HTTP 200` (`voted: true, voteCount: 1`); repeat call → `HTTP 200` (`voted: false, voteCount: 0`).
- `POST /api/v1/feedback/ab078b7a-429c-4708-b22a-a397ca290234/comments` → `HTTP 201` (`authorName: Smoke Tester`, `isOfficial: false`).
- `GET /api/v1/roadmap?boardSlug=demo-app` → `HTTP 200` (grouped into `planned`, `inProgress`, `completed`).
- `GET /api/v1/announcements?boardSlug=demo-app` → `HTTP 200` (2 seeded announcements).
- `POST /api/v1/auth/login` (`admin@roundrobin.local` / `Admin@123`) → `HTTP 200` (JWT Bearer token issued, role `ADMIN`).
- `GET /swagger-ui.html` (followed redirect) → `HTTP 200`; `GET /v3/api-docs` → `HTTP 200`.

**Note:** Mailpit SMTP integration (`localhost:1025`) remains scheduled for a later phase if needed.

### Phase 2 — Completed (`2026-12-25 23:45:20 IST` / `2026-12-25T18:15:20Z`)

#### 1. Test Suite (`JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml test`)
```text
Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase2AdvancedFeaturesIntegrationTest
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.util.SlugUtilsTest
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.RoundRobinApiIntegrationTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.service.SentimentClassifierTest
Results:
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS (Total time: 6.397 s)
```

#### 2. Live PostgreSQL 16 Verification (`http://localhost:8080`, `V2__advanced_features.sql` applied)
- `POST /api/v1/auth/login` (`admin@roundrobin.local` / `Admin@123`) → `200 ADMIN`.
- `POST /api/v1/admin/boards/{demoAppId}/api-keys` → `201` (prefix `rr_live_84acb0`, raw key length `56`, stored only as SHA-256 hash).
- `POST /api/v1/feedback` with valid `X-API-Key` (`"Dashboard crashes when exporting big CSV"`) → `201` (`id: 446c872b-1afd-410d-a8aa-e34d2917f44d`, `sentimentTag: BUG`).
- `POST /api/v1/feedback` with invalid `X-API-Key` → `401 Invalid or revoked API key`.
- `GET /api/v1/admin/boards/{demoAppId}/analytics` (PostgreSQL native SQL time-decay query) → `200` (`total: 8`, `trendingTop: Keyboard shortcuts for triage`, `BUG: 1`, `NEUTRAL: 7`).
- `GET /api/v1/internal/verify-domain?domain=nonexistent.example.com` → `404`.
- `DELETE /api/v1/admin/api-keys/{keyId}` → `204`; subsequent `GET /api/v1/board/demo-app` with revoked key → `401`.

### Phases 3 & 4 — Completed (`2026-12-26 00:10:28 IST` / `2026-12-25T18:40:28Z`)

**Issue Found & Fixed During Live Browser Verification:**
- Live Chrome verification caught that `publicWidgetConfig` in `CorsConfig.java` omitted `Authorization` from `allowedHeaders`, causing `OPTIONS` preflight `403` errors on `/api/v1/announcements` and `/api/v1/board/demo-app` when signed in as admin. Added `"Authorization"` to `publicWidgetConfig.setAllowedHeaders(...)` and added a regression test in `Phase2AdvancedFeaturesIntegrationTest`.

#### 1. Builds & Backend Tests
- Backend `mvn test` (`JAVA_HOME=/opt/homebrew/opt/openjdk@21`): **`Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`).
- Frontend `npm run build`: **0 errors** (`dist/assets/index-BOtb2Z5m.js`, `286.50 kB`, built in `377ms`).

#### 2. Framing Headers & CORS Verification
- `http://localhost:5174/widget.js` → `200`; `http://localhost:5175/index.html` → `200`.
- `http://localhost:5173/embed/demo-app` → `200`, `Content-Security-Policy: frame-ancestors *`.
- `http://localhost:5173/admin` → `200`, `Content-Security-Policy: frame-ancestors 'none'`, `X-Frame-Options: DENY`.
- `http://localhost:8080/api/v1/board/demo-app` (`Origin: http://localhost:5175`) → `200`, `CSP: frame-ancestors *`, `ACAO: http://localhost:5175`.
- `http://localhost:8080/api/v1/admin/boards` → `200`, `CSP: frame-ancestors 'none'`, `X-Frame-Options: DENY`.

#### 3. Antigravity Browser Agent End-to-End Verification
- **Phase 3 — Submit & Upvote (`/b/demo-app`):** Submitted `"Browser E2E Dark Chart Mode"` (`POST /api/v1/feedback` → `201`, `voteCount: 0`, `sentimentTag: FEATURE_REQUEST`), upvoted (`POST /api/v1/vote/{id}` → `200`, `voteCount: 1`). **PASS**
- **Phase 3 — Multilingual Toggle (`EN` ↔ `हिन्दी`):** Verified navbar, filters, badges, buttons, and footer switched cleanly between Hindi (`फ़ीडबैक`, `रोडमैप`, `विचार भेजें`, `राउंडरॉबिन द्वारा संचालित`) and English. **PASS**
- **Phase 3 — Admin Moderation & Roadmap (`/admin` → `/b/demo-app/roadmap`):** Logged in as `admin@roundrobin.local`, loaded all 11 items with zero CORS errors, changed `"Browser E2E Dark Chart Mode"` to `IN_PROGRESS` (`PATCH` → `200`), confirmed `"In Progress"` column count = `3` including the moved item. **PASS**
- **Phase 3 — White-Label Toggle:** Enabled `whiteLabelEnabled` via `/admin` Settings (`PATCH` → `200`), confirmed `"Powered by RoundRobin"` footer disappeared on `/b/demo-app` both signed out and signed in. **PASS**
- **Phase 4 — Widget & Chromeless Iframe (`http://localhost:5175/index.html`):** Clicked floating `"Feedback"` button from `widget.js`, verified `/embed/demo-app` iframe loaded with zero CORS/CSP errors, submitted `"Widget Modal Test Idea"` inside the modal, confirmed it appeared on `/b/demo-app` (`total: 11`). **PASS**
- **Phase 4 — Demo Site Public API (`X-API-Key`):** Submitted `"Browser Public API Test"` (`Bug`, `"App throws a 500 error on export from PulseCRM demo site"`) via the storefront form → `OPTIONS 200` + `POST 201`, badge displayed **`HTTP 201`**, response returned **`"sentimentTag": "BUG"`**. **PASS**

Recordings: `recording.mp4`, `recording_2.mp4` (in conversation artifacts).

### Phase 5 — Completed (`2026-12-26 00:20:12 IST` / `2026-12-25T18:50:12Z`)

**Issue Found & Fixed During Testing:**
- Spring Boot `MessageSourceAutoConfiguration` did not activate without a base `messages.properties` bundle. Added `MessageConfig.java` (`ResourceBundleMessageSource`, UTF-8, `fallbackToSystemLocale=false`) and base `messages.properties` alongside `messages_en.properties` and `messages_hi.properties`.

#### 1. Builds & Full Test Suite
- Backend `mvn test` (`JAVA_HOME=/opt/homebrew/opt/openjdk@21`): **`Tests run: 19, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `7.655 s`):
  - `Phase2AdvancedFeaturesIntegrationTest`: 6/6
  - `RoundRobinApiIntegrationTest`: 6/6
  - `Phase5WebhooksAndEventsTest` (OkHttp `MockWebServer`): 4/4 (Discord Rich Embed colors/fields, Generic HMAC-SHA256 `X-RoundRobin-Signature` + 3× retry on 5xx, `POST /api/v1/admin/webhooks/{id}/test`, EN/HI `MessageSource` bundles)
  - `SlugUtilsTest`: 2/2
  - `SentimentClassifierTest`: 1/1
- Frontend `npm run build`: **0 errors** (`dist/assets/index-BOtb2Z5m.js`, `286.50 kB`, built in `354ms`).

#### 2. Live Webhook Test Delivery (`POST /api/v1/admin/webhooks/{id}/test`)
```text
TEST WEBHOOK: 200 {"delivered": true, "statusCode": 204, "message": "Test message delivered successfully (HTTP 204)."}
EMBED TITLE: Test Notification — Demo App
EMBED COLOR: 0x8b5cf6
EMBED FIELDS: 4
```

#### 3. Mailpit End-to-End Verification (Antigravity Browser Agent)
- Changed `"Dark mode support"` (authored by `admin@roundrobin.local`) from `Planned` to `In Progress` in `http://localhost:5173/admin` → success banner `"Updated status to IN_PROGRESS"`.
- Opened Mailpit (`http://localhost:8025`) → confirmed arrival of email:
  - **From:** `noreply@roundrobin.local`
  - **To:** `admin@roundrobin.local`
  - **Subject:** `[Demo App] Your feedback "Dark mode support" is now IN_PROGRESS`
  - **Link in body:** `http://localhost:5173/b/demo-app/item/dark-mode-support` (confirmed clickable)
- Recording: `recording_3.mp4` (in conversation artifacts).

---

## Final Project Readiness Summary

The RoundRobin full-stack platform is built, running live across all 6 services, and verified by automated tests (`32/32` JUnit + `vite build` 0 errors + live API/Mailpit/upload probes). Only the final interactive Browser Agent visual checks for `localhost:5173` and `localhost:5175` await user approval of Chrome's `execute_url` prompt.

- **Infrastructure (`docker-compose.yml`):** PostgreSQL 16 (`localhost:5433`, healthy) and Mailpit (`SMTP :1025`, `UI :8025`, healthy).
- **Database & Migrations (`V1`–`V4`):** `boards` (with `require_approval`), `users`, `api_keys`, `webhooks`, `team_invites`, `board_members`, `teams`, `project_views`, `feedback_attachments`, `feedback_items` (`NOT_SET`, `NOT_NOW`, `NEED_YOUR_OPINION`, `PLANNED`, `IN_PROGRESS`, `DONE`, `MERGED`, `parent_feedback_id`, `assigned_team_id`, `assignee_id`, `notes`, `labels`, `approved`, `visible_on_roadmap`, `@Version`), `votes`, `comments`, `changelogs` (`DRAFT`/`SCHEDULED`/`PUBLISHED`, `scheduled_at`, `labels`, `version_tag`), validated with Hibernate `ddl-auto: validate`.
- **Security & Multi-Tenancy:** Stateless Spring Security (`JWT Bearer` + SHA-256 `X-API-Key` scoped to `board_id`), Bucket4j rate limiting (`429`), Jsoup HTML sanitization (`Safelist.relaxed()`), validated PNG/JPEG/WEBP image uploads (`/api/v1/uploads/images` → `/uploads/**`), strict framing headers (`CSP: frame-ancestors *` on `/embed/**` & public API; `frame-ancestors 'none'` / `X-Frame-Options: DENY` on `/admin`), global `@RestControllerAdvice` (`409` optimistic lock conflicts, `400` oversize uploads), EN/HI `MessageSource`.
- **Event-Driven Notifications & Scheduler:** `@EnableAsync` `AFTER_COMMIT` listeners (`FeedbackCreatedEvent`, `FeedbackStatusChangedEvent`, `AnnouncementPublishedEvent`, `TeamInviteCreatedEvent`, `TeamIssueResolvedEvent`), Discord Rich Embeds (including emerald-green `"Issue Resolved by <Team>"`), Generic HMAC-SHA256 webhooks with 3× retry on 5xx, Mailpit team/creator/voter emails, and 60s `@EnableScheduling` changelog publisher (`ChangelogScheduler`).
- **SurveySparrow Frontend (`:5173`), Widget (`:5174`) & Demo Site (`:5175`):** Zero Bootstrap; Tailwind CSS + Framer Motion + Tiptap + `lucide-react` + `sonner` + `react-i18next` (`ENG ⌄` dark 2-column popover); Landing page (`/`), FeedBear portal (`/b/:slug`, sub-issues progress bar, 4-column roadmap, colored changelog pills), Project Octocat (`/admin/projects` with `Ctrl + Space` quick-add), Moderation (`/admin/moderation` + CSV export), Tiptap Changelog (`/admin/changelog`), Teams (`/admin/teams`), Analytics, Integrations, Settings, spring-animated `widget.js`, and `/embed/:slug` with **Attach Images**.
- **Ops Scripts & Deployment:** `scripts/check_services.sh`, `scripts/dev-up.sh`, `backend/Dockerfile`, `frontend/Dockerfile`, `Caddyfile.example` (`on_demand_tls` → `/api/v1/internal/verify-domain`), and updated root `README.md`.

### Phase 6 — Completed (`2026-12-26 14:10:02 IST` / `2026-12-26T08:40:02Z`)

#### 1. Full Test Suite (`JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml test`)
```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase2AdvancedFeaturesIntegrationTest
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.util.SlugUtilsTest
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.RoundRobinApiIntegrationTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase5WebhooksAndEventsTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.service.SentimentClassifierTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase6TeamAndPolishIntegrationTest
Results:
Tests run: 23, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS (Total time: 11.023 s)
```

#### 2. Live PostgreSQL 16 + Mailpit Verification (`http://localhost:8080`, `V3__team_invites_and_polish.sql` applied)
```text
AUTH ME: 200 admin@roundrobin.local boards=1
BULK SEED: 200 {"boardSlug": "demo-app", "feedbackCreated": 16, "changelogsCreated": 4, "commentsCreated": 8, "votesCreated": 32}
TEAM INVITE: 201 teammate@roundrobin.local MEMBER PENDING
INVITE LOOKUP: 200 valid=True board=Demo App
MAILPIT MATCHES: 1
MAILPIT SUBJECT: You have been invited to collaborate on Demo App (MEMBER)
MAILPIT HAS ACCEPT LINK: True
```

### Phases 7 & 8 — Build & Health Verified, Browser Check Pending (`2026-12-26 16:27:56 IST`)

#### 1. Service Health Check (`./scripts/check_services.sh`)
```text
RoundRobin Service Health Check
  --------------------------------------------------------------------------
  SERVICE                  ENDPOINT                           STATUS   DETAIL
  --------------------------------------------------------------------------
  PostgreSQL 16 (Docker)   localhost:5433                     UP       healthy
  Mailpit UI (Docker)      http://localhost:8025              UP       HTTP 200 (SMTP :1025)
  Backend API              http://localhost:8080/v3/api-docs  UP       HTTP 200
  Frontend (Vite)          http://localhost:5173              UP       HTTP 200
  Widget Script            http://localhost:5174/widget.js    UP       HTTP 200
  Demo Site                http://localhost:5175              UP       HTTP 200
  --------------------------------------------------------------------------

  All RoundRobin services are healthy and reachable.
```

#### 2. Builds & Backend Tests
- Backend `JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml test`: **`Tests run: 23, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `9.251 s`).
- Frontend `npm --prefix frontend run build`: **0 errors** (`dist/assets/index-NR-6jLM1.css`: `35.37 kB` / `6.82 kB` gzipped, `dist/assets/index-Cj8RvMvp.js`: `409.66 kB`, built in `972ms`).

#### 3. Pending Browser Agent Verification
- Automated Browser Agent navigation to `http://localhost:5173` and `http://localhost:5175` paused due to `execute_url` permission prompt timeout (`60s`). Re-run once approved to flip the final two checklist items to `[x]`.

### Phase 9 — Completed (`2026-12-26 17:51:23 IST`)
*(Note: Added as `V4__feedbear_octocat_teams.sql` instead of overwriting the existing applied `V3__team_invites_and_polish.sql` from Phase 6.)*

#### 1. Full Test Suite (`JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f /Users/sumit/Documents/RoundRobin/backend/pom.xml test`)
```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase2AdvancedFeaturesIntegrationTest
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.util.SlugUtilsTest
Tests run: 9, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase9FeedBearOctocatTeamsTest
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.RoundRobinApiIntegrationTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase5WebhooksAndEventsTest
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.service.SentimentClassifierTest
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in com.roundrobin.Phase6TeamAndPolishIntegrationTest
Results:
Tests run: 32, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS (Total time: 13.183 s)
```

#### 2. Live PostgreSQL 16 Flyway V4 Migration & Health Check
```text
Current version of schema "public": 3
Migrating schema "public" to version "4 - feedbear octocat teams"
Successfully applied 1 migration to schema "public", now at version v4 (execution time 00:00.042s)
Started RoundRobinApplication in 1.943 seconds

./scripts/check_services.sh:
  PostgreSQL 16 (Docker)   localhost:5433                     UP       healthy
  Mailpit UI (Docker)      http://localhost:8025              UP       HTTP 200 (SMTP :1025)
  Backend API              http://localhost:8080/v3/api-docs  UP       HTTP 200
  Frontend (Vite)          http://localhost:5173              UP       HTTP 200
  Widget Script            http://localhost:5174/widget.js    UP       HTTP 200
  Demo Site                http://localhost:5175              UP       HTTP 200

GET /api/v1/board/demo-app -> HTTP 200
GET /api/v1/roadmap?boardSlug=demo-app -> HTTP 200
Board: demo-app requireApproval: False totalFeedback: 29 statuses: ['DONE', 'IN_PROGRESS', 'NEED_YOUR_OPINION', 'PLANNED']
```

#### 3. Follow-Up Note
- Frontend `badges.js` / `i18n.js` still reference the earlier `OPEN`/`COMPLETED`/`CLOSED` status strings; align them with `NEED_YOUR_OPINION`/`DONE`/`NOT_NOW` (and wire UI tabs for Sub-Issues, Moderation Queue, Teams, Project Octocat Views, and CSV export) in the next frontend pass.

### Phase 10 — Build & Live API Verified, Browser Check Pending (`2026-12-26 18:02:54 IST`)

#### 1. Production Build (`npm --prefix /Users/sumit/Documents/RoundRobin/frontend run build`)
```text
✓ 2812 modules transformed.
dist/index.html                     0.43 kB │ gzip:   0.30 kB
dist/assets/index-hssZqkL8.css     52.56 kB │ gzip:   9.34 kB
dist/assets/index-DXFeoqLk.js   1,005.66 kB │ gzip: 315.18 kB
✓ built in 1.44s (0 errors, zero Bootstrap references)
```

#### 2. Live API & Mailpit End-to-End Verification (Backend `:8080` + Mailpit `:8025`)
```text
BOARD: demo-app total=29 top='Duplicate detection AI suggestions'
SUB-ISSUE: HTTP 201 id=0ea47688-90d3-4958-9642-48a37fec5a88 parent=8014af3a-db7b-4ba9-97f3-363b0b636acd
TEAM: Frontend emails=frontend-qa@roundrobin.local
OCTOCAT INLINE: HTTP 200 status=DONE team=Frontend version=1
CHANGELOG: HTTP 201 version=v2.4.0 labels=NEW-IN sanitized=True
MAILPIT TEAM BROADCAST MATCHES: 1
MAILPIT SUBJECT: [Demo App] Issue Resolved by Frontend: "Octocat Broadcast Smoke"
CLEANUP: removed synthetic smoke sub-issue & Octocat item
```

#### 3. Pending Browser Agent Visual Verification
- Browser subagent (`b285be79-7589-4577-ab13-8279a749926a`) paused on Chrome `execute_url` permission timeout (`60s`) for `localhost:5173`. Re-run after approving the browser prompt to mark the visual check `[x]`.

### Phase 11 — Build, Tests, Health & Upload Verified, Browser Check Pending (`2026-12-26 18:07:56 IST`)
- Backend `JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f /Users/sumit/Documents/RoundRobin/backend/pom.xml test`: **`Tests run: 32, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `11.042 s`).
- Frontend `npm --prefix /Users/sumit/Documents/RoundRobin/frontend run build`: **0 errors** (`dist/assets/index-BcopWGs-.css`: `52.74 kB`, `dist/assets/index-BNhJa-C6.js`: `1,009.62 kB`, built in `1.46s`).
- `./scripts/check_services.sh`: all **6/6** services **UP** (`PostgreSQL 16`, `Mailpit UI`, `Backend API`, `Frontend`, `Widget Script`, `Demo Site`).
- Live widget & upload probes: `widget.js` (`HTTP 200`, `#00BFA6` + spring bezier + Escape handler), `/embed/demo-app` (`HTTP 200`, `CSP: frame-ancestors *`), `POST /api/v1/uploads/images` → `GET /uploads/...` (`HTTP 201` / `HTTP 200`, probe file cleaned up).
- Browser subagent (`8f2acbac-3b80-4f33-a3e4-63110e4f84c4`) paused on Chrome `execute_url` permission timeout (`60s`) for `localhost:5175`. Re-run after approving the prompt to flip the final widget visual check to `[x]`.

### Phase 12 — Brand Refresh, SurveySparrow Deck, Live Demo Chooser, Recharts & Octocat Pagination (`2026-12-26 18:57:18 IST`)
- **Sliced Brand PNGs (`RoundRobin/assets/RoundRobin.png` `1536×1024`):**
  - `frontend/public/brand/`: `logo-light.png` (`205K`), `logo-dark.png` (`62K`, color-decontaminated edges), `icon-teal.png` (`48K`), `icon-dark.png` (`43K`), `favicon.png` (`56K`), `favicon-64.png` (`6.9K`), `favicon-192.png` (`43K`).
  - `widget/assets/`: `favicon.png` (`56K`), `icon-teal.png` (`48K`). All 7 served URLs returned `HTTP 200`.
- **Backend Tests (`JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f /Users/sumit/Documents/RoundRobin/backend/pom.xml test`):**
  - **`Tests run: 33, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `12.267 s`), including `analyticsTimeseriesAndPagedAdminFeedbackWork`.
- **Live API Probes (`:8080`):**
  - `GET /api/v1/admin/boards/{id}/analytics/timeseries?days=30` → `HTTP 200` (`days=30`, `points=30`, `sumFeedback=27`, `sumVotes=27`).
  - `GET /api/v1/admin/boards/{id}/feedback/paged?page=0&size=10` → `HTTP 200` (`returned=10`, `total=30`, `totalPages=3`).
- **Browser Agent Verification (`543421c1-81e1-44a2-9363-d3d5d487994e`, recording in artifacts):**
  - `/` **PASS** — `logo-light.png`, hero proportions, sticky 5-tab folder deck, dark glowing-orb flow with `icon-teal.png`, dark footer with `logo-dark.png`, **0 console errors**.
  - `/roadmap` & `/changelog` **PASS** — platform showcase pages (NOT logged into `demo-app`); fixed timeline dot overlap & added `<ScrollToTop />` after review.
  - `/live-demo` & `/login?next=/b/demo-app&mode=demo` **PASS** — 2-path chooser + demo login prompt.
  - `/admin/dashboard` & `/admin/projects` — paused on Chrome `execute_url` permission timeout (`60s`); re-run after approval to mark `[x]`.

### Phase 13 (Requested as Phase 10) — Completed (`2026-12-26 20:47 IST`)
- See full matrix and exact outputs in [FINAL_QA_REPORT.md](FINAL_QA_REPORT.md).
- Backend `JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml test`: **`Tests run: 34, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `12.996 s`).
- Frontend `npm --prefix frontend run build`: **0 errors** (`2.00s`, `dist/assets/index-drwINEc8.css`: `60.82 kB`, `dist/assets/index-CyMQLmqh.js`: `1,535.80 kB`).
- Browser Agent (`78d575d8-fa70-40c1-b7de-cf0def094421`): **PASS** across `/`, `/roadmap`, `/changelog`, `/live-demo`, `/b/demo-app` (upvote solid `#00BFA6` persisted across hard refresh & unvoted cleanly), `/admin/dashboard` (Liquid Glass + Recharts `AreaChart`, Donut `PieChart`, `BarChart`), and `/admin/projects` (Structured Table ↔ Paginated List + pagination across pages 1–3) — **0 console errors, 0 warnings**.

### Public GitHub Release Prep — Completed (`2026-12-26 22:41 IST`)
- Added root [`.gitignore`](.gitignore) excluding `backend/target/`, `frontend/node_modules/`, `frontend/dist/`, `widget/node_modules/`, `widget/dist/`, `backend/uploads/`, logs, local DBs, `.env*` secrets (keeping `.env.example`), OS/IDE clutter, and `.firebase/`.
- Added safe templates [`backend/.env.example`](backend/.env.example) (including `JAVA_TOOL_OPTIONS=-Xmx350m` for Render) and [`frontend/.env.example`](frontend/.env.example).
- Rewrote [`README.md`](README.md) with RoundRobin logo, badges, full feature list, Firebase Hosting / Render / Neon deployment guide, API table, and QA links; synced [`ARCHITECTURE.md`](ARCHITECTURE.md).
- Secret/webhook scan: **0 real credentials or webhook URLs** found in tracked/non-ignored files; all internal markdown links valid.
