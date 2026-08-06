-- ============================================================================
-- Phase 5: Purchase requests + configurable approval workflow + audit foundation.
-- Approval rules are per-org (amount tiers -> ordered approver roles). Approval
-- steps are generic (entity_type/entity_id) so purchase orders reuse them later.
-- ============================================================================

CREATE TABLE approval_rules (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    min_amount      NUMERIC(19,4) NOT NULL DEFAULT 0,
    max_amount      NUMERIC(19,4),                 -- null = no upper bound
    approver_roles  VARCHAR(255) NOT NULL,         -- ordered, comma-separated role codes
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_approval_rules_org ON approval_rules(organization_id);

CREATE TABLE purchase_requests (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    requester_id    UUID NOT NULL REFERENCES users(id),
    department_id   UUID REFERENCES departments(id) ON DELETE SET NULL,
    title           VARCHAR(200) NOT NULL,
    justification   TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_estimate  NUMERIC(19,4) NOT NULL DEFAULT 0,
    currency        VARCHAR(3) NOT NULL DEFAULT 'INR',
    submitted_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_pr_status CHECK (status IN ('DRAFT','SUBMITTED','APPROVED','REJECTED','CANCELLED'))
);
CREATE INDEX idx_pr_org ON purchase_requests(organization_id);
CREATE INDEX idx_pr_status ON purchase_requests(status);
CREATE INDEX idx_pr_requester ON purchase_requests(requester_id);

CREATE TABLE purchase_request_items (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_request_id  UUID NOT NULL REFERENCES purchase_requests(id) ON DELETE CASCADE,
    product_id           UUID REFERENCES products(id) ON DELETE SET NULL,
    description          VARCHAR(300) NOT NULL,
    quantity             INT NOT NULL DEFAULT 1,
    estimated_unit_price NUMERIC(19,4) NOT NULL DEFAULT 0,
    line_total           NUMERIC(19,4) NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_pr_items_pr ON purchase_request_items(purchase_request_id);

CREATE TABLE approval_steps (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    entity_type     VARCHAR(40) NOT NULL,
    entity_id       UUID NOT NULL,
    step_order      INT NOT NULL,
    required_role   VARCHAR(50) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    approver_id     UUID REFERENCES users(id),
    reason          VARCHAR(500),
    acted_at        TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_step_status CHECK (status IN ('PENDING','APPROVED','REJECTED','SKIPPED'))
);
CREATE INDEX idx_steps_entity ON approval_steps(entity_type, entity_id);

CREATE TABLE audit_logs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID,
    actor_id        UUID,
    actor_email     VARCHAR(255),
    action          VARCHAR(80) NOT NULL,
    entity_type     VARCHAR(60),
    entity_id       UUID,
    message         VARCHAR(1000),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_org ON audit_logs(organization_id);
CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_created ON audit_logs(created_at);

-- Grant purchase-request approval to the roles that appear in approval tiers.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p
   ON p.code IN ('PURCHASE_REQUEST_APPROVE','PURCHASE_REQUEST_REJECT')
 WHERE r.code IN ('ORG_ADMIN','PROCUREMENT_OFFICER','FINANCE_OFFICER');
