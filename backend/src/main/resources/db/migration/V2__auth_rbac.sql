-- ============================================================================
-- Phase 2: Identity & Access Management (users, roles, permissions, RBAC)
-- Roles, permissions and their mappings are reference data seeded here.
-- Demo USER accounts are created at runtime by UserSeeder (BCrypt hashing).
-- ============================================================================

CREATE TABLE roles (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(50)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE permissions (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(64)  NOT NULL UNIQUE,
    name        VARCHAR(150) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    version     BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE users (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email                  VARCHAR(255) NOT NULL UNIQUE,
    password_hash          VARCHAR(255) NOT NULL,
    first_name             VARCHAR(100),
    last_name              VARCHAR(100),
    status                 VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    locale                 VARCHAR(10)  NOT NULL DEFAULT 'en',
    timezone               VARCHAR(50)  NOT NULL DEFAULT 'Asia/Kolkata',
    failed_login_attempts  INT          NOT NULL DEFAULT 0,
    locked_until           TIMESTAMPTZ,
    last_login_at          TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    version                BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE','INVITED','LOCKED','DISABLED'))
);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked     BOOLEAN NOT NULL DEFAULT FALSE,
    replaced_by UUID,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_users_status ON users(status);

-- ---- Seed roles (PRD 7) ----
INSERT INTO roles (code, name, description) VALUES
 ('PLATFORM_ADMIN',      'Platform Admin',      'Platform-wide administration'),
 ('ORG_ADMIN',           'Organization Admin',  'Manage organization users, departments and settings'),
 ('PROCUREMENT_OFFICER', 'Procurement Officer', 'Create RFQs, compare vendors, create POs'),
 ('APPROVER',            'Approver / Manager',  'Approve or reject purchase requests and POs'),
 ('BUYER',               'Buyer / Employee',    'Create purchase requests and place approved orders'),
 ('VENDOR_ADMIN',        'Vendor Admin',        'Manage vendor profile, catalog and team'),
 ('VENDOR_SALES',        'Vendor Sales',        'Respond to RFQs and manage quotations'),
 ('FINANCE_OFFICER',     'Finance Officer',     'Invoices, payments, reconciliation and settlements'),
 ('WAREHOUSE_OFFICER',   'Warehouse Officer',   'Goods receipt and inventory operations'),
 ('LOGISTICS_OFFICER',   'Logistics Officer',   'Shipment and delivery tracking'),
 ('SUPPORT_AGENT',       'Support Agent',       'Customer/vendor support and issue handling'),
 ('AUDITOR',             'Read-only Auditor',   'Review logs, reports and transactions');

-- ---- Seed permissions (PRD 7.1) ----
INSERT INTO permissions (code, name) VALUES
 ('ORG_VIEW','View organization'), ('ORG_UPDATE','Update organization'),
 ('USER_VIEW','View users'), ('USER_CREATE','Create users'), ('USER_UPDATE','Update users'), ('USER_DISABLE','Disable users'),
 ('PRODUCT_VIEW','View products'), ('PRODUCT_CREATE','Create products'), ('PRODUCT_UPDATE','Update products'), ('PRODUCT_APPROVE','Approve products'),
 ('RFQ_CREATE','Create RFQ'), ('RFQ_PUBLISH','Publish RFQ'), ('RFQ_RESPOND','Respond to RFQ'), ('RFQ_COMPARE','Compare quotations'),
 ('PURCHASE_REQUEST_CREATE','Create purchase request'), ('PURCHASE_REQUEST_APPROVE','Approve purchase request'), ('PURCHASE_REQUEST_REJECT','Reject purchase request'),
 ('PO_VIEW','View purchase order'), ('PO_CREATE','Create purchase order'), ('PO_APPROVE','Approve purchase order'), ('PO_CANCEL','Cancel purchase order'),
 ('PAYMENT_CREATE','Create payment'), ('PAYMENT_VERIFY','Verify payment'), ('REFUND_CREATE','Create refund'), ('REFUND_APPROVE','Approve refund'),
 ('INVOICE_CREATE','Create invoice'), ('INVOICE_VERIFY','Verify invoice'), ('RECONCILIATION_RUN','Run reconciliation'),
 ('INVENTORY_VIEW','View inventory'), ('GOODS_RECEIVE','Receive goods'), ('STOCK_ADJUST','Adjust stock'),
 ('SHIPMENT_VIEW','View shipment'), ('SHIPMENT_CREATE','Create shipment'), ('SHIPMENT_UPDATE','Update shipment'),
 ('AI_USE','Use AI features'), ('AI_REVIEW','Review AI output'), ('AI_CONFIGURE','Configure AI'),
 ('REPORT_VIEW','View reports'), ('REPORT_EXPORT','Export reports'), ('AUDIT_VIEW','View audit logs');

-- ---- Role -> permission mappings ----
-- Platform Admin: everything.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'PLATFORM_ADMIN';

-- Org Admin: org + users + broad view.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('ORG_VIEW','ORG_UPDATE','USER_VIEW','USER_CREATE','USER_UPDATE','USER_DISABLE',
  'PRODUCT_VIEW','PO_VIEW','REPORT_VIEW','REPORT_EXPORT','AUDIT_VIEW','AI_USE')
 WHERE r.code = 'ORG_ADMIN';

-- Procurement Officer.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('ORG_VIEW','PRODUCT_VIEW','RFQ_CREATE','RFQ_PUBLISH','RFQ_COMPARE',
  'PO_VIEW','PO_CREATE','PURCHASE_REQUEST_CREATE','REPORT_VIEW','AI_USE')
 WHERE r.code = 'PROCUREMENT_OFFICER';

-- Approver / Manager.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('ORG_VIEW','PRODUCT_VIEW','PO_VIEW','PO_APPROVE',
  'PURCHASE_REQUEST_APPROVE','PURCHASE_REQUEST_REJECT','REPORT_VIEW','AI_USE')
 WHERE r.code = 'APPROVER';

-- Buyer / Employee.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('PRODUCT_VIEW','PURCHASE_REQUEST_CREATE','PO_VIEW','AI_USE')
 WHERE r.code = 'BUYER';

-- Vendor Admin.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('PRODUCT_VIEW','PRODUCT_CREATE','PRODUCT_UPDATE','RFQ_RESPOND','PO_VIEW','INVOICE_CREATE','SHIPMENT_VIEW')
 WHERE r.code = 'VENDOR_ADMIN';

-- Vendor Sales.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('PRODUCT_VIEW','RFQ_RESPOND','PO_VIEW')
 WHERE r.code = 'VENDOR_SALES';

-- Finance Officer.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('PO_VIEW','PAYMENT_CREATE','PAYMENT_VERIFY','REFUND_CREATE','REFUND_APPROVE',
  'INVOICE_CREATE','INVOICE_VERIFY','RECONCILIATION_RUN','REPORT_VIEW','REPORT_EXPORT')
 WHERE r.code = 'FINANCE_OFFICER';

-- Warehouse Officer.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('INVENTORY_VIEW','GOODS_RECEIVE','STOCK_ADJUST','PO_VIEW','SHIPMENT_VIEW')
 WHERE r.code = 'WAREHOUSE_OFFICER';

-- Logistics Officer.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('SHIPMENT_VIEW','SHIPMENT_CREATE','SHIPMENT_UPDATE','PO_VIEW')
 WHERE r.code = 'LOGISTICS_OFFICER';

-- Support Agent.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('ORG_VIEW','PRODUCT_VIEW','PO_VIEW','SHIPMENT_VIEW')
 WHERE r.code = 'SUPPORT_AGENT';

-- Read-only Auditor.
INSERT INTO role_permissions (role_id, permission_id)
 SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN
 ('ORG_VIEW','PRODUCT_VIEW','PO_VIEW','INVENTORY_VIEW','SHIPMENT_VIEW','REPORT_VIEW','AUDIT_VIEW')
 WHERE r.code = 'AUDITOR';
