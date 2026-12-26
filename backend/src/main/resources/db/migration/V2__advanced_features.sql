-- RoundRobin Phase 2 Schema: Admin Controls, Sentiment, Webhooks, API Key Lifecycle
-- Compatible with PostgreSQL 16 and H2 (MODE=PostgreSQL)

-- Evolve api_keys from V1 (replace revoked -> active, add last_used_at)
ALTER TABLE api_keys ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;
UPDATE api_keys SET active = NOT revoked;
ALTER TABLE api_keys DROP COLUMN revoked;
ALTER TABLE api_keys ADD COLUMN last_used_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_api_keys_board_active ON api_keys (board_id, active);

-- Webhooks for outbound notifications (Discord / Generic)
CREATE TABLE webhooks (
    id           UUID                        PRIMARY KEY,
    board_id     UUID                        NOT NULL,
    name         VARCHAR(120)                NOT NULL,
    target_url   VARCHAR(500)                NOT NULL,
    channel_type VARCHAR(20)                 NOT NULL,
    events       VARCHAR(255)                NOT NULL,
    secret       VARCHAR(255),
    active       BOOLEAN                     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP WITH TIME ZONE    NOT NULL,
    CONSTRAINT fk_webhooks_board FOREIGN KEY (board_id) REFERENCES boards (id) ON DELETE CASCADE,
    CONSTRAINT ck_webhooks_channel_type CHECK (channel_type IN ('DISCORD', 'GENERIC'))
);

CREATE INDEX idx_webhooks_board_id ON webhooks (board_id);

-- Sentiment classification tag on feedback_items
ALTER TABLE feedback_items ADD COLUMN sentiment_tag VARCHAR(30) NOT NULL DEFAULT 'NEUTRAL';
ALTER TABLE feedback_items ADD CONSTRAINT ck_feedback_sentiment_tag
    CHECK (sentiment_tag IN ('POSITIVE', 'NEUTRAL', 'NEGATIVE', 'FEATURE_REQUEST', 'BUG'));

CREATE INDEX idx_feedback_board_sentiment ON feedback_items (board_id, sentiment_tag);
