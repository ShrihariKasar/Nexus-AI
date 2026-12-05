-- ============================================================================
-- NEXUS — Phase 5: Documents & Document Chunks Tables
-- Target Database: PostgreSQL 17+
-- ============================================================================

-- 1. Documents
CREATE TABLE documents (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    knowledge_base_id UUID         NOT NULL,
    uploaded_by       UUID         NOT NULL,
    file_name         VARCHAR(255) NOT NULL,
    file_type         VARCHAR(64)  NOT NULL,
    file_size         BIGINT       NOT NULL,
    status            VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
    chunk_count       INTEGER      NOT NULL DEFAULT 0,
    error_message     TEXT         NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_documents_file_name_not_blank CHECK (LENGTH(TRIM(file_name)) > 0),
    CONSTRAINT chk_documents_file_size_positive CHECK (file_size >= 0),
    CONSTRAINT chk_documents_status CHECK (status IN ('PENDING', 'PROCESSING', 'INDEXED', 'FAILED')),
    CONSTRAINT fk_documents_kb FOREIGN KEY (knowledge_base_id)
        REFERENCES knowledge_bases (id) ON DELETE CASCADE,
    CONSTRAINT fk_documents_uploaded_by FOREIGN KEY (uploaded_by)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_documents_kb_id ON documents (knowledge_base_id);
CREATE INDEX idx_documents_uploaded_by ON documents (uploaded_by);
CREATE INDEX idx_documents_status ON documents (status);
CREATE INDEX idx_documents_created_at ON documents (created_at DESC);

-- 2. Document Chunks
CREATE TABLE document_chunks (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id UUID        NOT NULL,
    chunk_index INTEGER     NOT NULL,
    content     TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_document_chunks_doc_idx UNIQUE (document_id, chunk_index),
    CONSTRAINT fk_document_chunks_document FOREIGN KEY (document_id)
        REFERENCES documents (id) ON DELETE CASCADE
);

CREATE INDEX idx_document_chunks_document_id ON document_chunks (document_id);
