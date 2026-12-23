# ADR 0009 — Review on demand, driven by the learner

- **Status:** Superseded by [ADR 0010](0010-review-without-statuses.md) on 2026-12-23; it superseded [ADR 0005](0005-fsrs-spaced-repetition.md)
- **Date:** 2026-12-21

## Context

ADR 0005 scheduled every card with FSRS: the application decided which cards were due today, how many
new ones could be introduced, and when each card came back. In use, this did not match how the learner
studies. Some days call for a hundred cards, others for five or none, and a queue of due cards turns a
day off into a debt. The answers (Again, Hard, Good, Easy) moved dates nobody could predict, and
repeating a deck freely had to live in a separate practice mode that counted for nothing.

## Decision

**The learner decides what to review, when, and how much. Nothing depends on the date.**

- A session is asked for: which decks, how many cards, which ones (new, not known, hard, known) and
  which side first.
- The server **draws the cards at random**, with more weight on those not known or hard. Decks are
  never gone through in order.
- Each card has **one status**, both ways: `NOT_KNOWN`, `HARD`, `KNOWN` or `MASTERED`, or none while it
  is new. The learner's last answer is the status: their judgment is trusted, not second-guessed.
- A **mastered** card is never drawn. The deck's page lists every card with its status, and brings a
  mastered card back among the known ones.
- Within a session, cards are learnt **in groups of five**: a group alone, then every group so far
  mixed, then the next group. A card not known comes back after two others, a hard one after four. It
  leaves the round once known, twice in a row if it was new or not known.
- Free practice and review are the same thing: one screen, one log.

The draw and the statuses are on the server (`review` module). The loop runs in the browser, as a pure
function of the cards drawn and the answers: it needs no round trip between two cards, and leaving a
session loses nothing, since every answer is saved as it is given.

## Existing data

`review_log` stays append-only: past answers keep their old names, and those of `practice_log` were
moved into it. Each card starts with the status of its last answer: Again is not known, Hard is hard,
Good and Easy are known.

## Alternatives considered

- **Keeping FSRS behind new buttons.** Better long-term retention per review, but still opaque and
  still tied to dates.
- **Fixed intervals (1 day, 3 days, 1 week…).** Easier to understand, but the application would still
  decide what is due.
- **A status per direction.** Recognizing a word and producing it are different skills, but two
  statuses per card make "12 not known" harder to read. The log keeps the direction of every answer,
  so this can change without losing data.

## Consequences

- **Forgetting is not detected.** Nothing says that a known card has faded: the learner has to run a
  session on known cards from time to time. This is the main cost of the decision.
- No queue, no daily limit, no debt after a break; repeating a deck is useful at any time.
- The FSRS code is removed. The full log would allow bringing a scheduler back.
- When a card is answered in two tabs at once, both answers are logged and the last one is its status.
