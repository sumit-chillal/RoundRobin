-- RoundRobin Phase 6 Schema: Team Invites, Board Members, Changelog Version/Author, CLOSED status
-- Compatible with PostgreSQL 16 and H2 (MODE=PostgreSQL)

CREATE TABLE team_invites (
    id         UUID                        PRIMARY KEY,
    board_id   UUID                        NOT NULL,
    email      VARCHAR(255)                NOT NULL,
    role       VARCHAR(20)                 NOT NULL,
    token      VARCHAR(128)                NOT NULL,
    status     VARCHAR(20)                 NOT NULL DEFAULT 'PENDING',
    expires_at TIMESTAMP WITH TIME ZONE    NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_team_invites_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT uk_team_invites_token UNIQUE (token),
    CONSTRAINT ck_team_invites_role CHECK (role IN ('ADMIN', 'MEMBER')),
    CONSTRAINT ck_team_invites_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED'))
);

CREATE INDEX idx_team_invites_board_id ON team_invites (board_id);
CREATE INDEX idx_team_invites_email ON team_invites (email);

CREATE TABLE board_members (
    id        UUID                        PRIMARY KEY,
    board_id  UUID                        NOT NULL,
    user_id   UUID                        NOT NULL,
    role      VARCHAR(20)                 NOT NULL,
    joined_at TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_board_members_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT fk_board_members_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_board_members_board_user UNIQUE (board_id, user_id),
    CONSTRAINT ck_board_members_role CHECK (role IN ('ADMIN', 'MEMBER'))
);

CREATE INDEX idx_board_members_board_id ON board_members (board_id);
CREATE INDEX idx_board_members_user_id ON board_members (user_id);

-- Version & author_name on changelogs
ALTER TABLE changelogs ADD COLUMN version VARCHAR(40);
ALTER TABLE changelogs ADD COLUMN author_name VARCHAR(120);

-- Allow CLOSED status in feedback_items
ALTER TABLE feedback_items DROP CONSTRAINT ck_feedback_status;
ALTER TABLE feedback_items ADD CONSTRAINT ck_feedback_status
    CHECK (status IN ('OPEN', 'PLANNED', 'IN_PROGRESS', 'COMPLETED', 'CLOSED', 'MERGED'));
