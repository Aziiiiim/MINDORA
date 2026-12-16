# ADR 0001 — Modular monolith with Spring Modulith

- **Status:** Accepted
- **Date:** 2026-12-17

## Context

Mindora has one user, one development team (one developer) and several functional areas
(catalog, learning paths, spaced repetition, notes, activity, and later domain-specific tools).
New domains will be added over time and must not require changes to the shared engine.

## Decision

Build a single deployable Spring Boot application, structured as a **modular monolith**.
Each functional area is a top-level package treated as a module. Module boundaries are enforced by
**Spring Modulith** verification tests: no cycles, access only through a module's public API,
and the core never depends on domain-specific modules.

Cross-module side effects use Spring application events.

## Alternatives considered

- **Microservices.** Rejected: distributed transactions, deployment and observability costs with no
  benefit for a single-user application.
- **Unstructured monolith (layered by technical concern).** Rejected: boundaries erode over time,
  and extracting or adding domain modules becomes hard.
- **Plugin system for domains.** Rejected as premature: no requirement justifies runtime loading.
  A new Java module in the same codebase is enough.

## Consequences

- One build, one deployment, one database, local transactions.
- Boundaries are verified by tests rather than by network calls, so discipline is still required
  when designing module APIs.
- A module could later be extracted if ever needed, because its dependencies are explicit.
