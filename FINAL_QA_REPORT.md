# RoundRobin — Final QA & Verification Report

**Date:** `2026-12-26 20:47 IST`  
**Scope:** Full-stack audit across `backend/` (Java 21, Spring Boot 3.3.5, PostgreSQL 16, Flyway `V1`–`V4`), `frontend/` (React, Vite, Tailwind CSS, Framer Motion, Tiptap, Recharts, Liquid Glass), `widget/`, and `demo-site/`.  
**Overall Result:** **PASS** (`34/34` JUnit tests passing, `vite build` 0 errors, `6/6` services UP, live API edge-case matrix PASS, Browser Agent E2E **0 console errors & 0 warnings**).

---

## 1. Automated Backend Tests (`JAVA_HOME=/opt/homebrew/opt/openjdk@21 mvn -f backend/pom.xml test`)

```text
Tests run: 34, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS (Total time: 12.996 s)
```

| Test Class | Count | Status | Coverage |
| --- | --- | --- | --- |
| `RoundRobinApiIntegrationTest` | 6/6 | PASS | Auth JWT, boards, anonymous gating, voting toggle, comments, roadmap |
| `Phase2AdvancedFeaturesIntegrationTest` | 6/6 | PASS | Duplicate merge vote deduplication, `X-API-Key` auth, analytics, Host CNAME resolution, CORS preflight |
| `Phase5WebhooksAndEventsTest` | 4/4 | PASS | Discord Rich Embeds (`MockWebServer`), Generic HMAC-SHA256 + 3× retry on 5xx, webhook test endpoint, EN/HI `MessageSource` |
| `Phase6TeamAndPolishIntegrationTest` | 4/4 | PASS | Team invite → accept flow, deduplicated voter completion emails, `NOT_NOW`/delete/changelog version, idempotent bulk seed |
| `Phase9FeedBearOctocatTeamsTest` | 11/11 | PASS | 1-level sub-issues + deep nesting rejection, merge re-parenting + rejecting `MERGED` target, Jsoup XSS stripping, image upload validation (PNG vs invalid MIME & >5MB), Team Resolution Discord embed (`0x10B981`) + emails, moderation queue + roadmap visibility, Project Octocat views CRUD + optimistic lock `409`, scheduled changelog auto-publish, CSV export, timeseries & paged feedback, **`votedByCurrentUser` persistence (fingerprint & JWT + unvote)** |
| `SlugUtilsTest` | 2/2 | PASS | SEO slug normalization |
| `SentimentClassifierTest` | 1/1 | PASS | Keyword/rule sentiment & bug tagging |

---

## 2. Live Service Health (`./scripts/check_services.sh`)

```text
PostgreSQL 16 (Docker)   localhost:5433                     UP       healthy
Mailpit UI (Docker)      http://localhost:8025              UP       HTTP 200 (SMTP :1025)
Backend API              http://localhost:8080/v3/api-docs  UP       HTTP 200
Frontend (Vite)          http://localhost:5173              UP       HTTP 200
Widget Script            http://localhost:5174/widget.js    UP       HTTP 200
Demo Site                http://localhost:5175              UP       HTTP 200
```

---

## 3. Feature & Edge-Case Pass/Fail Matrix

| Category | Check / Edge Case | Method | Result |
| --- | --- | --- | --- |
| **Brand Assets** | `logo-light.png`, `logo-dark.png`, `icon-teal.png`, `icon-dark.png`, `favicon.png` (64/192) transparent PNGs served | HTTP + Browser | **PASS** (`200`, crisp) |
| **Landing (`/`)** | Full-viewport curved 5-tab SVG folder deck (`#EDFCF8` → `#F8F2FF`, no half-page void) | Browser Agent | **PASS** |
| **Landing (`/`)** | Thread-free magnetic **"Go from zero to insight"** orb animation (zero lines/wires, absorption + right emergence) | Browser Agent | **PASS** |
| **Landing (`/`)** | Dark 2-column language popover (`ENG ⌄` ↔ `HIN`) | Browser Agent | **PASS** |
| **Showcase Routes** | `/roadmap` & `/changelog` render general showcase pages (NOT logged into `demo-app`), clean timeline dot alignment | Browser Agent | **PASS** |
| **Live Demo Flow** | `/live-demo` shows 2-path chooser (`Dummy Demo Workspace` vs `Your Own Website`) requiring login | Browser Agent | **PASS** |
| **Upvote Persistence** | Click upvote → fills solid `#00BFA6` teal immediately → hard refresh → **stays filled teal** → click again → unvotes | Browser + Live API + JUnit | **PASS** |
| **Sub-Issues** | Create 1st-level sub-issue (`201`), reject 2nd-level nesting (`400`), re-parent on merge | Live API + JUnit | **PASS** |
| **Security & XSS** | Jsoup `Safelist.relaxed()` strips `<script>` / `onerror=` from feedback, notes, & changelogs | Live API + JUnit | **PASS** |
| **API Keys** | Revoked `X-API-Key` rejected with `401 Unauthorized` | Live API + JUnit | **PASS** |
| **Image Uploads** | Valid PNG returns `201` & serves `200`; invalid MIME / >5MB rejected with `400` | Live API + JUnit | **PASS** |
| **Optimistic Locking** | Stale `@Version` on `PATCH /api/v1/admin/feedback/{id}/inline` returns `409 Conflict` | Live API + JUnit | **PASS** |
| **Moderation Queue** | `requireApproval=true` hides item until approved; visibility toggles roadmap display | JUnit | **PASS** |
| **Team Broadcasts** | `DONE` transition with assigned team fires `0x10B981` Discord embed + Mailpit emails | Mailpit + JUnit | **PASS** |
| **Scheduled Changelog** | `DRAFT` hidden; due `SCHEDULED` auto-publishes via 60s scheduler | JUnit | **PASS** |
| **Liquid Glass Admin** | `/admin/dashboard` Liquid Glass sidebar/top bar/cards + Recharts `AreaChart`, Donut `PieChart`, `BarChart` | Browser Agent | **PASS** |
| **Project Octocat** | `/admin/projects` toggles **Paginated List** vs **Structured Table** + paginates (`1–10`, `11–20`, `21–30 of 30`) + `Ctrl + Space` quick-add | Browser + Live API | **PASS** |
| **CSV Export** | `GET /api/v1/admin/boards/{id}/export.csv` streams RFC 4180 escaped CSV (`33 lines`) | Live API + JUnit | **PASS** |
| **Embed Widget** | `widget.js` (`200`, `#00BFA6`, `favicon.png`, spring bezier, Escape close) + `/embed/demo-app` (`CSP: frame-ancestors *`) | HTTP Probe | **PASS** |
| **Console Health** | Zero console errors and zero console warnings across `/`, `/roadmap`, `/changelog`, `/live-demo`, `/b/demo-app`, `/admin/dashboard`, `/admin/projects` | Browser Agent | **PASS** (`0 errors, 0 warnings`) |

---

## 4. Production Build Output

```text
npm --prefix /Users/sumit/Documents/RoundRobin/frontend run build
✓ 3416 modules transformed.
dist/index.html                     0.58 kB │ gzip:   0.36 kB
dist/assets/index-drwINEc8.css     60.82 kB │ gzip:  10.92 kB
dist/assets/index-CyMQLmqh.js   1,535.80 kB │ gzip: 465.47 kB
✓ built in 2.00s (0 errors)
```

---

## 5. Minor Polish Fixes Applied & Production Deployment Notes

**Fixed during audit:**
- Widened `ASSIGNEE` (`w-40`), `STATUS` (`w-48`), and `TEAM` (`w-40`) columns in [AdminProjectsPage.jsx](file:///Users/sumit/Documents/RoundRobin/frontend/src/pages/admin/AdminProjectsPage.jsx) so `"Unassigned"` and `"No team"` never truncate.
- Widened dark language popover in [LanguageToggle.jsx](file:///Users/sumit/Documents/RoundRobin/frontend/src/components/LanguageToggle.jsx) (`w-80`) so `"India • Devanagari"` stays on one line.
- Fixed `/changelog` timeline dot spacing & added `<ScrollToTop />` and React Router v7 future flags in [App.jsx](file:///Users/sumit/Documents/RoundRobin/frontend/src/App.jsx) (eliminating both console warnings).

**Production notes:**
- Local PostgreSQL maps container `5432` → host `5433` to avoid colliding with `convoy_postgres`.
- Replace default JWT secret, DB credentials, and `app.public-base-url` via environment variables before deploying behind [`Caddyfile.example`](Caddyfile.example) (`on_demand_tls` → `/api/v1/internal/verify-domain`).
- Landing page copy uses English marketing strings while the public feedback portal and admin i18n dictionary cover both `en` and `hi`; optional follow-up: expand `i18n.js` to translate hero/folder copy when `HIN` is active, and add explicit `id`/`name` attributes to inline table `<select>` elements for browser autofill cleanliness.
