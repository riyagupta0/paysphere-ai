-- ============================================================================
-- Phase 7: Purchase orders (tenant-owned), optionally generated from an awarded RFQ.
-- ============================================================================

CREATE TABLE purchase_orders (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vendor_id       UUID NOT NULL REFERENCES vendors(id),
    po_number       VARCHAR(40) NOT NULL,
    rfq_id          UUID REFERENCES rfqs(id) ON DELETE SET NULL,
    quotation_id    UUID REFERENCES quotations(id) ON DELETE SET NULL,
    status          VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
    subtotal        NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax             NUMERIC(19,4) NOT NULL DEFAULT 0,
    shipping        NUMERIC(19,4) NOT NULL DEFAULT 0,
    total           NUMERIC(19,4) NOT NULL DEFAULT 0,
    currency        VARCHAR(3) NOT NULL DEFAULT 'INR',
    notes           TEXT,
    created_by      UUID REFERENCES users(id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_po_status CHECK (status IN
        ('DRAFT','SUBMITTED','APPROVED','SENT','ACKNOWLEDGED','PARTIALLY_RECEIVED','COMPLETED','CANCELLED','REJECTED')),
    CONSTRAINT uq_po_org_number UNIQUE (organization_id, po_number)
);
CREATE INDEX idx_po_org ON purchase_orders(organization_id);
CREATE INDEX idx_po_status ON purchase_orders(status);
CREATE INDEX idx_po_vendor ON purchase_orders(vendor_id);

CREATE TABLE purchase_order_items (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    po_id       UUID NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    product_id  UUID REFERENCES products(id) ON DELETE SET NULL,
    description VARCHAR(300) NOT NULL,
    quantity    INT NOT NULL DEFAULT 1,
    received_qty INT NOT NULL DEFAULT 0,
    unit_price  NUMERIC(19,4) NOT NULL DEFAULT 0,
    tax_rate    NUMERIC(5,2) NOT NULL DEFAULT 0,
    line_total  NUMERIC(19,4) NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_po_items_po ON purchase_order_items(po_id);

-- Extend PO permissions: procurement + org admin can cancel; org admin can approve.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'PO_CANCEL'
 WHERE r.code IN ('PROCUREMENT_OFFICER','ORG_ADMIN');

INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'PO_APPROVE'
 WHERE r.code = 'ORG_ADMIN';
