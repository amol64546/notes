# ADR-0003: SpiceDB is reused, but its deployed schema is mandatorily migrated

- **Status:** Accepted
- **Date:** 2026-08-12 (decision predates this repo — migrated from the planning engagement's `AGENTS.md`)
- **Story/Epic:** Epic 9 (9.1 launch-critical; 9.2–9.5 fast-follow), Epic 5 story 5.8

## Context

A direct schema read during the Aug 8 architecture review (MAP-15/T-03)
found the deployed SpiceDB schema is a flat, 65-definition access list with
zero traversals/caveats, and models `credentials`/`web3_wallets`/`ledger`/
`authority` as ordinary grantable resources. That's a live containment
bypass: a header-spoofed identity could self-grant read access on a
secrets-typed object through the permission graph.

## Decision

Keep SpiceDB as the ACL engine (don't replace it), but treat its current
schema as mandatorily migrated, not preserved. Story 9.1 (strip secrets out
of the generic template) ships at launch. Richer relationship-graph
modeling — traversals, caveats, jurisdiction gating, shadow-cutover
(9.2–9.5) — is real but not launch-blocking, because it's not the only
control closing the exploit (see below).

## Rationale

Story 5.8 (Vault binds only the broker's SPIFFE identity, independent of
any SpiceDB relation) is an *independent* second control. Either 9.1 alone
or 5.8 alone closes the MAP-15/T-03 exfiltration path — they don't depend
on each other. That independence is what makes it safe to defer 9.2–9.5
past launch instead of blocking on the full schema redesign.

## Consequences

- Story 5.8 landing early is load-bearing for this decision being safe —
  if 5.8 slips, 9.1 alone must be re-evaluated as sufficient on its own
  before treating the exploit as closed.
- Don't let "SpiceDB migration" scope silently grow to include 9.2–9.5
  inside the launch window — that reintroduces the dependency this ADR
  exists to avoid. Fast-follow items stay fast-follow unless a new finding
  changes the risk calculus (write a new ADR if so, don't just start).
