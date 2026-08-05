# Deployment

## Local (Docker Compose)

```bash
# infra only (recommended for development)
docker compose -f infra/docker-compose.yml up -d      # postgres, redis, mailhog

# full stack incl. app containers
docker compose -f infra/docker-compose.yml --profile apps up -d --build
```

Compose profiles map to the PRD local profiles:
`minimal` (Angular + Spring Boot + Postgres) · `full` (+ Redis + MailHog) ·
`ai-local` (+ Ollama) · `ai-python` (+ FastAPI) · `demo-cloud`.

## Zero-cost portfolio topology

```mermaid
flowchart TD
    GH[GitHub] --> GA[GitHub Actions]
    GA --> RS[Render Static Site<br/>Angular]
    GA --> RW[Render Web Service<br/>Spring Boot + Docker]
    RW --> SB[(Supabase PostgreSQL)]
    RW --> STG[Supabase Storage]
    RW --> UP[(Upstash Redis)]
    RW --> RE[Resend Email]
    RW --> RZ[Razorpay Test API]
    RW --> GM[Gemini Free API - optional]
```

| Need | Free option | Note |
|---|---|---|
| Frontend | Render Static Site | or Vercel Hobby |
| Backend | Render Web Service | sleeps on inactivity → cold start |
| Postgres | Supabase Free | ~500 MB → keep seed data small |
| Redis | Upstash Free | 256 MB / 500K cmd/mo |
| Storage | Supabase Storage | 1 GB, 50 MB/file |
| Email | Resend Free | 3,000/mo, 100/day |
| Payments | Razorpay Test Mode | sandbox only |
| AI | Ollama local / Gemini free | fallback if quota gone |

Every dependency has a **local fallback**, so the app always runs entirely via Docker
Compose even if a cloud provider changes terms.

## Environment variables

See [`.env.example`](../.env.example). Secrets come from deployment env vars / GitHub Secrets —
never source control. `.env` is gitignored.

## CI/CD

`.github/workflows/ci.yml` runs on PRs and pushes to `main`/`develop`: backend
build+test (Testcontainers on the Docker-enabled runner) and frontend build+unit tests.
Deployment jobs (Render) are added in Phase 24.
