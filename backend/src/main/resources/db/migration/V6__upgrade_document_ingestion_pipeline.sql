-- ============================================================================
-- NEXUS — Phase 6: Document Ingestion Pipeline, Storage Keys & Outbox Jobs
-- Target Database: PostgreSQL 17+
-- ============================================================================

-- 1. Upgrade documents table with object-storage metadata & processing lifecycle
ALTER TABLE documents
    ADD COLUMN original_filename VARCHAR(500),
    ADD COLUMN storage_key       VARCHAR(1000),
    ADD COLUMN content_type      VARCHAR(255),
    ADD COLUMN file_extension    VARCHAR(20),
    ADD COLUMN checksum          VARCHAR(128),
    ADD COLUMN total_pages       INTEGER,
    ADD COLUMN total_chunks      INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN processed_at      TIMESTAMPTZ;

UPDATE documents
SET original_filename = file_name,
    storage_key       = CONCAT('legacy/', id::text),
    file_extension    = LOWER(file_type),
    total_chunks      = chunk_count
WHERE original_filename IS NULL;

ALTER TABLE documents
    ALTER COLUMN original_filename SET NOT NULL,
    ALTER COLUMN storage_key SET NOT NULL;

ALTER TABLE documents
    DROP CONSTRAINT IF EXISTS chk_documents_status;

UPDATE documents
SET status = 'UPLOADED'
WHERE status = 'PENDING';

ALTER TABLE documents
    ADD CONSTRAINT chk_documents_status
        CHECK (status IN ('UPLOADING', 'UPLOADED', 'PROCESSING', 'PROCESSED', 'INDEXED', 'FAILED'));

CREATE INDEX IF NOT EXISTS idx_documents_kb_checksum ON documents (knowledge_base_id, checksum);

-- 2. Upgrade document_chunks with token_count, page_number, and JSONB metadata
ALTER TABLE document_chunks
    ADD COLUMN token_count INTEGER,
    ADD COLUMN page_number INTEGER,
    ADD COLUMN metadata    JSONB;

-- 3. Database-backed Outbox / Processing Jobs Table
CREATE TABLE document_processing_jobs (
    id           UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id  UUID        NOT NULL,
    status       VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    attempts     INTEGER     NOT NULL DEFAULT 0,
    max_attempts INTEGER     NOT NULL DEFAULT 3,
    last_error   TEXT        NULL,
    locked_at    TIMESTAMPTZ NULL,
    next_run_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_doc_jobs_document UNIQUE (document_id),
    CONSTRAINT chk_doc_jobs_status CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED')),
    CONSTRAINT fk_doc_jobs_document FOREIGN KEY (document_id)
        REFERENCES documents (id) ON DELETE CASCADE
);

CREATE INDEX idx_doc_jobs_status_next_run ON document_processing_jobs (status, next_run_at);
