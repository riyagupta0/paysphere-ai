# Contributing & Git standards

## Branching

```
main            protected, always releasable
develop         integration branch
feature/<name>  e.g. feature/auth-rbac, feature/rfq, feature/payment
fix/<name>      bug fixes
```

Each build phase is developed on a `feature/*` branch and merged into `develop` via PR; CI
must pass before merge. `main` is updated from `develop` at release points.

## Commit messages (Conventional Commits)

```
feat:      new capability
fix:       bug fix
refactor:  behaviour-preserving change
test:      tests only
docs:      documentation
chore:     build/tooling/deps
```

Example: `feat(payment): add webhook signature verification and idempotency`

Commits in this repo are co-authored with the AI assistant used to build it.

## Pull requests

Include: summary, screenshots for UI changes, test evidence, and migration notes. Never
commit secrets, local databases, generated credentials or real customer data.

## Definition of Done (per feature)

- Implemented in Angular + Spring Boot where applicable
- Authorization verified; tenant isolation tested
- Validation + error handling; DB migration present
- OpenAPI documented; unit + integration tests
- Audit event for critical mutations
- Loading/empty/success/error UI states
- English + Hindi strings present
- No secrets committed; Docker local setup works; CI green; README updated
