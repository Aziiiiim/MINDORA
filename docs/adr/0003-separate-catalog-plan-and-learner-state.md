# ADR 0003 — Separate catalog, plan and learner state

- **Status:** Accepted, amended on 2026-12-17 (the plan is authored content)
- **Date:** 2026-12-17

## Context

The platform must adapt to the learner's actual level in each domain: material already mastered
should be skipped, and the path must evolve as the learner progresses. Domains structure knowledge
very differently (Qur'an by surah/ayah, a language by vocabulary/grammar, Java by concepts and
exercises), so a fixed "course → module → chapter → lesson" hierarchy does not fit.

## Decision

Model three distinct concerns:

1. **Catalog** — the learning material that exists: domains, typed content items, cards, sources.
2. **Plan** — the personalized learning path: `LearningPath → Module → PathItem`, where an item is a
   lesson or a deck.
3. **Learner state** — what the learner knows and has done: lesson progress, spaced repetition state,
   append-only review and activity logs, and (phase 2) skill levels.

"Course" and "learning path" are merged into a single concept.

### Amendment: the plan is authored content

Once content became files written outside the application (ADR 0004), the plan turned out to be
content too: it is personalized when it is written, after the learner's assessment, by leaving out or
moving what the learner already knows. It is therefore stored with the catalog and replaced on import.

The statuses first planned on path items (`PLANNED`, `DONE`, `SKIPPED_KNOWN`…) are dropped. Progress
is learner state and references lessons and cards, never path rows, so a path can be reorganized
without losing progress. Path versions are kept by the content repository's Git history.

## Consequences

- Personalization does not duplicate content: the path only references lessons and decks.
- Reorganizing a path never loses progress, since progress is not attached to the path's structure.
- Two levels of structure may feel limiting for some domains; nested modules can be introduced
  later if a real need appears.
