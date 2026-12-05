-- ============================================================================
-- NEXUS — Phase 3: pgvector Extension & Document Chunk Embeddings
-- Target Database: PostgreSQL 18.1 + pgvector
-- ============================================================================

-- 1. Enable pgvector extension
CREATE EXTENSION IF NOT EXISTS vector;

-- 2. Store chunk vector embeddings (768-dim via gemini-embedding-001 MRL)
CREATE TABLE document_chunk_embeddings (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    chunk_id          UUID         NOT NULL,
    document_id       UUID         NOT NULL,
    knowledge_base_id UUID         NOT NULL,
    embedding         vector(768)  NOT NULL,
    model_name        VARCHAR(128) NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_document_chunk_embeddings_chunk UNIQUE (chunk_id),
    CONSTRAINT fk_chunk_embeddings_chunk FOREIGN KEY (chunk_id)
        REFERENCES document_chunks (id) ON DELETE CASCADE,
    CONSTRAINT fk_chunk_embeddings_document FOREIGN KEY (document_id)
        REFERENCES documents (id) ON DELETE CASCADE,
    CONSTRAINT fk_chunk_embeddings_kb FOREIGN KEY (knowledge_base_id)
        REFERENCES knowledge_bases (id) ON DELETE CASCADE
);

-- 3. B-tree indexes for scoped filtering and cascading/cleanup queries
CREATE INDEX idx_chunk_embeddings_document_id ON document_chunk_embeddings (document_id);
CREATE INDEX idx_chunk_embeddings_kb_id ON document_chunk_embeddings (knowledge_base_id);

-- 4. HNSW index for fast cosine similarity search (<=> operator)
CREATE INDEX idx_chunk_embeddings_vector_cosine
    ON document_chunk_embeddings USING hnsw (embedding vector_cosine_ops);
