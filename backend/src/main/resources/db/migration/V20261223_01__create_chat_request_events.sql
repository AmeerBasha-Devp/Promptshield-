CREATE TABLE IF NOT EXISTS chat_request_events (
    id              UUID PRIMARY KEY,
    owner_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    conversation_id UUID NOT NULL,
    model_id        VARCHAR(80) NOT NULL,
    privacy_mode    VARCHAR(16) NOT NULL,
    pii_count       INTEGER NOT NULL DEFAULT 0,
    status          VARCHAR(16) NOT NULL,
    error_code      VARCHAR(32),
    error_summary   VARCHAR(120),
    created_at      TIMESTAMPTZ NOT NULL,
    completed_at    TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_chat_request_events_owner_created
    ON chat_request_events (owner_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_chat_request_events_conversation
    ON chat_request_events (conversation_id);
