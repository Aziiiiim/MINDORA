# ADR 0004 — Content authored as files and imported

- **Status:** Accepted (amended the same day: domains are content too, and the app does not author content; amended on 2026-12-20: cards captured in the app are personal data, see [ADR 0007](0007-captured-cards-in-an-inbox-deck.md))
- **Date:** 2026-12-17

## Context

A learning platform is only as useful as its content. Curricula and learning material will be
built in discussions with an AI assistant, after an assessment of the learner's level in each
domain, sometimes from documents provided by the learner.

No AI integration is planned inside the application for the MVP.

## Decision

All learning content (**domains**, learning paths, lessons, cards) is authored as **Markdown and YAML
files**, versioned in a **separate private Git repository**, and loaded into the database by an
**idempotent import** keyed by stable identifiers. The import runs when the backend starts, from a
configured directory.

The application does not create or edit content: it is where content is used. Only personal data
(notes, progress, review history) is created in the application.

The private repository keeps personal information (assessments, levels, goals) and material derived
from personal documents out of the public code repository. The public repository only contains a
small example content set, used by tests and as documentation of the format.

Items may reference their sources (e.g. the document a lesson is based on).

The exact file format will be specified when the import is implemented (phase 1).

## Consequences

- Content changes are reviewable as diffs and can be versioned independently from the code.
- Re-importing updates content without losing learner state, because learner state references
  stable identifiers.
- The import must handle removed or renamed items explicitly; this needs careful design and tests.
