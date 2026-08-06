# PaySphere AI — AI-Powered B2B Commerce & Procurement Platform

A multi-tenant B2B commerce, procurement, payments, inventory, logistics, finance and AI
platform built to enterprise standards — RFQs, quotation comparison, purchase approvals,
purchase orders, test-mode payments with webhooks/idempotency/refunds, 3-way invoice
matching, inventory, shipments, English/Hindi i18n, dashboards and AI assistance.

> **Portfolio / demo project.** Payments run in **test/sandbox mode only** — no real money,
> no real card data. All data is **synthetic**.

---

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | Angular 21 (standalone + Signals), TypeScript, Tailwind CSS, PrimeNG, Lucide, Chart.js |
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA/Hibernate, Bean Validation |
| Database | PostgreSQL 16 + Flyway |
| Cache | Redis 7 |
| Search | PostgreSQL Full-Text Search (abstracted) |
| Payments | Razorpay Test Mode / MockPaymentProvider |
| AI | Gemini / Ollama / RuleBasedFallback (behind `AIProvider`) |
| Email | Resend / Console |
| Infra | Docker Compose, GitHub Actions; zero-cost deploy via Render + Supabase + Upstash |

## Repository layout

```
paysphere-ai/
├── frontend/      Angular 21 app
├── backend/       Spring Boot app (com.payflow.*), Maven Wrapper
├── infra/         docker-compose.yml (postgres, redis, mailhog, +apps)
├── seed-data/     synthetic CSV / JSON datasets (later phases)
├── database/seed/ regenerable seed scripts (later phases)
├── docs/          ARCHITECTURE, DATABASE, API, AI, PAYMENTS, SECURITY, DEPLOYMENT, CONTRIBUTING
└── .github/workflows/  CI
```

## Prerequisites

- **Docker Desktop** (for PostgreSQL + Redis + MailHog)
- **Node 22 LTS** (Angular 21)
- **JDK 21+** (Maven is provided via the wrapper — no separate install)

## Quick start (local)

```bash
# 1. Clone
git clone https://github.com/riyagupta0/paysphere-ai.git
cd paysphere-ai

# 2. Environment
cp .env.example .env        # adjust if needed; defaults work locally

# 3. Start infrastructure (Postgres, Redis, MailHog)
docker compose -f infra/docker-compose.yml up -d

# 4. Backend  ->  http://localhost:8080
cd backend
./mvnw spring-boot:run       # Windows: mvnw.cmd spring-boot:run

# 5. Frontend ->  http://localhost:4200
cd ../frontend
npm install
npm start
```

### Verify

- Backend health:  `http://localhost:8080/actuator/health` → `{"status":"UP"}`
- Ping:            `http://localhost:8080/api/v1/ping`
- Swagger UI:      `http://localhost:8080/swagger-ui.html`
- Frontend:        `http://localhost:4200` (toggle English/हिन्दी; backend status shows **Online**)
- MailHog UI:      `http://localhost:8025`

### Full stack in Docker (optional)

```bash
docker compose -f infra/docker-compose.yml --profile apps up -d --build
# frontend -> http://localhost:4200   backend -> http://localhost:8080
```

## Demo accounts

Seeded automatically on first run (dev-only credentials). **All share the password `Password123!`.**

| Email | Role |
|---|---|
| admin@demo.com | Platform Admin |
| orgadmin@demo.com | Organization Admin |
| procurement@demo.com | Procurement Officer |
| manager@demo.com | Approver / Manager |
| employee@demo.com | Buyer / Employee |
| vendor@demo.com | Vendor Admin |
| finance@demo.com | Finance Officer |
| warehouse@demo.com | Warehouse Officer |
| logistics@demo.com | Logistics Officer |
| auditor@demo.com | Read-only Auditor |

> Development credentials only. Seeding is controlled by `app.seed.enabled` (default `true` locally).

## Testing

```bash
# Backend (Testcontainers integration tests need Docker running)
cd backend && ./mvnw verify

# Frontend
cd frontend && npx ng test --watch=false
```

## Documentation

- [Architecture](docs/ARCHITECTURE.md) · [Database](docs/DATABASE.md) · [API](docs/API.md)
- [AI](docs/AI.md) · [Payments](docs/PAYMENTS.md) · [Security](docs/SECURITY.md)
- [Deployment](docs/DEPLOYMENT.md) · [Contributing](docs/CONTRIBUTING.md)

## Build phases

Delivered incrementally. Current status:

- [x] **Phase 0** — Repository, docs, Docker, Angular + Spring Boot skeletons, CI
- [x] **Phase 1** — App foundation: backend shared kit (pagination, error hierarchy, tenant-aware base, reference API, seed extension point) + frontend enterprise shell & reusable design-system components
- [x] **Phase 2** — Auth & RBAC: users/roles/permissions, BCrypt, JWT access tokens, refresh-token rotation + revocation, account status + lockout, `@PreAuthorize` method security; Angular login + token interceptor + route/permission guards; seeded demo accounts
- [x] **Phase 3** — Multi-tenancy: organizations, departments, memberships; tenant context from the signed JWT (never client input); org registration + switching; cross-tenant isolation tests; Angular register page, org switcher, organization/departments screen
- [x] **Phase 4** — Vendors + catalog: vendor onboarding/approval/scoring, global category tree, products (price/tax/MOQ/lead-time/warranty), PostgreSQL full-text search behind an abstraction, approval state machines, synthetic seed data (vendors + products), Angular vendors + catalog screens
- [x] **Phase 5** — Purchase requests + configurable multi-step approval workflow (amount tiers → ordered approver roles), audit-log foundation, PR lifecycle state machine, reject-with-reason; Angular PR list + create + detail with approval timeline
- [x] **Phase 6** — RFQ + quotations + comparison: RFQ lifecycle (draft→publish→award), vendor invitations, versioned quotations, landed-cost comparison; Angular RFQ list + detail (invite, publish, submit quote, compare table, award)
- [x] **Phase 7** — Purchase orders: PO lifecycle state machine (draft→submitted→approved→sent→acknowledged), generate-from-awarded-quotation, server-side totals; Angular PO list + detail + RFQ→PO handoff
- [x] **Phase 8** — Payment abstraction + MockPaymentProvider: `PaymentProvider` interface, server-side amounts, payment state machine, idempotent create-order, attempts, signature-verified idempotent webhooks, full/partial refunds (never exceeds captured); Angular payments list/detail + PO→pay handoff
- [ ] Phase 9 — Razorpay Test Mode + reconciliation
- [ ] Phase 10 — Invoices + 3-way match + reconciliation
- [ ] Phase 11–13 — Inventory, logistics, notifications/chat
- [ ] Phase 14–18 — AI provider + features
- [ ] Phase 19–25 — i18n, dashboards/reports, hardening, tests, CI/CD, deploy, portfolio

## Known limitations

- Free-tier hosting (Render) sleeps on inactivity → cold starts on the public demo.
- Supabase free Postgres is ~500 MB → seed data is kept small.
- AI uses local Ollama or Gemini free tier; a deterministic fallback runs when neither is available.

## License

[MIT](LICENSE)
