-- ============================================================================
-- Phase 6: RFQs, vendor invitations, quotations (versioned) and comparison.
-- All tenant-owned (organization_id). Quotations belong to an RFQ + vendor.
-- ============================================================================

CREATE TABLE rfqs (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id   UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    rfq_number        VARCHAR(40) NOT NULL,
    title             VARCHAR(200) NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    delivery_location VARCHAR(200),
    notes             TEXT,
    due_at            TIMESTAMPTZ,
    created_by        UUID REFERENCES users(id),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    version           BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_rfq_status CHECK (status IN ('DRAFT','PUBLISHED','CLOSED','AWARDED','CANCELLED')),
    CONSTRAINT uq_rfq_org_number UNIQUE (organization_id, rfq_number)
);
CREATE INDEX idx_rfqs_org ON rfqs(organization_id);
CREATE INDEX idx_rfqs_status ON rfqs(status);

CREATE TABLE rfq_items (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rfq_id       UUID NOT NULL REFERENCES rfqs(id) ON DELETE CASCADE,
    product_id   UUID REFERENCES products(id) ON DELETE SET NULL,
    description  VARCHAR(300) NOT NULL,
    quantity     INT NOT NULL DEFAULT 1,
    target_price NUMERIC(19,4),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_rfq_items_rfq ON rfq_items(rfq_id);

CREATE TABLE rfq_vendors (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rfq_id     UUID NOT NULL REFERENCES rfqs(id) ON DELETE CASCADE,
    vendor_id  UUID NOT NULL REFERENCES vendors(id) ON DELETE CASCADE,
    status     VARCHAR(20) NOT NULL DEFAULT 'INVITED',
    invited_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_rfq_vendor_status CHECK (status IN ('INVITED','RESPONDED','DECLINED')),
    CONSTRAINT uq_rfq_vendor UNIQUE (rfq_id, vendor_id)
);
CREATE INDEX idx_rfq_vendors_rfq ON rfq_vendors(rfq_id);

CREATE TABLE quotations (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    rfq_id          UUID NOT NULL REFERENCES rfqs(id) ON DELETE CASCADE,
    vendor_id       UUID NOT NULL REFERENCES vendors(id) ON DELETE CASCADE,
    version         INT NOT NULL DEFAULT 1,
    status          VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    subtotal        NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax             NUMERIC(19,4) NOT NULL DEFAULT 0,
    shipping        NUMERIC(19,4) NOT NULL DEFAULT 0,
    total           NUMERIC(19,4) NOT NULL DEFAULT 0,
    currency        VARCHAR(3) NOT NULL DEFAULT 'INR',
    valid_until     TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    opt_version     BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_quotation_status CHECK (status IN ('SUBMITTED','ACCEPTED','REJECTED','SUPERSEDED'))
);
CREATE INDEX idx_quotations_rfq ON quotations(rfq_id);
CREATE INDEX idx_quotations_vendor ON quotations(vendor_id);

CREATE TABLE quotation_items (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_id UUID NOT NULL REFERENCES quotations(id) ON DELETE CASCADE,
    rfq_item_id  UUID NOT NULL REFERENCES rfq_items(id) ON DELETE CASCADE,
    unit_price   NUMERIC(19,4) NOT NULL DEFAULT 0,
    discount     NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax_rate     NUMERIC(5,2) NOT NULL DEFAULT 0,
    lead_days    INT NOT NULL DEFAULT 0,
    line_total   NUMERIC(19,4) NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_quotation_items_q ON quotation_items(quotation_id);
