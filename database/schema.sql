-- Run as a PostgreSQL superuser (e.g. psql -U postgres)
-- CREATE USER promptshield WITH PASSWORD 'change_me';
-- CREATE DATABASE promptshield OWNER promptshield;

-- Then, connected to the promptshield database:
CREATE TABLE IF NOT EXISTS users (
    id            UUID PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,          -- BCrypt hash (60 chars), never the password
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS privacy_settings (
    id                 UUID PRIMARY KEY,
    user_id            UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    privacy_mode       VARCHAR(16) NOT NULL DEFAULT 'STRICT',
    review_before_send BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at         TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS revoked_tokens (
    jti        VARCHAR(64) PRIMARY KEY,
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_revoked_tokens_expires ON revoked_tokens (expires_at);

-- Temporary original-value maps are encrypted with AES-256-GCM in the application.
-- Keep encryption keys outside PostgreSQL and source control.
CREATE TABLE IF NOT EXISTS encrypted_pii_mappings (
    id                UUID PRIMARY KEY,
    owner_id          UUID NOT NULL,
    conversation_id   UUID NOT NULL,
    source_message_id UUID NOT NULL,
    iv_base64         VARCHAR(32) NOT NULL,
    ciphertext_base64 VARCHAR(24000) NOT NULL,
    expires_at        TIMESTAMPTZ NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_pii_mapping_expiry ON encrypted_pii_mappings (expires_at);
CREATE INDEX IF NOT EXISTS idx_pii_mapping_owner_expiry ON encrypted_pii_mappings (owner_id, expires_at);

-- Privacy-safe request telemetry. Prompt/response bodies and provider error text are never stored here.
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
