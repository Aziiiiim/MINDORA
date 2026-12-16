# ADR 0006 — Local only, single user, no authentication for now

- **Status:** Accepted
- **Date:** 2026-12-17

## Context

Mindora will eventually be used from an iPhone and a laptop with synchronized progress. For now,
no hosting choice has been made, and the application runs only on the developer's machine.
There is, and will remain, a single user.

## Decision

- Run locally only: PostgreSQL in Docker Compose, the Spring Boot application bound to `localhost`.
- No authentication until the application is deployed (phase 4).
- A single `app_user` row is seeded, and user-owned tables carry a `user_id` column referencing it.
  The table is introduced together with the first user-owned table (e.g. learning paths), not before.
- Every HTTP endpoint lives under `/api`, so that Spring Security can be added later in one place.

## Consequences

- Faster early development, with no authentication friction.
- The application must not be exposed on a network until authentication is added.
- Deployment (phase 4) will require: authentication (session cookie + CSRF), HTTPS, a hosting
  choice and automated database backups.
