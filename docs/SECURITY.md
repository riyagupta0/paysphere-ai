# Security

The backend is the **only** security boundary. The Angular UI may hide controls, but every
protected action is enforced server-side.

## Authentication

- Password hashing with **Argon2id / BCrypt**; hashes never logged or returned.
- **JWT** short-lived access tokens + **rotating, revocable** refresh tokens.
- Account states: `ACTIVE, INVITED, LOCKED, DISABLED`; optional lockout after repeated failures.
- Angular uses an HTTP interceptor + route guards for UX only.

## Authorization (permission-based RBAC)

Roles map to fine-grained **permissions**; endpoints check permissions, not role names:

```
ORG_VIEW ORG_UPDATE USER_CREATE USER_UPDATE USER_DISABLE
PRODUCT_CREATE PRODUCT_UPDATE PRODUCT_APPROVE PRODUCT_VIEW
RFQ_CREATE RFQ_PUBLISH RFQ_RESPOND RFQ_COMPARE
PURCHASE_REQUEST_CREATE PURCHASE_REQUEST_APPROVE PURCHASE_REQUEST_REJECT
PO_CREATE PO_APPROVE PO_CANCEL PO_VIEW
PAYMENT_CREATE PAYMENT_VERIFY REFUND_CREATE REFUND_APPROVE
INVOICE_CREATE INVOICE_VERIFY RECONCILIATION_RUN
INVENTORY_VIEW GOODS_RECEIVE STOCK_ADJUST
SHIPMENT_CREATE SHIPMENT_UPDATE SHIPMENT_VIEW
AI_USE AI_REVIEW AI_CONFIGURE
REPORT_VIEW REPORT_EXPORT AUDIT_VIEW
```

Roles: Platform Admin, Organization Admin, Procurement Officer, Approver/Manager,
Buyer/Employee, Vendor Admin, Vendor Sales, Finance Officer, Warehouse Officer,
Logistics Officer, Support Agent, Read-only Auditor.

## Multi-tenancy

Tenant context is derived from the authenticated identity + verified org membership — a
client-supplied `organizationId` is ignored. All repository queries are tenant-scoped, and
negative tests assert Tenant A cannot read/update/delete/access Tenant B's payments,
invoices, inventory or AI data.

## Checklist (PRD §23)

- [x] Stateless API, CSRF disabled, security headers (baseline in Phase 0 `SecurityConfig`)
- [ ] Argon2id/BCrypt hashing · JWT secret from env · refresh rotation (Phase 2)
- [ ] Authorization at service/repository boundaries + tenant isolation tests
- [ ] Input validation + output encoding
- [ ] File upload MIME/extension/size validation, safe filenames, no path traversal
- [ ] Rate limiting on login/payment/AI/search (Redis)
- [ ] Webhook signature verification + idempotency
- [ ] No raw card data; audit all privileged operations
- [ ] No stack traces to clients (done — `GlobalExceptionHandler`)
- [ ] Dependency + secret scanning in CI

> Phase 0 ships an intentionally permissive `SecurityConfig` (labeled in code) so the
> skeleton runs; it is **replaced** by real JWT + RBAC enforcement in Phase 2.
