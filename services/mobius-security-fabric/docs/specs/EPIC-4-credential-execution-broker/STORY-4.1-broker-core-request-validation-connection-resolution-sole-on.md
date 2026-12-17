---
story_id: "4.1"
epic: 4
title: "Broker core: request validation, connection resolution, sole one-use consumption"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-4.1 — Broker core: request validation, connection resolution, sole one-use consumption

- **Owner:** SecPlat Eng · **Points:** 13 · **Labels:** `epic-4`, `P0`, `critical`, `closes-MAP-10`, `closes-MAP-22`, `closes-T-01`, `closes-MAP-23`, `depends-on-3.2`, `depends-on-3.3`, `depends-on-3.4`, `depends-on-3.5`
- **Design:** Implement the six-step validation order from §5.7.1 against `POST /execution/v1/operations`, failing closed on the first mismatch with the typed error from §5.7.5: (1) extract the mTLS peer identity from XFCC; (2) re-verify the full breath-JWT checklist (signature, audience, tenant, world, capability, decision_id, policy_epoch, intent_hash) independently inside the broker process — never trusted from the PEP having already passed it; (3) check token `sub` (or outermost `act` if delegated) == mTLS peer identity; (4) look up `connection_id` in the Connection Catalog (§5.7.2, Postgres) and confirm it belongs to the tenant/world in the token and that `allowed_capabilities` includes the requested capability; (5) confirm connection `status == active`; (6) for tokens flagged `one_use`, run `GETDEL jti:{jti}` against the dedicated Redis instance (§5.6) — the only place in the entire system permitted to delete that key — and deny with `REPLAY_DETECTED` on a nil return. Only after all six pass does the broker resolve `connection_id` → `credential_ref` using its own SPIFFE-authenticated Vault `auth/cert` identity (§5.8), never a caller-supplied one — **step 7: a Vault read failure or missing `credential_ref` denies with `CREDENTIAL_UNAVAILABLE`** (named in §5.7.5's error model but previously untested by any story).

  **Idempotency (constitution §0; resolved during Epic 4's grilling, 2026-08-13):** the request carries a caller-supplied `Idempotency-Key` header (already shown in the master spec's own example, but previously undesigned here). This is distinct from the one-use `jti` replay check above — `jti` prevents a *token* from authorizing execution twice; `Idempotency-Key` prevents a *retried request* (e.g. a client that timed out waiting for a response, unsure if the call landed) from re-executing against the external provider a second time. On a request that passes all 7 steps above: compute `payload_hash` over the canonicalized `{operation, parameters}`; look up `(tenant_id, Idempotency-Key)` in a dedicated idempotency store (Redis or Postgres, keyed separately from the replay store in §5.6 — different consumption semantics, same durability class). A miss proceeds to call the provider and stores `{payload_hash, response}` keyed by `(tenant_id, Idempotency-Key)` with a bounded TTL (e.g. 24h) once the provider call completes. A hit with a matching `payload_hash` returns the stored response without calling the provider again. A hit with a *different* `payload_hash` is a client bug (reusing a key for a different request) and is rejected with a typed conflict error, never silently executed against either payload.

  **Evidence-emission failure mode (§5.7.5's `EVIDENCE_UNAVAILABLE`; resolved during Epic 4's grilling, 2026-08-13 — fail-closed, consistent with this program's overall posture on PDP/SpiceDB/OPA unavailability):** because the provider call itself is often irreversible (money sent, a signed transaction broadcast), evidence emission around it has two distinct checkpoints with different failure semantics, not one. **Pre-execution checkpoint:** immediately after step 7 (credential resolved) and before calling the provider, the broker durably records an "intent to execute" evidence event (Epic 7). If this durable write fails or cannot be confirmed, deny with `EVIDENCE_UNAVAILABLE` *before* ever calling the provider — no side effect has happened yet, so fail-closed costs only availability, not correctness. **Post-execution checkpoint:** after the provider call returns, the broker records the outcome (success/failure) as a second evidence event. If *this* write fails, the provider-side action has already happened — there is nothing left to safely deny. This is logged to a fallback alerting channel as a reconciliation incident, not surfaced to the caller as a request failure, since the request itself already succeeded or failed at the provider.
- **AC:** no supported `/execution/v1/operations` response body ever contains a raw provider secret or plaintext `credential_ref`; a token replayed a second time is rejected with `REPLAY_DETECTED` specifically at step 6, verified under a concurrency test that fires two simultaneous requests with the same `jti` and confirms exactly one `GETDEL` succeeds; each of steps 1–5 has an independent negative test that returns its own typed error (`IDENTITY_INVALID`, `AUTHORITY_INVALID`, `POLICY_DENIED`, `CONNECTION_INACTIVE`) rather than falling through to a generic denial; step 7's Vault-read failure returns `CREDENTIAL_UNAVAILABLE`, verified by a test that simulates a Vault outage/missing path after all 6 prior steps pass; a delegated token whose `act` doesn't match the mTLS peer identity is denied at step 3; error responses are audited to confirm they never leak tokens, keys, vault paths, provider secrets, stack traces, or cross-tenant metadata (§5.7.5); **positive path:** a fully valid request (correct identity, valid unexpired non-replayed token, active connection with matching capability, healthy Vault, healthy evidence plane) succeeds end-to-end and returns the provider's response translated through the outbound connector's declared schema (4.5) — the story's AC previously tested only rejection paths; a retried request with the same `Idempotency-Key` and unchanged payload returns the identical stored response without a second provider call, verified by a test asserting the provider mock is called exactly once across both attempts; the same `Idempotency-Key` with a *changed* payload is rejected as a conflict, not executed; a simulated pre-execution evidence-write failure denies with `EVIDENCE_UNAVAILABLE` before any provider call is made (verified by confirming the provider mock is never invoked); a simulated post-execution evidence-write failure does not retract or alter the already-returned provider result, and is instead surfaced only via the fallback alerting channel.

## API contract

Per constitution §0's API design gate (new control-plane surface — the
single most consequential endpoint in the program, since it's the one
that actually executes real actions against external providers) —
filled from `docs/standards/api-contract-template.md`:

| Field | This story's answer |
|---|---|
| API surface name | Credential & Execution Broker `operations` API |
| Resource | An execution of one operation against a resolved connection |
| Kind | Command (has real, often irreversible, side effects at the provider) |
| Primary actor | Workload, mTLS-authenticated, presenting a breath JWT |
| Tenant boundary | Enforced at validation step 4 — `connection_id` must belong to the token's `tenant_id`/`world_id` |
| Allowed states (valid source → target) | N/A on this resource itself — each call is an independent execution; the *connection* it targets must be `active` (step 5) |
| Preconditions | All 7 validation steps above pass, in order, fail-closed on the first mismatch |
| Postconditions | For `one_use` tokens, the `jti` key is consumed (deleted) in the replay store (3.4); for metered capabilities, an entitlement reservation may be reconciled (3.9, once it ships) |
| Idempotency rule | `Idempotency-Key` + payload-hash cache per the Design section above — a retried call with the same key+payload returns the cached result rather than re-executing; same key with a different payload is a rejected conflict |
| Synchronous result | The provider's response, translated through the outbound connector's (4.5) declared schema, or a typed error per §5.7.5 |
| Asynchronous events | Two Chitra evidence events per successful call (pre-execution intent, post-execution outcome, per the Design section); one for a denied call |
| Failure modes | Fail-closed at every step — no partial execution, no default-permissive fallback anywhere in the 7-step order |
| Retry behavior | Safe to retry with the same `Idempotency-Key`; unsafe (produces a new independent execution) without one |
| Compensation behavior | None at this layer — an unwanted successful execution is unwound (if at all) via the provider's own reversal mechanism (e.g. a refund), not by this API |
| Security policy | mTLS + breath-JWT dual authentication, independently re-verified inside the broker process, never trusted from an upstream PEP |
| Audit requirements | Every call (allowed or denied) produces at least one Chitra evidence event; error responses never leak secrets/tokens/stack traces (§5.7.5) |
| Observability fields | `jti`, `decision_id`, `connection_id`, which validation step (if any) denied the request |
| Version | Tracks the Connection Catalog (3.1/§5.7.2) and outbound connector (4.5) schema versions it operates against |
| Extension points | A new provider is a new outbound connector (4.5), not a change to this endpoint |
| Non-goals | Does not mint tokens (STS's job, 3.3); does not evaluate policy (PDP's job, 3.2); does not itself define per-provider request/response shapes (connector's job, 4.5) |

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
