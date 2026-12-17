---
story_id: "3.2"
epic: 3
title: "PDP: SpiceDB + OPA composition (Entitlement input built as a pluggable no-op until 3.9 ships)"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.2 — PDP: SpiceDB + OPA composition (Entitlement input built as a pluggable no-op until 3.9 ships)

- **Owner:** SecPlat Eng · **Points:** 13 · **Labels:** `epic-3`, `closes-SC-D7`, `defense-in-depth-with-9.1`, `closes-MAP-16`, `depends-on-3.1`, `depends-on-3.6`
- **Design:** `POST /security/v1/policy/decide` takes `resolved_context` (from Resolve, 3.6 — tenant_id/world_id/jurisdiction/etc.), `workload_spiffe_id`, `actor {iss, sub}`, `capability_id`/`capability_version`, `action`/`resource`/`connection_id`, `delegation_chain` (RFC 8693 nested `act` claims per 3.3), and `risk_context`. Three inputs are combined: (1) **SpiceDB** — `CheckPermission` on the relevant relation, evaluated against the schema story 9.1 applies (`credentials`/`web3_wallets`/`ledger`/`authority` are excluded from SpiceDB's decidable resource set by construction — never resolvable via a SpiceDB check). **This exclusion is a PDP-side defense-in-depth control, not a hard dependency on 9.1's schema migration** — the orchestrator refuses to route these four resource types through SpiceDB at all, regardless of what SpiceDB's own (not-yet-migrated) schema would otherwise permit, mirroring how 9.1's own AC closes MAP-15/T-03 "independently" of the Vault-binding half of that fix (5.8). 9.1 removing the underlying relations is the second, independent layer of the same defense, not a precondition for this one; (2) **OPA** — `POST /v1/data/mobius/authz/v1/decision`, reading existing IAM role assignments (via lookup or role claims already embedded in the human's OIDC token) as an RBAC input rather than reimplementing role storage, e.g.:
  ```rego
  package mobius.authz.v1
  default allow = false
  allow {
    input.resolved_context.tenant_id == data.tenant_registry[input.workload_spiffe_id].tenant_id
    input.action in data.capability_actions[input.capability_id]
    not risk_denied
  }
  ```
  (3) **Entitlement** — `POST /security/v1/entitlement/check-and-reserve`, built as an interface with a default no-op implementation returning `allowed: true` unconditionally at launch; the real Entitlement Service (3.9) is a config/implementation swap behind this same interface, not a PDP code change. **Combination rule:** deny-overrides across all three live inputs; any of SpiceDB, OPA, or Entitlement unreachable or exceeding the combined timeout budget (50ms, configurable) → `deny`, fail-closed. Response shape: `{decision_id, effect: "allow"|"deny", matched_policy: [...], permissions: [...], obligations: {one_use, max_token_seconds, require_human_approval, redaction_profile}, resolved: {tenant_id, world_id, resource}}`. Deny is the default: a policy error, timeout, stale policy bundle, unknown capability, or unresolved context MUST deny consequential execution. **Policy epoch:** the orchestrator maintains a monotonic `policy_epoch` counter, persisted in Postgres alongside the Capability Registry, incremented only via `POST /security/v1/policy/epoch/increment` (admin-only) — this is the counter story 3.5 bumps for emergency revocation.
- **AC:** a SpiceDB or OPA outage (simulated via chaos test — killed pod, injected latency past the 50ms budget) results in `effect: "deny"`, never a permissive default; with the no-op Entitlement stub live, no capability is ever denied for entitlement reasons pre-launch (regression test asserting `allowed: true` is always returned by the stub regardless of input); a request for a `credentials`/`web3_wallets`/`ledger`/`authority`-typed resource is never routed through or decided by a SpiceDB check, verified with story 9.1's schema *not yet migrated* — confirming the exclusion is enforced by this orchestrator's own routing logic and doesn't rely on 9.1 having shipped; swapping the real Entitlement Service (3.9) in behind the interface requires zero changes to this story's orchestrator code — verified by a test that swaps implementations via config only; the response's `obligations` object correctly carries `one_use`/`max_token_seconds`/`require_human_approval`/`redaction_profile` through to the STS (3.3) unmodified.

## API contract

Per constitution §0's API design gate (new control-plane surface) —
filled from `docs/standards/api-contract-template.md`. This story
introduces two distinct surfaces; the primary decision endpoint is
tabled in full, the epoch-increment admin command is a simple mutating
command covered briefly beneath it.

| Field | `POST /security/v1/policy/decide` |
|---|---|
| API surface name | Policy Decision Point (PDP) `decide` API |
| Resource | An authorization decision for a single proposed action |
| Kind | Query (side-effect-free — no state mutation on the decision path itself) |
| Primary actor | Workload (via the STS, 3.3, as part of minting a breath JWT) |
| Tenant boundary | Enforced via `resolved_context.tenant_id`/`world_id` (from Resolve, 3.6) — never from caller-supplied fields |
| Allowed states (valid source → target) | N/A — stateless per-call decision |
| Preconditions | `resolved_context` already produced by Resolve (3.6); referenced `capability_id`/`version` exists in the Capability Registry (3.1) and is `active` |
| Postconditions | None — no state mutation. `decision_id` is generated for audit correlation only |
| Idempotency rule | Read-only/idempotent by construction — identical input yields identical `effect` (modulo time-varying inputs like risk_context or entitlement remaining-budget) |
| Synchronous result | `{decision_id, effect, matched_policy, permissions, obligations, resolved}` per the Design section's response shape |
| Asynchronous events | A Chitra evidence event (Epic 7) per decision, especially denies |
| Failure modes | Deny-on-any-failure per the combination rule — never a partial/ambiguous result |
| Retry behavior | Safe to retry — read-only |
| Compensation behavior | None — a decision has no side effect to unwind |
| Security policy | Caller must be an authenticated internal service (the STS); this endpoint is never called directly by an external workload |
| Audit requirements | Every decision (`allow` and `deny`) logged with `decision_id`, matched policies, and the resolved context for traceability |
| Observability fields | `decision_id`, `policy_epoch`, per-input (SpiceDB/OPA/Entitlement) latency and outcome |
| Version | Tracks the Capability Registry schema version it evaluates against |
| Extension points | Additional policy inputs would be a fourth item in the combination rule, not a new API |
| Non-goals | Does not mint tokens (STS's job, 3.3); does not resolve tenant/world (Resolve's job, 3.6); does not itself enforce entitlement budgets (3.9's job, behind this story's no-op interface) |

`POST /security/v1/policy/epoch/increment` — admin-only mutating
command, no request body beyond caller auth; increments the persisted
`policy_epoch` counter by exactly 1 and returns the new value.
Idempotency: **not** idempotent by design (each call is a deliberate,
audited increment — a retried call that double-increments on network
ambiguity is an accepted risk given the operator-driven, low-frequency,
emergency-only nature of this call; the caller must confirm the
resulting epoch value before assuming the intended increment took
effect). Non-goals: does not itself notify PEPs/broker — they discover
the new minimum on their own next validation per story 3.5.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
