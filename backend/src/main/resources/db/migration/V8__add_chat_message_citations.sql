-- ============================================================================
-- NEXUS — Phase 4: Persist Structured RAG Citations on Chat Messages
-- Target Database: PostgreSQL 18.1
-- ============================================================================

ALTER TABLE chat_messages
    ADD COLUMN sources JSONB NULL;
