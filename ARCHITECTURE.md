# RoundRobin Architecture & Engineering Rules

This document defines the strict architectural rules governing all phases of the **RoundRobin** SaaS Feedback, Roadmap, and Changelog platform. Every implementation change must comply with these constraints.

## 1. Monorepo Layout

```text
RoundRobin/
├── assets/           # Official RoundRobin brand sheet (RoundRobin.png)
├── backend/          # Java 21, Spring Boot 3.3.5, Maven REST API, Flyway (V1–V4)
├── frontend/         # React 18, Vite 5, Tailwind CSS 3, Framer Motion, Recharts, Tiptap
├── widget/           # Embeddable JS loader (widget.js) + React component
├── demo-site/        # Standalone HTML test harness for widget & Public API
├── scripts/          # check_services.sh & dev-up.sh
├── docker-compose.yml
├── Caddyfile.example
├── ARCHITECTURE.md
├── PROGRESS.md
└── FINAL_QA_REPORT.md
```

```mermaid
flowchart LR
    Dashboard["frontend (React + Tailwind + Liquid Glass)"] -->|"JWT Bearer + X-Voter-Fingerprint"| API["backend (Spring Boot / Java 21)"]
    DemoSite["demo-site (HTML)"] --> Loader["widget (widget.js + React)"]
    Loader -->|"X-API-Key"| API
    API -->|"Spring Data JPA + Flyway (V1–V4)"| DB[("PostgreSQL 16")]
    API -->|"SMTP :1025"| Mail["Mailpit (Web UI :8025)"]
    API -->|"RestClient (Async AFTER_COMMIT)"| Discord["Discord / Generic HMAC Webhooks"]
```

## 2. Approved Technology Stack

| Layer | Technology | Mandatory Rule |
| --- | --- | --- |
| Language & Runtime | Java 21 | Use LTS Java 21 features (Records, pattern matching, sealed types where appropriate). |
| Framework | Spring Boot 3.x | Web MVC, Validation (`jakarta.validation`), Actuator (optional health probe). |
| Build Tool | Maven | Standard `pom.xml` with reproducible dependency versions via Spring Boot BOM. |
| Persistence | Spring Data JPA + Hibernate | `spring.jpa.hibernate.ddl-auto=validate` in all environments. No auto-DDL. |
| Migrations | Flyway | All schema changes via versioned SQL scripts (`V1__...sql`). Never modify an already-applied migration. |
| Database | PostgreSQL 16 | Shared database multi-tenancy (`roundrobin`; local host port `5433` -> container `5432`). |
| Security | Spring Security | Stateless filter chain supporting **JWT** (dashboard/admin) and **`X-API-Key`** (widget/public API). |
| API Docs | SpringDoc OpenAPI | Auto-generated OpenAPI 3 spec & Swagger UI documenting auth schemes, DTOs, and error payloads. |
| Email (Local) | Mailpit | SMTP on `localhost:1025`, Web UI on `http://localhost:8025`. |
| Frontend | React 18 + Vite 5 + Tailwind CSS 3 | SurveySparrow-inspired light/dark dual theme with Liquid Glass tokens (`.liquid-glass`, `.liquid-glass-dark`, `.admin-mesh-canvas`), Framer Motion, Recharts, Tiptap rich-text editor, Lucide Icons, Sonner, and `react-i18next` (`en`/`hi`). |
| Content Security | Jsoup + Upload Validation | Sanitize all user-authored HTML (descriptions, inline notes, changelogs) via `Safelist.relaxed()`. Whitelist PNG/JPEG/WEBP image uploads (max 5 MB, UUID filenames). |
| Async Events & Scheduling | `@EnableAsync` + `@EnableScheduling` | `AFTER_COMMIT` listeners for Discord Rich Embeds (including Team Resolution Broadcasts `0x10B981`), HMAC-SHA256 generic webhooks (3× retry on 5xx), deduplicated voter/team emails, and 60s scheduled changelog publishing. |
| Project Tracking | Project Octocat + Optimistic Locking | Saved views (`project_views`), Paginated List ↔ Structured Table toggle, backend pagination (`/feedback/paged`), and `@Version` optimistic locking (`409 Conflict` on stale inline writes). |
| Upvote State | `X-Voter-Fingerprint` / JWT | Batched `findVotedFeedbackIds(...)` lookup populates `votedByCurrentUser` on board, item, feedback, and roadmap responses with zero N+1 queries. |
| Widget | JS Loader + React | Lightweight spring-animated script (`widget/widget.js`) hosting `/embed/:slug` with `CSP: frame-ancestors *` and consuming the Public API via `X-API-Key`. |

## 3. Multi-Tenancy Strategy (Shared PostgreSQL DB)

RoundRobin uses **shared-database, discriminator-column multi-tenancy** anchored on `boards`:

1. **Tenant Root Entity (`boards`):**
   - Primary key: `id` (UUID or BIGSERIAL, consistent across the schema).
   - Unique SEO-friendly identifier: `slug` (`VARCHAR`, `NOT NULL`, `UNIQUE`, lowercase kebab-case `^[a-z0-9]+(?:-[a-z0-9]+)*$`).
   - Public routes resolve boards by `slug` (never expose sequential internal IDs where slugs are expected).
2. **Mandatory `board_id` Scoping:**
   - Every tenant-owned table (e.g., feedback posts, votes, comments, roadmap items, changelog entries, API keys, webhooks/subscriptions) **must** include a `NOT NULL` `board_id` foreign key referencing `boards(id)`.
   - Every `board_id` column **must** be indexed (or lead a composite index) to support efficient tenant-scoped queries.
   - Child slugs (e.g., post slug or changelog slug) must be unique **within a board**: `UNIQUE (board_id, slug)`.
3. **Zero Cross-Tenant Leakage:**
   - Every repository query for tenant-owned data must filter by `board_id` (or join strictly through a board verified to belong to the caller/API key).
   - Never fetch a child resource solely by `id` and return/mutate it without verifying its `board_id` matches the authorized board context.
   - API keys are scoped to a single `board_id`.

## 4. Security Architecture (JWT + `X-API-Key`)

1. **Stateless Session Policy:** `SessionCreationPolicy.STATELESS`; CSRF disabled for pure token/key-authenticated API routes.
2. **Two Distinct Auth Schemes:**
   - **JWT Bearer (`Authorization: Bearer <token>`):** Used for authenticated workspace/admin users managing boards, statuses, roadmap, changelog, and API keys under `/api/v1/**`.
   - **API Key (`X-API-Key: <key>`):** Used for the embeddable widget and external integrations under `/api/v1/public/**`.
     - Raw API keys are displayed **only once** at creation time.
     - Only a cryptographic hash (e.g., SHA-256 with prefix stored for lookup/display) is persisted in PostgreSQL.
     - Requests with missing, invalid, or revoked keys must return `401 Unauthorized`.
3. **Public Read vs. Authenticated Write:**
   - Public read endpoints (SEO board view by `slug`, roadmap, published changelog) must explicitly whitelist only safe, published fields and never leak emails, API key hashes, or internal user metadata.
4. **CORS:**
   - Dashboard routes (`/api/v1/**`) restrict origins to configured frontend URL(s).
   - Public/widget routes (`/api/v1/public/**`) allow configured cross-origin embedding cleanly without wildcard credentials.
5. **Configuration & Secrets:**
   - JWT signing secrets, DB credentials, and SMTP settings must be externalized via environment variables / `application.yml` defaults suitable only for local dev.

## 5. Backend Coding & API Standards

1. **Java Records for DTOs:**
   - All API request and response payloads **must** be Java `record` types with `jakarta.validation` annotations on inbound records.
   - JPA `@Entity` classes must **never** be accepted or returned directly from controllers.
2. **Transactions:**
   - All service methods that perform database writes (create, update, delete, vote toggle, status transition) **must** be annotated with `@Transactional`.
   - Read-only query methods should use `@Transactional(readOnly = true)`.
   - Keep transactional boundaries in the `@Service` layer, never in controllers.
3. **Global Error Handling (`@RestControllerAdvice`):**
   - A single global `@RestControllerAdvice` must handle all exceptions and return a consistent JSON error payload (e.g., `ErrorResponse` record or RFC 7807 `ProblemDetail`) containing timestamp, status, error code/title, message, path, and field validation details when applicable.
   - Map `MethodArgumentNotValidException` -> `400`, auth failures -> `401`, forbidden/cross-tenant denials -> `403`, missing entities -> `404`, duplicate slug/vote conflicts -> `409`, unexpected errors -> `500` (without leaking stack traces).
4. **Dependency Injection & Layering:**
   - Strict layering: `Controller -> Service -> Repository`.
   - Constructor injection only (no `@Autowired` field injection).
5. **OpenAPI Documentation:**
   - Configure SpringDoc OpenAPI with both `bearerAuth` (JWT) and `apiKeyAuth` (`X-API-Key`) security schemes.
   - Annotate controllers/operations with `@Tag`, `@Operation`, and explicit response codes where helpful.
6. **Database & Timestamps:**
   - Store timestamps in UTC (`TIMESTAMPTZ` / `Instant`).
   - Use explicit Flyway migration naming: `V1__init_schema.sql`, `V2__advanced_features.sql`, `V3__team_invites_and_polish.sql`, `V4__feedbear_octocat_teams.sql`.

## 6. Phase Alignment Rules

- **Phase 0 (Foundation):** Monorepo folders, Docker Compose (PostgreSQL 16 + Mailpit), `ARCHITECTURE.md`, `PROGRESS.md`, live container health verification.
- **Phase 1 (Backend Core):** Maven Spring Boot scaffold, Flyway schema with `board_id` + `slug`, Security (`JWT` + `X-API-Key`), `@RestControllerAdvice`, SpringDoc OpenAPI.
- **Phase 2 (Domain APIs):** Feedback posts, voting, comments, roadmap statuses, changelog entries, Mailpit email notifications, full Java Record DTOs and `@Transactional` writes.
- **Phase 3 (Frontend):** React + Vite + Bootstrap 5 dashboard and public board UI consuming JWT and public endpoints.
- **Phase 4 (Widget & Demo):** Embeddable JS loader + React widget component and `demo-site` HTML harness validating `X-API-Key` flows.
- **Phase 5 (Verification & Hardening):** Automated integration tests (tenant isolation, auth, validation), CORS/security audit, and final docs.
