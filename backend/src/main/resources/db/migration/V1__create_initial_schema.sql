-- ============================================================================
-- NEXUS — Phase 1 Initial Schema Foundation
-- Target Database: PostgreSQL 17 + pgvector
-- Ownership: Flyway owns all DDL changes (hibernate.ddl-auto = validate)
-- ============================================================================

-- 1. Roles (separates global PLATFORM authority from ORGANIZATION permissions)
CREATE TABLE roles (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(64)  NOT NULL,
    scope       VARCHAR(32)  NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_roles_name UNIQUE (name),
    CONSTRAINT chk_roles_scope CHECK (scope IN ('PLATFORM', 'ORGANIZATION'))
);

CREATE INDEX idx_roles_scope ON roles (scope);

-- 2. Users
CREATE TABLE users (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email            VARCHAR(320) NOT NULL,
    password_hash    VARCHAR(255) NOT NULL,
    full_name        VARCHAR(255) NOT NULL,
    platform_role_id UUID         NULL,
    is_active        BOOLEAN      NOT NULL DEFAULT TRUE,
    email_verified   BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at    TIMESTAMPTZ  NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_email_not_blank CHECK (LENGTH(TRIM(email)) > 0),
    CONSTRAINT chk_users_full_name_not_blank CHECK (LENGTH(TRIM(full_name)) > 0),
    CONSTRAINT fk_users_platform_role FOREIGN KEY (platform_role_id)
        REFERENCES roles (id) ON DELETE RESTRICT
);

CREATE INDEX idx_users_email ON users (email);
CREATE INDEX idx_users_platform_role_id ON users (platform_role_id);
CREATE INDEX idx_users_is_active ON users (is_active);

-- 3. Organizations
CREATE TABLE organizations (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(255) NOT NULL,
    slug       VARCHAR(120) NOT NULL,
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by UUID         NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_organizations_slug UNIQUE (slug),
    CONSTRAINT chk_organizations_name_not_blank CHECK (LENGTH(TRIM(name)) > 0),
    CONSTRAINT chk_organizations_slug_format CHECK (slug ~ '^[a-z0-9]+(?:-[a-z0-9]+)*$'),
    CONSTRAINT fk_organizations_created_by FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_organizations_slug ON organizations (slug);
CREATE INDEX idx_organizations_is_active ON organizations (is_active);
CREATE INDEX idx_organizations_created_by ON organizations (created_by);

-- 4. Organization Members (multi-tenant membership + organization-scoped role)
CREATE TABLE organization_members (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID        NOT NULL,
    user_id         UUID        NOT NULL,
    role_id         UUID        NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    joined_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_org_members_org_user UNIQUE (organization_id, user_id),
    CONSTRAINT chk_org_members_status CHECK (status IN ('ACTIVE', 'INVITED', 'SUSPENDED')),
    CONSTRAINT fk_org_members_organization FOREIGN KEY (organization_id)
        REFERENCES organizations (id) ON DELETE CASCADE,
    CONSTRAINT fk_org_members_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_org_members_role FOREIGN KEY (role_id)
        REFERENCES roles (id) ON DELETE RESTRICT
);

CREATE INDEX idx_org_members_organization_id ON organization_members (organization_id);
CREATE INDEX idx_org_members_user_id ON organization_members (user_id);
CREATE INDEX idx_org_members_role_id ON organization_members (role_id);
CREATE INDEX idx_org_members_org_status ON organization_members (organization_id, status);
