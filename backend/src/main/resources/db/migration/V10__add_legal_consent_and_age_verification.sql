-- V10: Track age confirmation and legal policy consent timestamps on users
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS age_confirmed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS terms_accepted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS privacy_accepted_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS terms_version VARCHAR(32);
