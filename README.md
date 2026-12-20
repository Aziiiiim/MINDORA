# Mindora

A personal learning platform that brings learning across several domains into one application:
learning paths, flashcards with spaced repetition, notes and progress tracking, built on a shared
learning engine.

The first domains are Bahasa Indonesia, Software Engineering, Finance & Trading, and Islam & Qur'an.
New domains are data, not code: adding one never requires changes to the core platform.

> **Status:** Phase 1 in progress. Content (domains, learning paths, lessons, cards) is imported from
> files and browsable in the app; lessons can be marked as done and cards are reviewed with FSRS.
> See the [roadmap](docs/architecture.md#roadmap).

## Tech stack

| Layer | Technologies |
|---|---|
| Backend | Java 25, Spring Boot 4, Spring Modulith, Spring Data JPA, Flyway |
| Database | PostgreSQL 18 |
| Frontend | React 19, TypeScript, Vite, TanStack Query, React Router, Tailwind CSS, shadcn/ui |
| API contract | OpenAPI (springdoc); TypeScript types generated with openapi-typescript |
| Tests | JUnit 5, AssertJ, Testcontainers, Spring Modulith; Vitest, Testing Library, MSW |
| CI | GitHub Actions |

## Architecture

Mindora is a **modular monolith**. Each functional area (e.g. `catalog`) is a backend module whose
boundaries are verified by tests. The React frontend talks to the backend through a typed client
generated from the OpenAPI specification.

- [Architecture overview](docs/architecture.md): concepts, data model, modules, roadmap
- [Architecture Decision Records](docs/adr): the main decisions and their trade-offs
- [Deployment](docs/deployment.md): how Mindora runs on Railway

```
mindora/
├── backend/        Spring Boot application (Maven)
├── frontend/       React single-page application (Vite)
├── docs/           Architecture overview and ADRs
└── compose.yaml    Local PostgreSQL
```

## Getting started

### Prerequisites

- JDK 25
- Node.js 24 (see `frontend/.nvmrc`)
- Docker, running (local database and integration tests)

Maven does not need to be installed: the backend uses the Maven Wrapper.

### Content

Learning content is not authored in the app: it lives in Markdown and YAML files in a separate,
private repository, imported by the backend when it starts ([ADR 0004](docs/adr/0004-content-as-code-import.md)).
By default the backend looks for `../mindora-content` next to this repository; set
`mindora.content.dir` to change it. Without it, the app starts empty.

Settings: `mindora.time-zone` (e.g. `Europe/Paris`, the machine's by default) decides when a new day
starts, for reviews and the day's activity; `mindora.review.new-cards-per-day` (10 by default) limits
the cards introduced each day. Personal settings go in `backend/config/application.properties`, which
Spring Boot loads when it starts from `backend/` and Git ignores.

Mindora is opened with a single password, `mindora.auth.password` (required: the backend does not
start without it). Put it in `backend/config/application.properties`, never in the repository; when
deployed, set the `MINDORA_AUTH_PASSWORD` environment variable.

[`content-example/`](content-example) shows the format and is used by the tests.

### Run locally

```bash
# Terminal 1: backend on http://127.0.0.1:8080
# Starts PostgreSQL from compose.yaml, applies database migrations and imports the content.
cd backend
./mvnw spring-boot:run

# Terminal 2: frontend on http://localhost:5173 (proxies /api to the backend)
cd frontend
npm install
npm run dev
```

The API documentation is available at http://127.0.0.1:8080/swagger-ui/index.html.

Locally, the backend listens on `localhost` only. Every `/api` endpoint needs the password
([ADR 0008](docs/adr/0008-single-password.md)).

### Tests and checks

```bash
cd backend && ./mvnw verify            # unit, integration, module and API contract tests

cd frontend
npm run typecheck
npm run lint
npm test
npm run build
```

### Updating the API client

The frontend's API types (`frontend/src/api/schema.d.ts`) are generated from the backend's OpenAPI
specification. After changing an endpoint, start the backend and run:

```bash
cd frontend
npm run generate:api
```
