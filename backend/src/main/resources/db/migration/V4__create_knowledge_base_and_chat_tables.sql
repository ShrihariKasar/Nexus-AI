-- ============================================================================
-- NEXUS — Phase 4: Knowledge Bases & AI Chat Tables
-- Target Database: PostgreSQL 17+
-- ============================================================================

-- 1. Knowledge Bases
CREATE TABLE knowledge_bases (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID         NULL,
    workspace_id    UUID         NULL,
    name            VARCHAR(255) NOT NULL,
    description     TEXT         NULL,
    document_count  INTEGER      NOT NULL DEFAULT 0,
    status          VARCHAR(32)  NOT NULL DEFAULT 'ACTIVE',
    created_by      UUID         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_kb_name_not_blank CHECK (LENGTH(TRIM(name)) > 0),
    CONSTRAINT chk_kb_status CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    CONSTRAINT fk_kb_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_kb_workspace FOREIGN KEY (workspace_id)
        REFERENCES workspaces (id) ON DELETE CASCADE,
    CONSTRAINT fk_kb_created_by FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_kb_organization_id ON knowledge_bases (organization_id);
CREATE INDEX idx_kb_workspace_id ON knowledge_bases (workspace_id);
CREATE INDEX idx_kb_created_by ON knowledge_bases (created_by);
CREATE INDEX idx_kb_status ON knowledge_bases (status);

-- 2. Chat Conversations
CREATE TABLE conversations (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID         NOT NULL,
    knowledge_base_id UUID         NULL,
    title             VARCHAR(255) NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_conversations_title_not_blank CHECK (LENGTH(TRIM(title)) > 0),
    CONSTRAINT fk_conversations_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_conversations_kb FOREIGN KEY (knowledge_base_id)
        REFERENCES knowledge_bases (id) ON DELETE SET NULL
);

CREATE INDEX idx_conversations_user_id ON conversations (user_id);
CREATE INDEX idx_conversations_kb_id ON conversations (knowledge_base_id);
CREATE INDEX idx_conversations_updated_at ON conversations (updated_at DESC);

-- 3. Chat Messages
CREATE TABLE chat_messages (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID        NOT NULL,
    role            VARCHAR(32) NOT NULL,
    content         TEXT        NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_chat_messages_role CHECK (role IN ('USER', 'ASSISTANT')),
    CONSTRAINT chk_chat_messages_content_not_blank CHECK (LENGTH(TRIM(content)) > 0),
    CONSTRAINT fk_chat_messages_conversation FOREIGN KEY (conversation_id)
        REFERENCES conversations (id) ON DELETE CASCADE
);

CREATE INDEX idx_chat_messages_conversation_id ON chat_messages (conversation_id);
CREATE INDEX idx_chat_messages_created_at ON chat_messages (created_at ASC);
