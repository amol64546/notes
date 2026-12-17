# ADR-0001: Record architecture decisions as ADRs

- **Status:** Accepted
- **Date:** 2026-08-12

## Context

This program has already made several load-bearing architecture decisions
during the planning engagement (see `docs/design/AGENTS.md`'s "Key
architecture decisions" table), each with rationale that matters as much as
the decision itself — several were only reached after correcting an initial
wrong assumption via research. As more people/agents implement in parallel,
decisions made mid-implementation need the same durability, or they get
re-litigated or silently contradicted service-by-service.

## Decision

Record every decision with real rationale (not just "we chose X") as a
numbered ADR under `docs/adr/`, using the template at
`docs/adr/0000-template.md`.

## Rationale

ADRs are git-committed, reviewed like code, and don't require any new
infrastructure — consistent with this repo's broader choice to use
git-committed, PR-reviewed memory instead of an external shared-memory
service (see `AGENTS.md`'s "shared memory" section).

## Consequences

- A decision without an ADR is treated as informal and re-litigable; if it
  turns out to matter, write it down retroactively rather than relying on
  chat history or memory.
- Superseding a decision means a new ADR that links back, not an edit to
  the old one — the history of *why* something changed is itself valuable.
