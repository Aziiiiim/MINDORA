# ADR 0004 — Content authored as files and imported

- **Status:** Accepted
- **Date:** 2026-12-17

## Context

A learning platform is only as useful as its content. Curricula and learning material will be
built in discussions with an AI assistant, after an assessment of the learner's level in each
domain. Content quality rules require tracking provenance and sources, and distinguishing verified
information from AI-generated explanations.

No AI integration is planned inside the application for the MVP.

## Decision

Learning content (lessons, cards, learning paths) is authored as **Markdown files with YAML front
matter**, versioned in Git, and loaded into the database by an **idempotent import** keyed by a
stable `external_id`.

Each imported item declares a mandatory `provenance` and, where relevant, its sources.
Quick personal additions (notes, individual cards) can also be created in the application.

The exact file format will be specified when the import is implemented (phase 1).

## Consequences

- Content changes are reviewable as diffs and can be versioned independently from the code.
- Re-importing updates content without losing learner state, because learner state references
  stable identifiers.
- The import must handle removed or renamed items explicitly; this needs careful design and tests.
