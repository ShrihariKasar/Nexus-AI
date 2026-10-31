-- ============================================================================
-- NEXUS RAG SAAS PLATFORM: SEED ROLES AND SUBSCRIPTION PLANS V2
-- ============================================================================

-- Seed Standard Roles
INSERT INTO roles (name, description) VALUES
    ('SUPER_ADMIN', 'Platform Administrator with system-wide privileges'),
    ('ORGANIZATION_ADMIN', 'Organization owner/admin with full team, billing, and resource control'),
    ('MANAGER', 'Workspace manager who can manage knowledge bases and documents'),
    ('MEMBER', 'Standard member who can query, upload, and view documents'),
    ('INDIVIDUAL_USER', 'Standard individual user for personal workspaces')
ON CONFLICT (name) DO NOTHING;

-- Seed Default Subscription Plans
INSERT INTO subscription_plans (
    code, name, description, price_monthly, max_workspaces, max_documents,
    max_storage_bytes, max_ai_queries_per_month, features_json, is_active
) VALUES
    (
        'FREE',
        'Free Starter',
        'Ideal for individuals exploring AI-powered document search and personal knowledge management.',
        0.00,
        1,
        10,
        52428800, -- 50 MB
        100,
        '["1 Personal Workspace", "10 Documents Max", "50 MB Storage", "100 AI Queries / month", "Standard Vector Retrieval", "Community Support"]',
        TRUE
    ),
    (
        'PRO',
        'Pro Knowledge',
        'Designed for professionals, researchers, and growing teams requiring larger capacity and advanced RAG.',
        29.00,
        5,
        250,
        2147483648, -- 2 GB
        2500,
        '["5 Workspaces", "250 Documents", "2 GB Storage", "2,500 AI Queries / month", "High-Priority Vector Indexing", "Direct Citation Drawer", "Email Support"]',
        TRUE
    ),
    (
        'ENTERPRISE',
        'Enterprise Suite',
        'Full organizational control, custom limits, team governance, and dedicated AI throughput.',
        199.00,
        50,
        5000,
        53687091200, -- 50 GB
        50000,
        '["50 Team Workspaces", "5,000 Documents", "50 GB Storage", "50,000 AI Queries / month", "Full Organization Governance", "Custom Chunking & Embedding Rules", "24/7 Dedicated Support", "Audit Logs"]',
        TRUE
    )
ON CONFLICT (code) DO NOTHING;
