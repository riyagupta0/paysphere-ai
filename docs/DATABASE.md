# Database Design

- **PostgreSQL 16**, migrations via **Flyway** (`backend/src/main/resources/db/migration`).
- **UUID** primary keys (`gen_random_uuid()` via `pgcrypto`).
- **NUMERIC/DECIMAL** for money — never float/double — with an explicit `currency` column.
- Timestamps in **UTC** (`timestamptz`).
- `organization_id` on every tenant-owned table for isolation.
- `@Version` optimistic locking on highly-edited entities (quotations, inventory, PO, payments).
- Unique constraints on tenant-scoped business keys; indexes on `organization_id`, `status`,
  `created_at`, `vendor_id`, PO/invoice numbers, payment status and FTS columns.

## Entity overview

```mermaid
erDiagram
    ORGANIZATIONS ||--o{ ORGANIZATION_MEMBERS : has
    ORGANIZATIONS ||--o{ DEPARTMENTS : has
    ORGANIZATIONS ||--o{ VENDORS : registers
    USERS ||--o{ ORGANIZATION_MEMBERS : joins
    USERS ||--o{ USER_ROLES : granted
    ROLES ||--o{ ROLE_PERMISSIONS : maps
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : maps
    VENDORS ||--o{ PRODUCTS : lists
    CATEGORIES ||--o{ PRODUCTS : classifies
    RFQS ||--o{ RFQ_ITEMS : contains
    RFQS ||--o{ RFQ_VENDORS : invites
    RFQS ||--o{ QUOTATIONS : receives
    QUOTATIONS ||--o{ QUOTATION_ITEMS : contains
    PURCHASE_REQUESTS ||--o{ APPROVAL_STEPS : routes
    PURCHASE_ORDERS ||--o{ PURCHASE_ORDER_ITEMS : contains
    PURCHASE_ORDERS ||--o{ PAYMENTS : billed
    PAYMENTS ||--o{ PAYMENT_ATTEMPTS : records
    PAYMENTS ||--o{ REFUNDS : refunded
    PURCHASE_ORDERS ||--o{ GOODS_RECEIPTS : fulfilled
    PURCHASE_ORDERS ||--o{ INVOICES : billed
    INVOICES ||--o{ INVOICE_MATCH_RESULTS : matched
    WAREHOUSES ||--o{ INVENTORY_ITEMS : stocks
    WAREHOUSES ||--o{ STOCK_MOVEMENTS : logs
    PURCHASE_ORDERS ||--o{ SHIPMENTS : ships
    SHIPMENTS ||--o{ SHIPMENT_EVENTS : tracks
```

Core aggregates (full field lists per PRD §13): `users, roles, permissions, user_roles,
role_permissions, organizations, organization_members, departments, vendors, vendor_users,
categories, products, product_translations, warehouses, inventory_items, stock_movements,
rfqs, rfq_items, rfq_vendors, quotations, quotation_items, purchase_requests, approval_steps,
purchase_orders, purchase_order_items, payments, payment_attempts, payment_webhook_events,
refunds, invoices, invoice_match_results, goods_receipts, goods_receipt_items, shipments,
shipment_events, notifications, chat_conversations, chat_messages, audit_logs, ai_interactions`.

## State machines

```
Purchase Order : DRAFT → SUBMITTED → APPROVED → SENT → ACKNOWLEDGED → PARTIALLY_RECEIVED → COMPLETED
                 DRAFT/SUBMITTED → CANCELLED ; SENT → REJECTED
Payment        : CREATED → PENDING → AUTHORIZED → CAPTURED → SETTLED
                 PENDING → FAILED ; CAPTURED → PARTIALLY_REFUNDED → REFUNDED
Invoice        : UPLOADED → EXTRACTED → UNDER_REVIEW → MATCHED → APPROVED → PAID
                 UNDER_REVIEW → REJECTED ; MATCHED → EXCEPTION
Shipment       : CREATED → PICKED_UP → IN_TRANSIT → OUT_FOR_DELIVERY → DELIVERED
                 IN_TRANSIT → FAILED → RETURNED
```

## Phase 0 baseline

`V1__baseline.sql` enables `pgcrypto` + `pg_trgm` and creates a `platform_metadata` anchor
row. Business tables arrive with their owning phases (IAM/RBAC in Phase 2, etc.).
