-- ============================================================================
-- Phase 3: Multi-tenancy — organizations, departments and memberships.
-- Users (identity) belong to organizations (tenants) via organization_members.
-- The active tenant is derived server-side from the JWT, never from client input.
-- ============================================================================

CREATE TABLE organizations (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name             VARCHAR(150) NOT NULL,
    legal_name       VARCHAR(200),
    tax_id           VARCHAR(30),
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    default_currency VARCHAR(3)  NOT NULL DEFAULT 'INR',
    locale           VARCHAR(10) NOT NULL DEFAULT 'en',
    timezone         VARCHAR(50) NOT NULL DEFAULT 'Asia/Kolkata',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    version          BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_org_status CHECK (status IN ('ACTIVE','SUSPENDED'))
);

CREATE TABLE departments (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_department_org_name UNIQUE (organization_id, name)
);

CREATE TABLE organization_members (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id         UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    department_id   UUID REFERENCES departments(id) ON DELETE SET NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_member_org_user UNIQUE (organization_id, user_id),
    CONSTRAINT chk_member_status CHECK (status IN ('ACTIVE','INVITED','DISABLED'))
);

CREATE INDEX idx_departments_org ON departments(organization_id);
CREATE INDEX idx_members_org ON organization_members(organization_id);
CREATE INDEX idx_members_user ON organization_members(user_id);

-- Remember which organization a refresh-token session is scoped to, so org
-- switching survives access-token rotation.
ALTER TABLE refresh_tokens ADD COLUMN selected_org_id UUID;
