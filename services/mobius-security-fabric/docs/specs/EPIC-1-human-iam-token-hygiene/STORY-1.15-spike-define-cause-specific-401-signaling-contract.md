---
story_id: "1.15"
epic: 1
title: "Spike: define the cause-specific 401 signaling contract"
source: docs/grilling/EPIC-1-log.md
status: not-started
---

# STORY-1.15 — Spike: define the cause-specific 401 signaling contract

- **Owner:** IAM Eng + Backend Eng · **Points:** 2 · **Labels:** `epic-1`, `spike`, `blocks-1.6`
- **Design:** Story 1.6 requires callers to distinguish *why* a 401 was returned — pure expiry (refresh-eligible) vs. revocation, wrong audience, insufficient scope, suspension, or malformed token (all refresh-ineligible, terminal) — but no part of this plan defines the wire-level signal a caller uses to tell these apart. The master spec only says "cause-specific" without specifying a mechanism. This is a new API surface decision (an error-response contract on every 401-returning endpoint), so it falls under `docs/constitution.md` §0's Chief Architect API design gate — it must not be decided unilaterally inside story 1.6's implementation. Produce a concrete proposal: a `WWW-Authenticate` error-code extension, a structured response-body field, or an equivalent — and get it through the API design gate before 1.6 is estimated or implemented.
- **AC:** a written proposal names the exact mechanism (header, field, or code) and enumerates a value for each of the six causes story 1.6 must distinguish (expired, revoked, wrong-audience, insufficient-scope, suspended, malformed); the proposal is submitted through the Chief Architect's API design gate per constitution §0 and receives an explicit decision (approved, or sent back with required changes); the approved contract is written into story 1.6 (and any other 401-returning endpoint spec that needs it) before that story is implemented; if the gate is not yet cleared by the time 1.6 would otherwise start, 1.6 is blocked, not implemented against a guessed contract.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Origin:** filed during this program's grilling pass (2026-08-12) —
see `docs/grilling/EPIC-1-log.md`. STORY-1.6's AC cannot be implemented
without this contract existing first.
