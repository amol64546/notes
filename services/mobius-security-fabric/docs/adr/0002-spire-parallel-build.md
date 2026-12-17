# ADR-0002: Istio's CA is the interim workload identity issuer; SPIRE is built in parallel

- **Status:** Accepted
- **Date:** 2026-08-12 (decision predates this repo — migrated from the planning engagement's `AGENTS.md`)
- **Story/Epic:** Epic 2 (stories 2.10–2.13 build SPIRE; 2.1 locks the ID convention both must share)

## Context

The target design calls for SPIFFE-based workload identity. Building SPIRE
from scratch and waiting for it before anything downstream can consume
verified workload identity would put the entire mesh-enforcement critical
path (Epic 2, 3, 4) behind a dependency on a component that doesn't exist
yet, inside a 4-month launch window.

## Decision

Istio's built-in CA issues workload identity **now**, as the interim
issuer. SPIRE is built **in parallel** with everything else — not
sequentially, not deferred — and swapped in later via a defined cutover
(spec §5.2.1a/b).

## Rationale

Everything downstream is designed to consume "a verified SPIFFE ID over
mTLS" as an abstraction, not "an Istio-issued cert" specifically — so the
cutover is safe *as long as* SPIRE's ID format matches Istio's exactly.
That match is locked in explicitly as story 2.1, before either build
proceeds far enough for a mismatch to become expensive to fix.

## Consequences

- Story 2.1 (SPIFFE ID / trust-domain naming convention) is a hard
  prerequisite for both the Istio-CA path and the SPIRE build — don't start
  either without it having shipped.
- The cutover step (spec §5.2.1a/b) is real, scheduled work, not a "swap a
  config flag" afterthought — plan for it explicitly rather than assuming
  it's free once SPIRE exists.
- Whether per-marketplace SPIRE trust-domain isolation is needed is still
  an open question (see `AGENTS.md`) and could grow story 2.10–2.13's scope
  — don't treat SPIRE's scope as fixed yet.
