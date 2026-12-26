<p align="center">
  <img src="frontend/public/brand/logo-light.png" alt="RoundRobin" width="280" />
</p>

<p align="center">
  <strong>Plug-and-play SaaS feedback, roadmap, and changelog platform with voting, sub-issues, Discord webhooks, embeddable widget, and white-label support.</strong>
</p>

<p align="center">
  <a href="https://roundrobin-35aa1.web.app"><img src="https://img.shields.io/badge/Live%20App-Firebase%20Hosting-00BFA6?style=flat-square&logo=firebase" alt="Live App" /></a>
  <a href="https://roundrobin-35aa1.web.app/live-demo"><img src="https://img.shields.io/badge/Live%20Demo-Chooser-111827?style=flat-square" alt="Live Demo" /></a>
  <a href="https://roundrobin-wq2k.onrender.com/swagger-ui.html"><img src="https://img.shields.io/badge/Swagger%20UI-OpenAPI%203-0EA5E9?style=flat-square&logo=swagger" alt="Swagger UI" /></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-orange?style=flat-square&logo=openjdk" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?style=flat-square&logo=springboot" alt="Spring Boot 3.3.5" />
  <img src="https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql" alt="PostgreSQL 16" />
  <img src="https://img.shields.io/badge/Flyway-V1--V4-CC0200?style=flat-square&logo=flyway" alt="Flyway" />
  <img src="https://img.shields.io/badge/React-18-61DAFB?style=flat-square&logo=react" alt="React 18" />
  <img src="https://img.shields.io/badge/Vite-5-646CFF?style=flat-square&logo=vite" alt="Vite 5" />
  <img src="https://img.shields.io/badge/Tailwind%20CSS-3-06B6D4?style=flat-square&logo=tailwindcss" alt="Tailwind CSS" />
</p>

---

## Live Demo

| Service | URL |
| --- | --- |
| **Live Frontend (Firebase Hosting)** | https://roundrobin-35aa1.web.app |
| **Live Demo Chooser** | https://roundrobin-35aa1.web.app/live-demo |
| **Live Backend API (Render)** | https://roundrobin-wq2k.onrender.com |
| **Swagger UI / OpenAPI Docs** | https://roundrobin-wq2k.onrender.com/swagger-ui.html |

> **Note:** The free-tier Render backend sleeps after 15 minutes of inactivity, so the first API request may take ~50 seconds to wake up.

---

## Features Overview

- **Public Feedback Board (`/b/:slug`):** Persistent upvote fill (`#00BFA6` teal via batched `votedByCurrentUser` + `X-Voter-Fingerprint`/JWT), search/tag filtering, sort (`Most votes`, `Trending`, `Newest`), and the FeedBear status pipeline (`Need your opinion 🗣️`, `Planned 📆`, `In progress 🚀`, `Done ✅`, `Not now ⏸️`, `Not set`).
- **1-Level Sub-Issues & Live Progress:** Attach sub-tasks under any top-level feedback item with a completion progress bar. Circular and 2nd-level nesting are rejected server-side (`400`).
- **Duplicate Merge & Moderation Queue (`/admin/moderation`):** Optional `requireApproval` gating with Approve/Reject actions, roadmap visibility toggle, spam flag + permanent delete, and atomic duplicate merge that deduplicates votes, transfers comments, re-parents sub-issues, and rejects merging into already-`MERGED` items.
- **Tiptap Rich-Text Changelog (`/admin/changelog`):** Author release notes with headings, bold/italic, code blocks, lists, links, and validated image uploads (`PNG/JPEG/WEBP`, max 5 MB). Includes colored pills (`NEW-IN`, `FIXED`, `IMPROVED`, `UI/UX`, `SECURITY`, `INTEGRATIONS`), `Save as draft`, `Publish`, and **60s scheduled publishing**.
- **Project Octocat Workspace (`/admin/projects`):** Saved view tabs (`View 1`, `View 2`, `+ New view`), **Paginated List** ↔ **Structured Table** mode switcher, inline editing with `@Version` optimistic locking (`409 Conflict`), RFC 4180 CSV export, backend pagination (`10`/`25`/`50`), and **`Ctrl + Space` quick-add**.
- **Team Invites & Resolving-Team Broadcasts (`/admin/teams`):** Invite collaborators via tokenized Mailpit/SMTP emails (`/accept-invite`). Assign issues to resolving teams with Discord Webhook URLs and member emails; transitioning to `DONE` fires an emerald-green (`0x10B981`) `"Issue Resolved by <Team>"` Discord Rich Embed and emails team members + creator + authenticated voters (deduplicated).
- **Visual Analytics (`/admin/dashboard`):** Liquid Glass workspace (light/dark toggle) with KPI cards, **Recharts `AreaChart`** (real PostgreSQL daily timeseries), **Donut `PieChart`** (status breakdown), horizontal **`BarChart`** (sentiment breakdown), and vote-share leaderboard.
- **Public `X-API-Key` System & Security:** Board-scoped SHA-256 hashed API keys (shown once), Bucket4j rate limiting (`429`), Jsoup HTML sanitization (`Safelist.relaxed()`), strict framing headers (`CSP: frame-ancestors *` on `/embed/**` & public API; `DENY` on `/admin`), and global `@RestControllerAdvice`.
- **White-Label, Custom CNAME & Multilingual UI:** Hide RoundRobin branding per board, map custom domains via [`Caddyfile.example`](Caddyfile.example) (`on_demand_tls` → `/api/v1/internal/verify-domain`), and toggle **English (`en`) / हिन्दी (`hi`)** via the dark 2-column popover.
- **Embeddable Widget (`widget.js` + React):** Spring-animated floating launcher using the official RoundRobin favicon, Escape-key close, mobile bottom-sheet drawer, and **Attach Images** inside `/embed/:slug`.

---

## Tech Stack & Folder Structure

| Layer | Technologies |
| --- | --- |
| **Backend** | Java 21, Spring Boot 3.3.5, Spring Data JPA (`ddl-auto: validate`), Flyway (`V1`–`V4`), Spring Security (JWT + `X-API-Key`), Bucket4j, Jsoup, RestClient, SpringDoc OpenAPI, H2 (tests) |
| **Frontend** | React 18, Vite 5, Tailwind CSS 3, Framer Motion, Recharts, Tiptap, Lucide Icons, Sonner, `react-i18next` |
| **Database & Mail** | PostgreSQL 16 (`localhost:5433`), Mailpit (`SMTP :1025`, `UI :8025`) |
| **Widget & Demo** | Vanilla JS loader (`widget/widget.js`), reusable `RoundRobinWidget.jsx`, standalone storefront (`demo-site/index.html`) |

```text
RoundRobin/
├── assets/             # Master brand sheet (RoundRobin.png)
├── backend/            # Java 21 Spring Boot API, Flyway V1–V4, Dockerfile, .env.example
├── frontend/           # React + Vite + Tailwind + Framer Motion + Recharts + Tiptap, .env.example
├── widget/             # Embeddable widget.js loader, assets/, RoundRobinWidget.jsx
├── demo-site/          # Standalone HTML storefront testing widget & X-API-Key API
├── scripts/            # check_services.sh & dev-up.sh
├── docker-compose.yml  # PostgreSQL 16 (host 5433) + Mailpit (1025 / 8025)
├── Caddyfile.example   # On-demand TLS template for custom CNAME domains
├── ARCHITECTURE.md     # Multi-tenancy, security & coding rules
├── PROGRESS.md         # Phase-wise checklist & verification log
└── FINAL_QA_REPORT.md  # Full QA matrix & automated test results
```

---

## Quick Start (Local Development)

### 1. Infrastructure (Docker Compose)
```bash
docker compose up -d
# PostgreSQL 16 → localhost:5433 (db: roundrobin, user: rr_user)
# Mailpit       → SMTP localhost:1025, Web UI http://localhost:8025
```

### 2. Backend (`:8080`)
```bash
cp backend/.env.example backend/.env
JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml spring-boot:run
```
Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Frontend (`:5173`)
```bash
cp frontend/.env.example frontend/.env.local
npm --prefix frontend install
npm --prefix frontend run dev
```

### 4. Widget (`:5174`) & Demo Storefront (`:5175`)
```bash
python3 -m http.server 5174 --directory widget
python3 -m http.server 5175 --directory demo-site
```

### 5. One-Command Helper & Health Check
```bash
./scripts/dev-up.sh            # Start Docker & print/run launch commands (--start backgrounds all)
./scripts/check_services.sh    # Green/red health table across all 6 services
```

---

## Default Demo Credentials & Live Demo Flow

- **Seeded Admin:** `admin@roundrobin.local` / `Admin@123`
- **Live Demo Chooser (`/live-demo`):** Clicking **Live Demo** from the landing navbar does **not** auto-login. Visitors choose between:
  1. **Try Dummy Demo Workspace** → redirects to `/login?next=/b/demo-app&mode=demo` (credentials displayed for convenience).
  2. **Test with Your Own Website** → enter Website Name & Domain URL → auto-creates a custom board upon signup/login.
- Navbar links `/roadmap` and `/changelog` render general RoundRobin platform showcase pages separate from tenant boards (`/b/:slug/roadmap`, `/b/:slug/changelog`).

---

## Embeddable Widget

```html
<script
  src="http://localhost:5174/widget.js"
  data-board="demo-app"
  data-color="#00BFA6"
  data-embed-base="http://localhost:5173"
></script>
```

---

## Production Deployment

RoundRobin is deployed live across the following managed stack:

| Tier | Deployed Service | Key Settings |
| --- | --- | --- |
| **Frontend** | **Firebase Hosting** (`roundrobin-35aa1`) | Live at https://roundrobin-35aa1.web.app — built with `VITE_API_BASE_URL=https://roundrobin-wq2k.onrender.com/api/v1 npm --prefix frontend run build`, serving `frontend/dist` with SPA rewrite `** → /index.html`. |
| **Backend** | **Render** Docker Web Service (`roundrobin-wq2k`) | Live at https://roundrobin-wq2k.onrender.com — deployed from `backend/Dockerfile` with `JAVA_TOOL_OPTIONS=-Xmx350m` for 512 MB free-tier instances and env vars from `backend/.env.example`. |
| **Database** | **Neon PostgreSQL 16** | Serverless PostgreSQL 16 connected via JDBC with `?sslmode=require` (`SPRING_DATASOURCE_URL`); schema managed automatically by Flyway (`V1`–`V4`) with Hibernate `ddl-auto: validate`. |
| **Custom CNAME** | **Caddy** (optional) | Use [`Caddyfile.example`](Caddyfile.example) (`on_demand_tls` → `/api/v1/internal/verify-domain`). |

---

## API Quick Reference

| Method & Endpoint | Auth | Description |
| --- | --- | --- |
| `POST /api/v1/auth/register`, `POST /api/v1/auth/login` | Public | Create user or issue JWT |
| `GET /api/v1/board/{slug}` | Public / `X-API-Key` | Board metadata + filtered/sorted feedback (`votedByCurrentUser`) |
| `POST /api/v1/feedback` | Public* / JWT / `X-API-Key` | Submit feedback (`*`when `allowAnonymous=true`), auto sentiment + Jsoup sanitize |
| `POST /api/v1/feedback/{parentId}/sub-issues` | Public* / JWT / `X-API-Key` | Add 1-level sub-issue |
| `POST /api/v1/vote/{feedbackId}` | Public / JWT | Atomic idempotent vote toggle (`X-Voter-Fingerprint` supported) |
| `GET /api/v1/roadmap?boardSlug=...` | Public | Roadmap items grouped by `PLANNED`, `IN_PROGRESS`, `DONE` |
| `POST /api/v1/uploads/images` | Public | Validated PNG/JPEG/WEBP image upload (max 5 MB) |
| `GET /api/v1/admin/boards/{id}/analytics/timeseries?days=30` | `ADMIN` JWT | Daily feedback & vote counts for Recharts `AreaChart` |
| `GET /api/v1/admin/boards/{id}/feedback/paged` | `ADMIN` JWT | Paginated Project Octocat rows (`page`, `size`, `status`, `q`) |
| `PATCH /api/v1/admin/feedback/{id}/inline` | `ADMIN` JWT | Inline edit with `@Version` optimistic lock (`409` on stale write) |
| `POST /api/v1/admin/feedback/{sourceId}/merge/{targetId}` | `ADMIN` JWT | Deduplicate votes, transfer comments & re-parent sub-issues |
| `GET /api/v1/admin/boards/{id}/export.csv` | `ADMIN` JWT | RFC 4180 CSV export |
| `POST /api/v1/admin/webhooks/{id}/test` | `ADMIN` JWT | Fire live Discord Rich Embed / HMAC webhook test |

### Sample `curl` (`X-API-Key`)

```bash
curl -X POST http://localhost:8080/api/v1/feedback \
  -H "Content-Type: application/json" \
  -H "X-API-Key: <RAW_API_KEY>" \
  -H "X-Voter-Fingerprint: web_demo_user" \
  -d '{
    "boardSlug": "demo-app",
    "title": "Sync roadmap with Linear",
    "description": "Two-way sync between Planned items and Linear issues.",
    "category": "Integration"
  }'
```

---

## Testing & QA

Run the full automated JUnit suite (H2 PostgreSQL-mode + Flyway `V1`–`V4` + OkHttp `MockWebServer`):

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml test
npm --prefix frontend run build
```

- **Full QA Matrix & Test Outputs:** [`FINAL_QA_REPORT.md`](FINAL_QA_REPORT.md) (`34/34` JUnit passed, `vite build` 0 errors, `0` console errors/warnings in live Chrome)
- **Architecture & Multi-Tenancy Rules:** [`ARCHITECTURE.md`](ARCHITECTURE.md)
- **Phase-Wise Progress Tracker:** [`PROGRESS.md`](PROGRESS.md)
