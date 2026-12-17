---
story_id: "3.9"
epic: 3
title: "Entitlement Service [FAST-FOLLOW]"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.9 — Entitlement Service [FAST-FOLLOW]

- **Owner:** SecPlat Eng · **Points:** 13 · **Labels:** `epic-3`, `fast-follow`, `closes-MAP-19`, `design-work`, `closes-T-08`, `depends-on-3.2`
- **Design:** Deferred past launch — consumption-budget enforcement matters once there's real paid usage at stake, which isn't yet the case at current scale. No cited industry precedent exists for "authorize based on remaining consumption budget at decision time" (existing patterns — token-bucket gateway rate limiting, cloud service quotas — throttle *speed*, not *remaining entitlement*); treat this as original design work, not integration of a known pattern. Illustrative shape: `POST /security/v1/entitlement/check-and-reserve` — `{tenant_id, meter: "breaths" | "meaning_calculations" | ..., amount}` → `{allowed: true, remaining: 41822}` (reservation held pending result); `POST /security/v1/entitlement/reconcile` — `{reservation_id, actual_amount, result: "success" | "failed"}` adjusts the reservation once actual consumption is known (some operations consume more or less than reserved, e.g. variable-length model calls). `check-and-reserve` becomes a mandatory PDP input (3.2) before `allow` can be returned for any metered capability. Storage: a per-tenant counter with the same atomicity requirements as the replay store (3.4) — likely the same Redis cluster, a different key space, given the check-and-decrement shape is structurally similar to one-use consumption. Slots into story 3.2's pre-built no-op interface with no PDP code changes required — only a config/implementation swap.
- **AC:** a tenant with zero remaining entitlement for a given `meter` is denied at the PDP even when comfortably within every rate limit — a direct regression test for the "exhausted tenant that authorizes fine" scenario the no-op stub cannot catch; a `check-and-reserve` reservation is correctly reconciled via `/reconcile` — both increased (actual consumption exceeded the reservation) and decreased (actual consumption was less) — once actual consumption is known; concurrent `check-and-reserve` calls against the same tenant/meter near the entitlement boundary decrement atomically, with no race allowing two reservations to both succeed when only one had remaining budget; a `reconcile` call for a `result: "failed"` operation correctly releases/returns the reservation's held amount rather than treating it as consumed; swapping this real implementation in behind the 3.2 interface requires no PDP orchestrator code change, verified by the same swap-via-config test written in 3.2.

---

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
