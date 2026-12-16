# ADR 0005 — FSRS for spaced repetition

- **Status:** Accepted
- **Date:** 2026-12-17

## Context

Flashcard review is the daily core loop of the platform, especially for the first domain
(Bahasa Indonesia). The scheduling algorithm determines how efficiently material is retained.

## Decision

Use the **FSRS** (Free Spaced Repetition Scheduler) algorithm, an open algorithm also used by Anki.
The scheduler is implemented as **pure domain logic** (no framework or database dependency) in the
`review` module and covered by unit tests.

Every review is stored in an append-only `review_log`. The current `card_state` is derived data
and can be recomputed from the log, for example after a change of algorithm parameters.

## Alternatives considered

- **SM-2.** Simpler and well known, but less accurate than FSRS.
- **Fixed intervals (Leitner boxes).** Too coarse for long-term retention.

## Consequences

- The implementation must be validated against reference values from the FSRS specification.
- Keeping the full review log enables future parameter optimization and offline synchronization.
