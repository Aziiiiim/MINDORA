# ADR 0010 — Review without statuses

- **Status:** Accepted, supersedes [ADR 0009](0009-review-on-demand.md)
- **Date:** 2026-12-23

## Context

ADR 0009 gave every card a status (not known, hard, known, mastered) set by the learner's answers,
drew cards at random with more weight on the weak ones, and ran each session in groups of five with
cards coming back until known. In use, this was still more machinery than the learner wanted: four
buttons to choose between after every card, counts to read, and a deck page to bring mastered cards
back. What they actually do is simpler: pick the cards they want to see, and go through them.

## Decision

**The learner picks the cards; a session shows each one, reveals its answer, and moves on.**

- On the review page, the learner ticks one or more decks. Every card of a ticked deck is picked,
  and any card can be unticked (or a whole deck, with All / None).
- They choose which side is shown first (front, back, or either at random) when a ticked deck is
  reviewed both ways.
- The session shows the picked cards in random order. Touching the card reveals the answer; the
  only button is **Next**. At the end, the same cards can be gone through again, reshuffled.
- **Nothing is recorded about a card.** No status, no answer log, no review activity.

The backend only lists the decks with their cards (`GET /api/review/decks`). Building and running a
session is done in the browser, from that list: the picked cards travel to the session page in the
history entry, so a reload keeps the session.

## Existing data

At the learner's request, migration V11 drops `card_state` and `review_log`, deletes the review
events from `activity_event`, and drops `activity_event.duration_ms`, which only answers used.

## Consequences

- The app knows nothing about how well a card is known: the learner decides, every time, what to
  review. Today no longer shows card counts or time spent on cards.
- Past answers are gone for good: bringing back statuses or a scheduler later starts from zero.
- Less code: no draw on the server, no session loop, no answer endpoint.
