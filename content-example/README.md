# Example content

A small content set that shows the format imported by Mindora (see
[ADR 0004](../docs/adr/0004-content-as-code-import.md)). It is used by the backend tests.

Real content lives in a separate private repository, configured with `mindora.content.dir`.

```
<domain-id>/
├── domain.yaml          the domain: id (= folder name), name, description
├── path.yaml            optional: the learning path, ordered modules of lessons and decks
├── lessons/<file>.md    front matter (id, title) between two '---' lines, then Markdown
└── decks/<file>.yaml    id, title, directions (forward | both), cards (id, front, back, note)
```

Ids are lowercase words separated by hyphens. They must stay stable: progress is attached to them.
Content that disappears from the files is archived, not deleted.
