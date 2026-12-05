-- ============================================================================
-- NEXUS – PostgreSQL 16 + pgvector Initialization
-- Vector embedding storage for RAG semantic search
-- ============================================================================

-- Enable required extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "vector";

-- ============================================================================
-- Document Chunks: stores chunked text + 768-dim Gemini embeddings
-- workspace_id and knowledge_base_id mirror MySQL IDs (not FK-linked across DBs)
-- ============================================================================
CREATE TABLE IF NOT EXISTS document_chunks (
    id                 UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    document_id        VARCHAR(36) NOT NULL,
    workspace_id       VARCHAR(36) NOT NULL,
    knowledge_base_id  VARCHAR(36) NOT NULL,
    chunk_index        INTEGER     NOT NULL,
    content            TEXT        NOT NULL,
    page_number        INTEGER,
    section_title      VARCHAR(255),
    token_count        INTEGER     NOT NULL DEFAULT 0,
    embedding          vector(768),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ── Tenant Isolation Indexes ──────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_chunks_workspace      ON document_chunks(workspace_id);
CREATE INDEX IF NOT EXISTS idx_chunks_document       ON document_chunks(document_id);
CREATE INDEX IF NOT EXISTS idx_chunks_knowledge_base ON document_chunks(knowledge_base_id);
CREATE INDEX IF NOT EXISTS idx_chunks_ws_kb          ON document_chunks(workspace_id, knowledge_base_id);

-- ── HNSW Cosine Similarity Vector Index ──────────────────────────────────────
-- Uses Hierarchical Navigable Small World graph for sub-millisecond ANN search
-- ef_construction=64, m=16 balances recall quality and build time
CREATE INDEX IF NOT EXISTS idx_chunks_embedding_hnsw
    ON document_chunks
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- ============================================================================
-- Comments documenting query patterns used by the RAG engine
-- ============================================================================
COMMENT ON TABLE document_chunks IS
    'RAG vector store: each row is one semantic chunk of a document with its 768-dim embedding. '
    'Cosine similarity search: SELECT * FROM document_chunks WHERE workspace_id=? ORDER BY embedding <=> ?::vector LIMIT ?';

COMMENT ON COLUMN document_chunks.embedding IS
    '768-dimensional float vector from Gemini text-embedding-004. '
    'Cosine distance operator: <=>. Example: embedding <=> ''[0.1, 0.2, ...]''::vector';
