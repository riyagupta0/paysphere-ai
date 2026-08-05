-- ============================================================================
-- PaySphere AI - Baseline migration (Phase 0)
-- Establishes required PostgreSQL extensions and a schema-version anchor.
-- Business tables are introduced in later phases (auth/RBAC in Phase 2, etc.).
-- ============================================================================

-- UUID generation (gen_random_uuid) and general crypto helpers.
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Trigram support for fuzzy search; full-text search uses built-in tsvector.
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- Lightweight metadata table so a fresh database is never completely empty
-- and so we can record platform-level baseline facts.
CREATE TABLE platform_metadata (
    key         VARCHAR(100) PRIMARY KEY,
    value       TEXT NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

INSERT INTO platform_metadata (key, value)
VALUES ('schema_baseline', 'phase-0');
