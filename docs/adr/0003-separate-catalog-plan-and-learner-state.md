# ADR 0003 — Separate catalog, plan and learner state

- **Status:** Accepted
- **Date:** 2026-12-17

## Context

The platform must adapt to the learner's actual level in each domain: material already mastered
should be skipped, and the path must evolve as the learner progresses. Domains structure knowledge
very differently (Qur'an by surah/ayah, a language by vocabulary/grammar, Java by concepts and
exercises), so a fixed "course → module → chapter → lesson" hierarchy does not fit.

## Decision

Model three distinct concerns:

1. **Catalog** — the learning material that exists: domains, typed content items, cards, sources.
2. **Plan** — the learner's personalized learning path: `LearningPath → Module → PathItem`, where a
   path item references a catalog item and has a status (`PLANNED`, `IN_PROGRESS`, `DONE`,
   `SKIPPED_KNOWN`) and an optional rationale.
3. **Learner state** — what the learner knows and has done: spaced repetition state, append-only
   review and activity logs, and (phase 2) skill levels.

"Course" and "learning path" are merged into a single concept. Path revisions create a new version
instead of mutating history.

## Consequences

- Personalization does not duplicate content: the same catalog item can be planned, skipped or
  revisited.
- Skipped material remains visible and can be reintroduced if a weakness appears.
- Two levels of structure may feel limiting for some domains; nested modules can be introduced
  later if a real need appears.
