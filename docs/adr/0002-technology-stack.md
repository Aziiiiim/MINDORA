# ADR 0002 — Technology stack

- **Status:** Accepted
- **Date:** 2026-12-17

## Context

The project is both a daily learning tool and a portfolio project. Software Engineering with a
focus on Java and the JVM is one of the learning domains, so the backend stack has direct learning
value. The application must eventually be usable from an iPhone and a laptop with synchronized
progress.

## Decision

| Concern | Choice |
|---|---|
| Language / runtime | Java 25 (LTS) |
| Backend framework | Spring Boot 4.x, Spring Modulith |
| Build | Maven, via the Maven Wrapper (`mvnw`) |
| Database | PostgreSQL, schema managed by Flyway |
| Data access | Spring Data JPA |
| API contract | REST + OpenAPI (springdoc), TypeScript client generated from the spec |
| Frontend | React, TypeScript, Vite, TanStack Query, Tailwind CSS, shadcn/ui |
| Mobile | Progressive Web App (no native application) |
| Backend tests | JUnit 5, AssertJ, Testcontainers (PostgreSQL), Spring Modulith tests |
| Frontend tests | Vitest, Testing Library, MSW; Playwright for a few critical end-to-end flows, added with deployment (increment 1.8) |
| CI | GitHub Actions |

## Alternatives considered

- **Full-stack TypeScript (e.g. Next.js).** Faster to start with a single language, but less aligned
  with the Java/JVM learning goal and the target portfolio profile.
- **Gradle.** Equally valid; Maven was chosen for its simpler, declarative model and ubiquity.
- **Native iOS application.** Rejected: a second codebase and App Store distribution for little
  benefit. A PWA covers the needs, including web push on iOS 16.4+.
- **jOOQ or Spring Data JDBC instead of JPA.** Viable; JPA was chosen because it is the industry
  default. Entities stay simple and queries are reviewed for N+1 issues.

## Consequences

- Two languages and two toolchains (JDK + Node) are required for development.
- The generated API client keeps backend and frontend types in sync.
- In production, Spring Boot serves the compiled frontend: one artifact, same origin.
