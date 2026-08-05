# Architecture

PaySphere AI is a **modular monolith**: a single Spring Boot application packaged by
business feature, serving a versioned REST API to a lazy-loaded Angular SPA. PostgreSQL is
the single system of record; Redis supports caching, idempotency and rate limiting. External
concerns (payments, email, AI, storage) sit behind provider interfaces, each with a local
zero-cost fallback so the whole system runs offline via Docker Compose.

Distributed infrastructure (Kafka, Elasticsearch, Kubernetes, a Python ML service) is
explicitly **out of scope for the MVP** and added only as optional later extensions.

## System context

```mermaid
flowchart LR
    U[Browser] --> FE[Angular 21 SPA<br/>Tailwind + PrimeNG + i18n]
    FE -->|/api/v1 + JWT| BE[Spring Boot 3.5 Modular Monolith]
    BE --> PG[(PostgreSQL<br/>system of record)]
    BE --> RD[(Redis<br/>cache / idempotency / rate-limit)]
    BE --> PAY[PaymentProvider<br/>Razorpay Test / Mock]
    BE --> AI[AIProvider<br/>Gemini / Ollama / RuleBased]
    BE --> MAIL[EmailProvider<br/>Resend / Console]
    BE --> ST[StorageProvider<br/>Supabase / Local]
    PAY -. webhook .-> BE
```

## Backend package structure (feature-first)

```
com.payflow
├── common        error envelope, correlation id, base entity, security, config
├── auth          login, JWT, refresh rotation
├── iam           users, roles, permissions
├── organization  orgs, members, departments, tenant context
├── vendor        onboarding, scoring
├── catalog       categories, products, media, search
├── rfq           RFQs, invitations, quotations, comparison
├── procurement   purchase requests, approval workflow
├── order         purchase orders + lifecycle
├── payment       providers, attempts, webhooks, idempotency, refunds
├── finance       invoices, 3-way match, reconciliation
├── inventory     warehouses, stock movements, goods receipt
├── logistics     shipments, tracking
├── notification  events, email abstraction
├── chat          buyer/vendor conversations
├── ai            provider orchestration + features
├── reporting     dashboards, PDF/XLSX exports
└── audit         immutable audit log
```

The Angular app mirrors these as lazy-loaded features under `src/app/features/*`, with
`core/` (interceptors, guards, auth/permission state, i18n) and `shared/` (reusable
KpiCard, DataTable, FilterPanel, StatusBadge, ChartCard, Empty/Loading states).

## Cross-cutting invariants (enforced backend-side, negative-tested)

- **Tenant context** is derived from the authenticated principal, never from a client value.
- **Money math** is authoritative on the server; the frontend never sets payable amounts.
- **State machines** gate every financial / inventory / approval transition.
- **Idempotency** keys protect financial writes; webhooks dedup by provider event id.
- **Audit**: every privileged mutation records actor/action/entity/before/after.

## Authentication flow (Phase 2)

```mermaid
sequenceDiagram
    participant A as Angular
    participant B as Backend
    A->>B: POST /auth/login (credentials)
    B-->>A: access token (short) + refresh token (rotating)
    A->>B: API call + Bearer access token
    B-->>A: 401 when expired
    A->>B: POST /auth/refresh (refresh token)
    B-->>A: new access + rotated refresh (old revoked)
```

## Phase status

Phase 0 (this milestone) delivers the runnable skeleton: repo, docs, Docker infra, Angular +
Spring Boot apps that build and pass a smoke test, and CI. Business capabilities land in
subsequent phases (see the README checklist).
