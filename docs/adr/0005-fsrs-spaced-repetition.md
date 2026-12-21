# ADR 0005 — FSRS for spaced repetition

- **Status:** Superseded by [ADR 0009](0009-review-on-demand.md) on 2026-12-21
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

## Implementation choices

- **FSRS-6, ported from the reference implementation** ([py-fsrs](https://github.com/open-spaced-repetition/py-fsrs)
  v6.3.4) with its default parameters, and tested against the values of its own test suite. Rounding
  follows Python's (half to even). Parameters are not optimized on personal history yet: that needs
  months of reviews, which the log keeps.
- **Days are calendar days in the learner's time zone** (`mindora.time-zone`), as in Anki,
  rather than 24-hour periods: a card due "tomorrow" can be reviewed at any time of that day.
- **Each direction of a card is scheduled separately.** Recognizing a word and producing it are
  different skills. The reverse direction is introduced on a later day than the forward one.
- **Session order:** due cards, then new cards (`mindora.review.new-cards-per-day`, 10 by default),
  then learning cards due within 20 minutes, so that a session ends instead of waiting for them.
- **Concurrent answers** to the same card (a double tap, two tabs) are rejected by optimistic locking.
- Keeping the full review log enables future parameter optimization and offline synchronization.
- **Free practice never schedules.** A deck can be practised in a loop, off schedule (issue #15).
  Reviewing a card before it is due would reset its due date from that day, and an "Again" would send
  a well-established card back to relearning: practice answers go to a separate, append-only
  `practice_log` and never touch `card_state`. They remain available as data, e.g. to tune the
  scheduler later. A deck opens for practice, all its cards both ways, once a lesson of its module is
  done; before that, only its cards already met in review can be practised. A card practised before
  its first review is still introduced by the scheduler as a new card.
