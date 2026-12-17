---
story_id: "3.5"
epic: 3
title: "Emergency policy-epoch revocation"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.5 — Emergency policy-epoch revocation

- **Owner:** SecPlat Eng · **Points:** 5 · **Labels:** `epic-3`, `closes-SC-C6`, `closes-SC-K4`, `closes-SC-C3`, `closes-MAP-17`, `depends-on-3.2`, `depends-on-2.5`, `depends-on-4.1`
- **Design:** The PDP orchestrator (3.2) maintains a monotonic `policy_epoch` counter, persisted in Postgres alongside the Capability Registry (3.1). The only write path is `POST /security/v1/policy/epoch/increment`, admin-only, which is the operator action for emergency revocation. Every minted breath JWT (3.3) carries a `policy_epoch` claim set to the PDP decision's epoch at mint time. The Breath Validator (mesh `ext_authz` layer, story 2.5) and the broker (story 4.1) both independently check the token's `policy_epoch` claim against the current stored minimum-accepted epoch on every request (this is one line of the same validation checklist each already runs for tenant/world/capability/intent-hash matching) — a token below the current minimum is rejected immediately, without waiting for the token's own `exp`. This is the mechanism that closes the human-session-revocation gap's machine/breath-token counterpart: Keycloak session revocation (1.13) handles the human side, policy-epoch bump handles the machine/breath-token side.
- **AC:** incrementing the epoch via `POST /security/v1/policy/epoch/increment` causes a previously valid, non-expired token (minted at the prior epoch) to be rejected by both the Breath Validator and the broker on its next presentation; propagation from increment to universal rejection across all PEPs and the broker completes within a defined SLA (e.g. <5s), measured end-to-end in a test that bumps the epoch and polls rejection; a token minted *after* the epoch bump (carrying the new epoch) is accepted normally, so the bump does not cause a blanket outage; `/policy/epoch/increment` itself requires admin-only authorization and is rejected for any other caller identity; the epoch value is durable across a PDP orchestrator restart (read from Postgres, not held only in memory), so a restart does not silently reset revocation state.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
