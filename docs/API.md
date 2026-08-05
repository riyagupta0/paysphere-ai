# API

- All endpoints under **`/api/v1`**, REST, JSON.
- **DTOs only** — JPA entities are never exposed.
- **Bean Validation** on inputs; list endpoints support pagination, sorting, filtering.
- Every request carries a correlation id (`X-Request-Id`, echoed on the response).
- Financial writes require an **`Idempotency-Key`** header.
- Documented via **OpenAPI** — Swagger UI at `/swagger-ui.html`, spec at `/v3/api-docs`.
- Never returns password hashes, payment secrets or gateway keys.

## Error envelope

```json
{
  "timestamp": "2026-08-05T12:30:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "errors": [{ "field": "quantity", "code": "MIN_VALUE" }],
  "traceId": "8b4f..."
}
```

`code` is a stable, language-neutral identifier the Angular i18n layer maps to a localized
message. Stack traces are never returned.

## Endpoint surface (by phase)

| Domain | Method | Endpoint |
|---|---|---|
| Health (P0) | GET | `/api/v1/ping` |
| Auth | POST | `/api/v1/auth/login` · `/auth/refresh` · `/auth/logout` |
| Users / Orgs | GET | `/api/v1/users` · `/organizations/current` |
| Products | GET/POST | `/api/v1/products` |
| Vendors | GET/POST | `/api/v1/vendors` |
| RFQ | POST/GET | `/api/v1/rfqs` · `/rfqs/{id}` · `/rfqs/{id}/publish` · `/rfqs/{id}/quotations` · `/rfqs/{id}/compare` |
| Purchase Requests | POST | `/api/v1/purchase-requests` · `/{id}/approve` · `/{id}/reject` |
| Purchase Orders | POST/GET | `/api/v1/purchase-orders` · `/{id}` |
| Payments | POST | `/api/v1/payments/create-order` · `/payments/verify` · `/payments/{id}/refund` |
| Webhooks | POST | `/api/v1/webhooks/payments` |
| Invoices | POST | `/api/v1/invoices` · `/invoices/{id}/match` |
| Inventory | GET/POST | `/api/v1/inventory` · `/goods-receipts` |
| Shipments | POST | `/api/v1/shipments` |
| Reports | GET | `/api/v1/reports/procurement` |
| AI | POST | `/api/v1/ai/vendor-recommendation` · `/ai/procurement-assistant` · `/ai/invoice-extract` · `/ai/anomaly-detection` |
| Notifications | GET | `/api/v1/notifications` |
| Audit | GET | `/api/v1/audit-logs` |

Only `/api/v1/ping` exists in Phase 0; the rest arrive with their owning phases.
