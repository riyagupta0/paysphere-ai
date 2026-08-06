-- ============================================================================
-- Phase 8: Payments (provider-abstracted), attempts, refunds, webhook dedup.
-- Amounts are authoritative server-side; idempotency + webhook uniqueness prevent
-- duplicate financial records. No card/credential data is ever stored.
-- ============================================================================

CREATE TABLE payments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    po_id               UUID REFERENCES purchase_orders(id) ON DELETE SET NULL,
    provider            VARCHAR(30) NOT NULL,
    provider_order_id   VARCHAR(120),
    provider_payment_id VARCHAR(120),
    status              VARCHAR(24) NOT NULL DEFAULT 'CREATED',
    amount              NUMERIC(19,4) NOT NULL,
    refunded_amount     NUMERIC(19,4) NOT NULL DEFAULT 0,
    currency            VARCHAR(3) NOT NULL DEFAULT 'INR',
    idempotency_key     VARCHAR(80) NOT NULL,
    failure_code        VARCHAR(60),
    created_by          UUID REFERENCES users(id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_payment_status CHECK (status IN
        ('CREATED','PENDING','AUTHORIZED','CAPTURED','SETTLED','FAILED','PARTIALLY_REFUNDED','REFUNDED')),
    CONSTRAINT uq_payment_idempotency UNIQUE (idempotency_key)
);
CREATE INDEX idx_payments_org ON payments(organization_id);
CREATE INDEX idx_payments_status ON payments(status);
CREATE INDEX idx_payments_po ON payments(po_id);

CREATE TABLE payment_attempts (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID NOT NULL REFERENCES payments(id) ON DELETE CASCADE,
    attempt_no          INT NOT NULL,
    status              VARCHAR(24) NOT NULL,
    provider_payment_id VARCHAR(120),
    failure_code        VARCHAR(60),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_payment_attempts_payment ON payment_attempts(payment_id);

CREATE TABLE refunds (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id         UUID NOT NULL REFERENCES payments(id) ON DELETE CASCADE,
    amount             NUMERIC(19,4) NOT NULL,
    status             VARCHAR(20) NOT NULL DEFAULT 'PROCESSED',
    provider_refund_id VARCHAR(120),
    reason             VARCHAR(500),
    created_by         UUID REFERENCES users(id),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_refund_status CHECK (status IN ('PENDING','PROCESSED','FAILED'))
);
CREATE INDEX idx_refunds_payment ON refunds(payment_id);

CREATE TABLE payment_webhook_events (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider          VARCHAR(30) NOT NULL,
    provider_event_id VARCHAR(120) NOT NULL,
    event_type        VARCHAR(60),
    signature_valid   BOOLEAN NOT NULL DEFAULT FALSE,
    processed         BOOLEAN NOT NULL DEFAULT FALSE,
    payload_hash      VARCHAR(128),
    received_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_webhook_event UNIQUE (provider, provider_event_id)
);

-- Convenience grants so org admins can also operate payments in the demo.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p
   ON p.code IN ('PAYMENT_CREATE','PAYMENT_VERIFY','REFUND_CREATE','REFUND_APPROVE')
 WHERE r.code = 'ORG_ADMIN';
