---
story_id: "5.5"
epic: 5
title: "Zero-downtime API-key rotation state machine"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.5 — Zero-downtime API-key rotation state machine

- **Owner:** Secrets Eng · **Points:** 13 · **Labels:** `epic-5`, `closes-SC-K1`, `closes-SC-K2`, `closes-SC-K3`, `closes-MAP-21-partial`
- **Design:** Implement the nine-stage pipeline from §5.9 — `prepare → create → store → canary → promote → observe → revoke → negative_test → close` — as orchestrated code, not a manual runbook, with each stage transition writing a row to `rotation_events` (connection_id, stage, timestamp, actor, result, evidence_ref). Each stage records its own success/failure evidence rather than assuming success from the previous stage completing. Hard-block `close` from completing unless both `revoke` and `negative_test` have a recorded `success` result in `rotation_events`. **Naming note (flagged during Epic 5's grilling, 2026-08-13):** this pipeline's `revoke` stage retires the *old key version* mid-rotation, while the connection stays `active` throughout — a different, smaller-scope concept from story 5.9's connection-level `revoking`/`revoked` state, which permanently kills the whole connection. Both are named "revoke" but operate at different scopes; don't conflate `rotation_events` rows with the connection's own `state` column transitions.
- **AC:** a rotation that updates only the Vault-stored value without a provider-side key change fails `negative_test` (the old key still works against the provider) and is therefore blocked from `close`, verified by an explicit test doing exactly this; `close` is unreachable via direct state-machine manipulation if `revoke` or `negative_test` lack a success row, verified by attempting to force the transition; a full nine-stage rotation completes with zero request failures observed during the promote/observe window; `negative_test` proves the pre-rotation key is rejected by the provider after `revoke`, not merely assumed; every stage transition has a corresponding `rotation_events` row with a non-null `evidence_ref`.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
