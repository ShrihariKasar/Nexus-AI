-- ============================================================================
-- NEXUS — Phase 5: Auditable Analytics Events Table
-- Target Database: PostgreSQL 18.1
-- ============================================================================

CREATE TABLE analytics_events (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id   UUID         NULL,
    workspace_id      UUID         NULL,
    knowledge_base_id UUID         NULL,
    user_id           UUID         NULL,
    event_type        VARCHAR(64)  NOT NULL,
    status            VARCHAR(32)  NOT NULL DEFAULT 'SUCCESS',
    duration_ms       BIGINT       NULL,
    result_count      INTEGER      NULL,
    correlation_id    VARCHAR(64)  NULL,
    metadata          JSONB        NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_analytics_events_org FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_analytics_events_ws FOREIGN KEY (workspace_id)
        REFERENCES workspaces (id) ON DELETE SET NULL,
    CONSTRAINT fk_analytics_events_kb FOREIGN KEY (knowledge_base_id)
        REFERENCES knowledge_bases (id) ON DELETE SET NULL,
    CONSTRAINT fk_analytics_events_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_analytics_events_org_created ON analytics_events (organization_id, created_at DESC);
CREATE INDEX idx_analytics_events_kb_created ON analytics_events (knowledge_base_id, created_at DESC);
CREATE INDEX idx_analytics_events_type_created ON analytics_events (event_type, created_at DESC);
CREATE INDEX idx_analytics_events_user_created ON analytics_events (user_id, created_at DESC);
CREATE UNIQUE INDEX uq_analytics_events_type_corr
    ON analytics_events (event_type, correlation_id)
    WHERE correlation_id IS NOT NULL;
