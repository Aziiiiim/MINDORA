# ADR 0007 — Captured cards live in an inbox deck per domain

- **Status:** Accepted
- **Date:** 2026-12-20

## Context

New words and facts come up during the day, away from the content repository. Writing them down
must take a few seconds, from the phone or the laptop, and they should be reviewable at once.

ADR 0004 says that the application does not author content: cards come from the files. Review
state (`card_state`, `review_log`) references the `card` table with foreign keys.

## Decision

- Cards captured in the app are **personal data**, like notes, not content.
- They are stored in the existing `deck` and `card` tables, in **one inbox deck per domain**
  (`deck.captured = true`, id `inbox`, reviewed in both directions), created on the first capture.
  Captured cards carry `card.captured_at`.
- The **content import never reads, updates or archives** captured decks, and `inbox` is a reserved
  deck id in the content files.
- Captured cards are **introduced at once**, before the new cards of the learning paths, and do not
  use up the daily allowance of new cards: the learner chose them today. Their reverse direction
  still comes on a later day, like any card.
- A captured card can be corrected (its review history is kept) or removed, which archives it.

## Alternatives considered

- **A separate `captured_card` table.** Cleaner separation of content and personal data, but review
  state references `card`: the scheduler, the session and the log would all need a second source of
  cards, for no benefit to the learner.
- **Writing captured cards to the content repository.** Keeps "content is files", but needs Git
  access from the server and breaks "a few seconds from the phone".

## Consequences

- Review, FSRS and the activity log work for captured cards with no change.
- Catalog tables now hold some personal data; it is identified by `captured` / `captured_at`, and
  must be included in backups (the whole database is, anyway).
- A good captured card can later be moved to the content files by hand; that is not automated.
