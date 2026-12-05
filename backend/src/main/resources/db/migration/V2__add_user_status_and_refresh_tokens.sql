-- ============================================================================
-- NEXUS — Phase 2: User Status & Refresh Token Persistence
-- Target Database: PostgreSQL 17
-- ============================================================================

-- 1. Add explicit account status to users
ALTER TABLE users
    ADD COLUMN status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE';

ALTER TABLE users
    ADD CONSTRAINT chk_users_status
        CHECK (status IN ('ACTIVE', 'PENDING_VERIFICATION', 'SUSPENDED', 'DISABLED'));

CREATE INDEX idx_users_status ON users (status);

-- 2. Persisted Refresh Tokens (stores SHA-256 token hash, never raw token)
CREATE TABLE refresh_tokens (
    id                      UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID         NOT NULL,
    token_hash              VARCHAR(64)  NOT NULL,
    expires_at              TIMESTAMPTZ  NOT NULL,
    revoked_at              TIMESTAMPTZ  NULL,
    replaced_by_token_hash  VARCHAR(64)  NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);
