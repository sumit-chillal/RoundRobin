-- RoundRobin Phase 1 Schema
-- Compatible with PostgreSQL 16 and H2 (MODE=PostgreSQL)

CREATE TABLE boards (
    id                  UUID                        PRIMARY KEY,
    name                VARCHAR(120)                NOT NULL,
    slug                VARCHAR(120)                NOT NULL,
    custom_domain       VARCHAR(255),
    allow_anonymous     BOOLEAN                     NOT NULL DEFAULT TRUE,
    white_label_enabled BOOLEAN                     NOT NULL DEFAULT FALSE,
    logo_url            VARCHAR(500),
    brand_color         VARCHAR(32)                 NOT NULL DEFAULT '#4F46E5',
    default_language    VARCHAR(16)                 NOT NULL DEFAULT 'en',
    created_at          TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT uk_boards_slug UNIQUE (slug),
    CONSTRAINT uk_boards_custom_domain UNIQUE (custom_domain)
);

CREATE TABLE users (
    id            UUID                        PRIMARY KEY,
    email         VARCHAR(255)                NOT NULL,
    name          VARCHAR(120)                NOT NULL,
    password_hash VARCHAR(255)                NOT NULL,
    role          VARCHAR(20)                 NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'USER'))
);

CREATE TABLE api_keys (
    id          UUID                        PRIMARY KEY,
    board_id    UUID                        NOT NULL,
    name        VARCHAR(120)                NOT NULL,
    key_prefix  VARCHAR(24)                 NOT NULL,
    key_hash    VARCHAR(64)                 NOT NULL,
    revoked     BOOLEAN                     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_api_keys_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT uk_api_keys_hash UNIQUE (key_hash)
);

CREATE INDEX idx_api_keys_board_id ON api_keys (board_id);

CREATE TABLE feedback_items (
    id             UUID                        PRIMARY KEY,
    board_id       UUID                        NOT NULL,
    author_id      UUID,
    title          VARCHAR(200)                NOT NULL,
    slug           VARCHAR(200)                NOT NULL,
    description    TEXT                        NOT NULL,
    category       VARCHAR(80)                 NOT NULL DEFAULT 'Feature',
    status         VARCHAR(20)                 NOT NULL DEFAULT 'OPEN',
    merged_into_id UUID,
    is_spam        BOOLEAN                     NOT NULL DEFAULT FALSE,
    vote_count     INTEGER                     NOT NULL DEFAULT 0,
    created_at     TIMESTAMP WITH TIME ZONE    NOT NULL,
    updated_at     TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_feedback_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_author FOREIGN KEY (author_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_feedback_merged_into FOREIGN KEY (merged_into_id) REFERENCES feedback_items (id) ON DELETE SET NULL,
    CONSTRAINT uk_feedback_board_slug UNIQUE (board_id, slug),
    CONSTRAINT ck_feedback_status CHECK (status IN ('OPEN', 'PLANNED', 'IN_PROGRESS', 'COMPLETED', 'MERGED')),
    CONSTRAINT ck_feedback_vote_count CHECK (vote_count >= 0)
);

CREATE INDEX idx_feedback_board_id ON feedback_items (board_id);
CREATE INDEX idx_feedback_board_status ON feedback_items (board_id, status);
CREATE INDEX idx_feedback_board_category ON feedback_items (board_id, category);

CREATE TABLE votes (
    id                UUID                        PRIMARY KEY,
    feedback_id       UUID                        NOT NULL,
    user_id           UUID,
    voter_fingerprint VARCHAR(128),
    created_at        TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_votes_feedback FOREIGN KEY (feedback_id) REFERENCES feedback_items (id) ON DELETE CASCADE,
    CONSTRAINT fk_votes_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_votes_feedback_user UNIQUE (feedback_id, user_id),
    CONSTRAINT uk_votes_feedback_fingerprint UNIQUE (feedback_id, voter_fingerprint)
);

CREATE INDEX idx_votes_feedback_id ON votes (feedback_id);

CREATE TABLE comments (
    id          UUID                        PRIMARY KEY,
    feedback_id UUID                        NOT NULL,
    author_id   UUID,
    author_name VARCHAR(120)                NOT NULL,
    body        TEXT                        NOT NULL,
    is_official BOOLEAN                     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_comments_feedback FOREIGN KEY (feedback_id) REFERENCES feedback_items (id) ON DELETE CASCADE,
    CONSTRAINT fk_comments_author FOREIGN KEY (author_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_comments_feedback_id ON comments (feedback_id);

CREATE TABLE changelogs (
    id           UUID                        PRIMARY KEY,
    board_id     UUID                        NOT NULL,
    title        VARCHAR(200)                NOT NULL,
    content      TEXT                        NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE,
    created_at   TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_changelogs_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE
);

CREATE INDEX idx_changelogs_board_id ON changelogs (board_id);
CREATE INDEX idx_changelogs_board_published ON changelogs (board_id, published_at);
