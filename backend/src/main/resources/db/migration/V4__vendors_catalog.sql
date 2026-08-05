-- ============================================================================
-- Phase 4: Vendors & Catalog.
-- Vendors and products are tenant-owned (organization_id). Categories are global
-- platform reference data. Product search uses a generated tsvector + GIN index.
-- ============================================================================

CREATE TABLE vendors (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id       UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    legal_name            VARCHAR(200) NOT NULL,
    display_name          VARCHAR(150) NOT NULL,
    tax_id                VARCHAR(30),
    email                 VARCHAR(255),
    phone                 VARCHAR(30),
    city                  VARCHAR(100),
    status                VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    rating                NUMERIC(2,1) NOT NULL DEFAULT 0,
    on_time_delivery_rate NUMERIC(5,2) NOT NULL DEFAULT 0,
    quality_score         NUMERIC(5,2) NOT NULL DEFAULT 0,
    response_time_hours   INT NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    version               BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_vendor_status CHECK (status IN ('PENDING','APPROVED','REJECTED','SUSPENDED')),
    CONSTRAINT uq_vendor_org_legal UNIQUE (organization_id, legal_name)
);
CREATE INDEX idx_vendors_org ON vendors(organization_id);
CREATE INDEX idx_vendors_status ON vendors(status);

CREATE TABLE categories (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parent_id   UUID REFERENCES categories(id) ON DELETE SET NULL,
    code        VARCHAR(60) NOT NULL UNIQUE,
    name        VARCHAR(120) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    version     BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_category_status CHECK (status IN ('ACTIVE','INACTIVE'))
);
CREATE INDEX idx_categories_parent ON categories(parent_id);

CREATE TABLE products (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id   UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vendor_id         UUID NOT NULL REFERENCES vendors(id) ON DELETE CASCADE,
    category_id       UUID REFERENCES categories(id) ON DELETE SET NULL,
    sku               VARCHAR(60) NOT NULL,
    name              VARCHAR(200) NOT NULL,
    description       TEXT,
    price             NUMERIC(19,4) NOT NULL DEFAULT 0,
    currency          VARCHAR(3) NOT NULL DEFAULT 'INR',
    tax_rate          NUMERIC(5,2) NOT NULL DEFAULT 0,
    moq               INT NOT NULL DEFAULT 1,
    lead_time_days    INT NOT NULL DEFAULT 7,
    warranty_months   INT NOT NULL DEFAULT 0,
    primary_image_url VARCHAR(500),
    status            VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    version           BIGINT NOT NULL DEFAULT 0,
    search_vector     tsvector GENERATED ALWAYS AS (
                          to_tsvector('english', coalesce(name, '') || ' ' || coalesce(description, ''))
                      ) STORED,
    CONSTRAINT chk_product_status CHECK (status IN ('DRAFT','PENDING_APPROVAL','APPROVED','REJECTED')),
    CONSTRAINT uq_product_org_sku UNIQUE (organization_id, sku)
);
CREATE INDEX idx_products_org ON products(organization_id);
CREATE INDEX idx_products_status ON products(status);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_products_vendor ON products(vendor_id);
CREATE INDEX idx_products_search ON products USING GIN (search_vector);

-- ---- New permissions for vendor management ----
INSERT INTO permissions (code, name) VALUES
 ('VENDOR_VIEW','View vendors'),
 ('VENDOR_CREATE','Onboard vendors'),
 ('VENDOR_UPDATE','Update vendors'),
 ('VENDOR_APPROVE','Approve vendors');

-- VENDOR_VIEW: broad read access.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'VENDOR_VIEW'
 WHERE r.code IN ('PLATFORM_ADMIN','ORG_ADMIN','PROCUREMENT_OFFICER','APPROVER','BUYER','FINANCE_OFFICER','AUDITOR');

-- VENDOR_CREATE / VENDOR_UPDATE: org admin + procurement.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('VENDOR_CREATE','VENDOR_UPDATE')
 WHERE r.code IN ('PLATFORM_ADMIN','ORG_ADMIN','PROCUREMENT_OFFICER');

-- VENDOR_APPROVE: org admin + platform admin.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'VENDOR_APPROVE'
 WHERE r.code IN ('PLATFORM_ADMIN','ORG_ADMIN');

-- Catalog management for procurement/org admin (vendors self-create; buyer org approves).
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('PRODUCT_CREATE','PRODUCT_UPDATE','PRODUCT_APPROVE')
 WHERE r.code IN ('ORG_ADMIN','PROCUREMENT_OFFICER');
