-- ============================================================================
-- NEXUS – MySQL 8.0 Core Schema
-- Auto-executed on first docker-compose up via /docker-entrypoint-initdb.d/
-- Character Set: utf8mb4 | Collation: utf8mb4_unicode_ci
-- ============================================================================

SET NAMES utf8mb4;
SET time_zone = '+00:00';
SET foreign_key_checks = 0;

-- ── 1. Roles ──────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS roles (
    id         CHAR(36)     NOT NULL DEFAULT (UUID()),
    name       VARCHAR(60)  NOT NULL UNIQUE,  -- SUPER_ADMIN, ORG_ADMIN, MANAGER, MEMBER
    description VARCHAR(255),
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- ── 2. Users ──────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id            CHAR(36)     NOT NULL DEFAULT (UUID()),
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    is_active     TINYINT(1)   NOT NULL DEFAULT 1,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_users_email (email)
) ENGINE=InnoDB;

-- ── 3. User Roles (Join) ──────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS user_roles (
    user_id CHAR(36) NOT NULL,
    role_id CHAR(36) NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 4. Organizations ──────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS organizations (
    id          CHAR(36)     NOT NULL DEFAULT (UUID()),
    name        VARCHAR(255) NOT NULL,
    slug        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    is_active   TINYINT(1)   NOT NULL DEFAULT 1,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_org_slug (slug)
) ENGINE=InnoDB;

-- ── 5. Organization Members ───────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS organization_members (
    id              CHAR(36)    NOT NULL DEFAULT (UUID()),
    organization_id CHAR(36)    NOT NULL,
    user_id         CHAR(36)    NOT NULL,
    role_name       VARCHAR(60) NOT NULL DEFAULT 'MEMBER',
    joined_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_org_member (organization_id, user_id),
    CONSTRAINT fk_om_org  FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_om_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 6. Subscription Plans ─────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS subscription_plans (
    id                      CHAR(36)       NOT NULL DEFAULT (UUID()),
    code                    VARCHAR(50)    NOT NULL UNIQUE,  -- FREE, PRO, ENTERPRISE
    name                    VARCHAR(100)   NOT NULL,
    description             TEXT,
    price_monthly           DECIMAL(10,2)  NOT NULL DEFAULT 0.00,
    max_workspaces          INT            NOT NULL DEFAULT 1,
    max_documents           INT            NOT NULL DEFAULT 10,
    max_storage_bytes       BIGINT         NOT NULL DEFAULT 52428800,  -- 50 MB
    max_ai_queries_month    INT            NOT NULL DEFAULT 100,
    features_json           JSON,
    is_active               TINYINT(1)     NOT NULL DEFAULT 1,
    created_at              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_plan_code (code)
) ENGINE=InnoDB;

-- ── 7. Subscriptions ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS subscriptions (
    id              CHAR(36)     NOT NULL DEFAULT (UUID()),
    organization_id CHAR(36)     NOT NULL,
    plan_id         CHAR(36)     NOT NULL,
    status          VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',  -- ACTIVE, CANCELLED, PAST_DUE
    current_period_start DATETIME(6) NOT NULL,
    current_period_end   DATETIME(6) NOT NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_sub_org  FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_plan FOREIGN KEY (plan_id) REFERENCES subscription_plans(id)
) ENGINE=InnoDB;

-- ── 8. Workspaces ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS workspaces (
    id              CHAR(36)     NOT NULL DEFAULT (UUID()),
    organization_id CHAR(36)     NOT NULL,
    name            VARCHAR(255) NOT NULL,
    slug            VARCHAR(100) NOT NULL,
    description     TEXT,
    is_active       TINYINT(1)   NOT NULL DEFAULT 1,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_workspace_org_slug (organization_id, slug),
    CONSTRAINT fk_ws_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 9. Workspace Members ──────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS workspace_members (
    id           CHAR(36)    NOT NULL DEFAULT (UUID()),
    workspace_id CHAR(36)    NOT NULL,
    user_id      CHAR(36)    NOT NULL,
    role_name    VARCHAR(60) NOT NULL DEFAULT 'MEMBER',
    joined_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_ws_member (workspace_id, user_id),
    CONSTRAINT fk_wm_ws   FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_wm_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 10. Knowledge Bases ───────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS knowledge_bases (
    id           CHAR(36)     NOT NULL DEFAULT (UUID()),
    workspace_id CHAR(36)     NOT NULL,
    name         VARCHAR(255) NOT NULL,
    description  TEXT,
    created_by   CHAR(36)     NOT NULL,
    is_active    TINYINT(1)   NOT NULL DEFAULT 1,
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_kb_workspace (workspace_id),
    CONSTRAINT fk_kb_ws   FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_kb_user FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB;

-- ── 11. Documents ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS documents (
    id                CHAR(36)     NOT NULL DEFAULT (UUID()),
    workspace_id      CHAR(36)     NOT NULL,
    knowledge_base_id CHAR(36)     NOT NULL,
    uploaded_by       CHAR(36)     NOT NULL,
    file_name         VARCHAR(500) NOT NULL,
    file_type         VARCHAR(20)  NOT NULL,  -- pdf, docx, txt
    file_size_bytes   BIGINT       NOT NULL,
    storage_path      VARCHAR(1000) NOT NULL,
    checksum_sha256   CHAR(64),
    status            VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    -- PENDING | PROCESSING | INDEXED | FAILED
    chunk_count       INT          NOT NULL DEFAULT 0,
    error_message     TEXT,
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_doc_workspace  (workspace_id),
    INDEX idx_doc_kb         (knowledge_base_id),
    INDEX idx_doc_status     (status),
    CONSTRAINT fk_doc_ws   FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_doc_kb   FOREIGN KEY (knowledge_base_id) REFERENCES knowledge_bases(id) ON DELETE CASCADE,
    CONSTRAINT fk_doc_user FOREIGN KEY (uploaded_by) REFERENCES users(id)
) ENGINE=InnoDB;

-- ── 12. Conversations ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS conversations (
    id                CHAR(36)     NOT NULL DEFAULT (UUID()),
    workspace_id      CHAR(36)     NOT NULL,
    knowledge_base_id CHAR(36),
    user_id           CHAR(36)     NOT NULL,
    title             VARCHAR(500) NOT NULL DEFAULT 'New Conversation',
    created_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_conv_workspace (workspace_id),
    INDEX idx_conv_user      (user_id),
    CONSTRAINT fk_conv_ws   FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE,
    CONSTRAINT fk_conv_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 13. Messages ──────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS messages (
    id               CHAR(36)    NOT NULL DEFAULT (UUID()),
    conversation_id  CHAR(36)    NOT NULL,
    sender_type      VARCHAR(20) NOT NULL,  -- USER | ASSISTANT
    content          LONGTEXT    NOT NULL,
    citations_json   JSON,                   -- [{docId, docName, pageNumber, excerpt, score}]
    input_tokens     INT         NOT NULL DEFAULT 0,
    output_tokens    INT         NOT NULL DEFAULT 0,
    created_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_msg_conv (conversation_id),
    CONSTRAINT fk_msg_conv FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 14. Usage Records ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS usage_records (
    id              CHAR(36)    NOT NULL DEFAULT (UUID()),
    workspace_id    CHAR(36)    NOT NULL,
    record_type     VARCHAR(50) NOT NULL,   -- AI_QUERY | DOCUMENT_UPLOAD | STORAGE_DELTA
    amount          BIGINT      NOT NULL DEFAULT 1,
    metadata_json   JSON,
    recorded_at     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_usage_workspace (workspace_id),
    INDEX idx_usage_type      (record_type),
    INDEX idx_usage_time      (recorded_at),
    CONSTRAINT fk_usage_ws FOREIGN KEY (workspace_id) REFERENCES workspaces(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 15. Invitations ───────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS invitations (
    id              CHAR(36)     NOT NULL DEFAULT (UUID()),
    organization_id CHAR(36)     NOT NULL,
    invited_by      CHAR(36)     NOT NULL,
    email           VARCHAR(255) NOT NULL,
    role_name       VARCHAR(60)  NOT NULL DEFAULT 'MEMBER',
    token           VARCHAR(255) NOT NULL UNIQUE,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',  -- PENDING | ACCEPTED | EXPIRED
    expires_at      DATETIME(6)  NOT NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_inv_token (token),
    INDEX idx_inv_email (email),
    CONSTRAINT fk_inv_org  FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_inv_user FOREIGN KEY (invited_by) REFERENCES users(id)
) ENGINE=InnoDB;

-- ── 16. Refresh Tokens ────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id         CHAR(36)     NOT NULL DEFAULT (UUID()),
    user_id    CHAR(36)     NOT NULL,
    token      VARCHAR(500) NOT NULL UNIQUE,
    expires_at DATETIME(6)  NOT NULL,
    revoked    TINYINT(1)   NOT NULL DEFAULT 0,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_rt_token   (token(255)),
    INDEX idx_rt_user    (user_id),
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ── 17. Audit Logs ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS audit_logs (
    id           CHAR(36)     NOT NULL DEFAULT (UUID()),
    user_id      CHAR(36),
    workspace_id CHAR(36),
    action       VARCHAR(100) NOT NULL,
    entity_type  VARCHAR(100),
    entity_id    CHAR(36),
    details_json JSON,
    ip_address   VARCHAR(45),
    created_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_audit_user      (user_id),
    INDEX idx_audit_workspace (workspace_id),
    INDEX idx_audit_action    (action),
    INDEX idx_audit_time      (created_at)
) ENGINE=InnoDB;

SET foreign_key_checks = 1;

-- ── Seed Default Roles ────────────────────────────────────────────────────────
INSERT IGNORE INTO roles (id, name, description) VALUES
    (UUID(), 'SUPER_ADMIN',    'Full system access including user management and billing'),
    (UUID(), 'ORG_ADMIN',      'Manage organization, workspaces, subscriptions and members'),
    (UUID(), 'MANAGER',        'Create knowledge bases, upload documents, configure workspaces'),
    (UUID(), 'MEMBER',         'Read documents, execute AI queries, view conversations');

-- ── Seed Default Subscription Plans ──────────────────────────────────────────
INSERT IGNORE INTO subscription_plans (id, code, name, description, price_monthly,
    max_workspaces, max_documents, max_storage_bytes, max_ai_queries_month, features_json)
VALUES
    (UUID(), 'FREE', 'Free Starter',
     'Ideal for individuals exploring AI-powered document search.',
     0.00, 1, 10, 52428800, 100,
     '["1 Workspace", "10 Documents", "50 MB Storage", "100 AI Queries/month", "Community Support"]'),

    (UUID(), 'PRO', 'Pro Knowledge',
     'Designed for professionals and small teams.',
     29.00, 5, 250, 2147483648, 2500,
     '["5 Workspaces", "250 Documents", "2 GB Storage", "2,500 AI Queries/month", "Priority Support", "Citation Drawer"]'),

    (UUID(), 'ENTERPRISE', 'Enterprise Suite',
     'Full organizational control with high throughput and dedicated support.',
     199.00, 50, 5000, 53687091200, 50000,
     '["50 Workspaces", "5,000 Documents", "50 GB Storage", "50,000 AI Queries/month", "SSO/SAML", "Dedicated Support", "Audit Logs"]');
