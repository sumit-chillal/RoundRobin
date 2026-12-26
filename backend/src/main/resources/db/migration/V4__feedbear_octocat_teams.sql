-- RoundRobin V4: FeedBear Workflows, Sub-Issues, Team Resolution Broadcasts, Project Octocat Views
-- Preserves V1, V2, and V3 intact (never modify already-applied migrations).
-- Compatible with PostgreSQL 16 and H2 (MODE=PostgreSQL).

-- 1. Teams table (for team-assigned issue resolution broadcasts)
CREATE TABLE teams (
    id                  UUID                        PRIMARY KEY,
    board_id            UUID                        NOT NULL,
    name                VARCHAR(120)                NOT NULL,
    discord_webhook_url VARCHAR(500),
    member_emails       TEXT,
    created_at          TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_teams_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE
);

CREATE INDEX idx_teams_board_id ON teams (board_id);

-- 2. Board moderation flag
ALTER TABLE boards ADD COLUMN require_approval BOOLEAN NOT NULL DEFAULT FALSE;

-- 3. Evolve feedback_items statuses:
--    OPEN -> NEED_YOUR_OPINION, COMPLETED -> DONE, CLOSED -> NOT_NOW
ALTER TABLE feedback_items DROP CONSTRAINT ck_feedback_status;

UPDATE feedback_items SET status = 'NEED_YOUR_OPINION' WHERE status = 'OPEN';
UPDATE feedback_items SET status = 'DONE' WHERE status = 'COMPLETED';
UPDATE feedback_items SET status = 'NOT_NOW' WHERE status = 'CLOSED';

ALTER TABLE feedback_items ADD CONSTRAINT ck_feedback_status
    CHECK (status IN ('NOT_SET', 'NOT_NOW', 'NEED_YOUR_OPINION', 'PLANNED', 'IN_PROGRESS', 'DONE', 'MERGED'));

-- 4. New columns on feedback_items (sub-issues, assignment, Octocat inline editing, optimistic locking)
ALTER TABLE feedback_items ADD COLUMN parent_feedback_id UUID;
ALTER TABLE feedback_items ADD COLUMN assigned_team_id UUID;
ALTER TABLE feedback_items ADD COLUMN assignee_id UUID;
ALTER TABLE feedback_items ADD COLUMN notes TEXT;
ALTER TABLE feedback_items ADD COLUMN labels TEXT;
ALTER TABLE feedback_items ADD COLUMN approved BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE feedback_items ADD COLUMN visible_on_roadmap BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE feedback_items ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE feedback_items ADD CONSTRAINT fk_feedback_parent
    FOREIGN KEY (parent_feedback_id) REFERENCES feedback_items (id) ON DELETE SET NULL;
ALTER TABLE feedback_items ADD CONSTRAINT fk_feedback_team
    FOREIGN KEY (assigned_team_id) REFERENCES teams (id) ON DELETE SET NULL;
ALTER TABLE feedback_items ADD CONSTRAINT fk_feedback_assignee
    FOREIGN KEY (assignee_id) REFERENCES users (id) ON DELETE SET NULL;

CREATE INDEX idx_feedback_parent_id ON feedback_items (parent_feedback_id);
CREATE INDEX idx_feedback_assigned_team_id ON feedback_items (assigned_team_id);
CREATE INDEX idx_feedback_board_approved ON feedback_items (board_id, approved);

-- 5. Project Octocat saved views
CREATE TABLE project_views (
    id          UUID                        PRIMARY KEY,
    board_id    UUID                        NOT NULL,
    name        VARCHAR(120)                NOT NULL,
    view_type   VARCHAR(20)                 NOT NULL,
    config_json TEXT                        NOT NULL DEFAULT '{}',
    created_at  TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_project_views_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT ck_project_views_type CHECK (view_type IN ('TABLE', 'BOARD'))
);

CREATE INDEX idx_project_views_board_id ON project_views (board_id);

-- 6. Feedback image/file attachments metadata
CREATE TABLE feedback_attachments (
    id           UUID                        PRIMARY KEY,
    feedback_id  UUID                        NOT NULL,
    file_name    VARCHAR(255)                NOT NULL,
    content_type VARCHAR(100)                NOT NULL,
    file_url     VARCHAR(500)                NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_attachments_feedback FOREIGN KEY (feedback_id) REFERENCES feedback_items (id) ON DELETE CASCADE
);

CREATE INDEX idx_attachments_feedback_id ON feedback_attachments (feedback_id);

-- 7. Scheduled / draft changelogs, labels, and version_tag
ALTER TABLE changelogs ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED';
ALTER TABLE changelogs ADD COLUMN scheduled_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE changelogs ADD COLUMN labels VARCHAR(255);
ALTER TABLE changelogs ADD COLUMN version_tag VARCHAR(40);

UPDATE changelogs SET version_tag = version WHERE version IS NOT NULL AND version_tag IS NULL;

ALTER TABLE changelogs ADD CONSTRAINT ck_changelogs_status
    CHECK (status IN ('DRAFT', 'SCHEDULED', 'PUBLISHED'));

CREATE INDEX idx_changelogs_status_scheduled ON changelogs (status, scheduled_at);
