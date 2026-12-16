# Mindora

A personal learning platform that brings learning across several domains into one application:
learning paths, flashcards with spaced repetition, notes and progress tracking, built on a shared
learning engine.

The first domains are Bahasa Indonesia, Software Engineering, Finance & Trading, and Islam & Qur'an.
New domains are data, not code: adding one never requires changes to the core platform.

> **Status:** Phase 0, walking skeleton. Domains can be created and listed end to end.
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

### Run locally

```bash
# Terminal 1: backend on http://127.0.0.1:8080
# Starts PostgreSQL from compose.yaml automatically and applies database migrations.
cd backend
./mvnw spring-boot:run

# Terminal 2: frontend on http://localhost:5173 (proxies /api to the backend)
cd frontend
npm install
npm run dev
```

The API documentation is available at http://127.0.0.1:8080/swagger-ui/index.html.

The application has no authentication yet and listens on `localhost` only.
It must not be exposed on a network ([ADR 0006](docs/adr/0006-local-only-single-user-for-now.md)).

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

## Learning content

Content quality matters as much as code quality: every learning item records its provenance
(verified reference, scholarly source, AI-generated explanation, personal note…), and Islamic content
distinguishes Qur'anic text, hadith, scholarly interpretation and personal explanations.
See [ADR 0004](docs/adr/0004-content-as-code-import.md).
