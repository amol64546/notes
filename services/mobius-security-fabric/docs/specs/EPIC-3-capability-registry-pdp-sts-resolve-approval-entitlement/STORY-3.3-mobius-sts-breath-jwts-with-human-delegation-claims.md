---
story_id: "3.3"
epic: 3
title: "Mobius STS: breath JWTs with human/delegation claims"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.3 — Mobius STS: breath JWTs with human/delegation claims

- **Owner:** SecPlat Eng · **Points:** 13 · **Labels:** `epic-3`, `P0`, `critical`, `closes-MAP-06`, `closes-MAP-14`, `closes-MAP-18`, `closes-MAP-33`, `closes-T-04`, `closes-SC-C3`, `depends-on-3.1`, `depends-on-3.2`, `depends-on-3.4`, `depends-on-3.6`
- **Design:** `POST /security/v1/breath-authority`, mTLS required — the caller's SPIFFE identity is read exclusively from the verified client cert, never from the request body. Full claim set: `iss` (exact Mobius STS issuer), `sub` (authenticated workload SPIFFE ID), `aud` (exact PEP/broker audience), `iat`/`nbf`/`exp`, `jti` (unique token ID), `breath_id` (metabolic-breath correlation ID), `tenant_id`/`world_id` (server-resolved via Resolve, 3.6 — never caller-supplied), `capability_id`/`capability_version`, `action`/`resource` (canonical), `decision_id`/`policy_epoch` (from the PDP decision, 3.2), `intent_hash`, `permissions` (narrow set), `cnf` (sender/holder binding, RFC 8705, mTLS-bound), and `act` (nested RFC 8693 actor claim). The request body carries an optional `initiating_human: {iss, sub, auth_time, acr}` field populated by the BFF when the action is human-delegated; the STS places this as the **outermost** `act` claim, never conflated with `sub` (which stays the workload's own SPIFFE ID). Agent→agent delegation nests further `act` claims per RFC 8693 (outermost = current actor, nested = prior actors), e.g. a payments service acting for an orchestrator agent acting for a human. `intent_hash` is computed by the calling workload (or the Human Approval Service, 3.8) — deterministic JSON field ordering over `{action, resource, parameters}`, `sha256` — before calling the STS; the STS only carries and later validates it, never computes it. Lifetime tiers: default 2 min, maximum ordinary 10 min, high-risk 30–60s with `one_use: true`; clock skew allowance ≤30s. `cnf` sender-binding is required for the 30–60s one-use/high-risk tier; extending it to the default tier is fast-follow. Signing: ES256 (or approved asymmetric algorithm), key material in KMS/HSM, `kid` rotated per key-overlap policy; JWKS at `GET /security/v1/.well-known/jwks.json`. **Claim resolution discipline:** the STS has exactly one internal function that resolves `(tenant_id, world_id)` by calling Resolve (3.6); every code path that needs those values calls that function — no claim is ever a direct copy of a request field. **Unresolved, flagged during grilling (2026-08-13), not decided here:** story 3.7's issuer registry exists because "per-tenant Keycloak realms mean many issuers," but this story's own `iss` claim is a single, exact, always-the-same Mobius STS issuer value — checking that single value against a many-row registry would be a permanent no-op. 3.7's design more plausibly means the `initiating_human`'s nested `act` claim's issuer (which per-tenant Keycloak realm authenticated that human) should be checked against 3.7's registry at mint time, but neither this story's claim table nor its AC says so. Do not build a check here until this is resolved with whoever owns the per-tenant-realm design — see the matching flag in 3.7.
- **AC:** every one of `tenant_id`/`world_id`/`capability_id`/`capability_version`/`action`/`resource` is populated only via the server-side Resolve call, never from a caller-supplied field, verified with a fuzz-the-request-body test that mutates each field and confirms the resulting claim is unaffected; a capability flagged (via PDP obligation `require_human_approval`) as requiring human delegation is denied when the `initiating_human`/outermost `act` claim is absent from the request; a 30–60s one-use-tier token presented from an mTLS identity different from the one recorded in its `cnf` claim is rejected at validation; a nested `act` delegation chain correctly orders outermost-as-current-actor / nested-as-prior-actor and is readable by the Breath Validator (2.5) for depth-limit enforcement; `intent_hash` in the minted token exactly matches the hash supplied by the calling workload or Human Approval Service, with no STS-side recomputation; token lifetime never exceeds the tier ceiling (2 min default / 10 min max / 60s high-risk) even under clock skew up to the 30-second allowance.

## API contract

Per constitution §0's API design gate (new control-plane surface) —
filled from `docs/standards/api-contract-template.md`. Covers the
primary `breath-authority` endpoint; the JWKS endpoint is a trivial,
unauthenticated, cacheable `GET` not repeated here.

| Field | This story's answer |
|---|---|
| API surface name | Mobius Security Token Service (STS) `breath-authority` API |
| Resource | A breath JWT (short-lived authorization token) |
| Kind | Command (mints a new, uniquely-`jti`'d credential every call — never idempotent-by-replay, see below) |
| Primary actor | Workload (mTLS-authenticated), optionally acting on behalf of a delegated human or prior agent in the `act` chain |
| Tenant boundary | Enforced via the server-side Resolve call (3.6) — `tenant_id`/`world_id` claims are never caller-supplied |
| Allowed states (valid source → target) | N/A — each call mints one new, independent token; no lifecycle on this resource beyond its own `exp`/one-use consumption (3.4) |
| Preconditions | Valid mTLS client cert; a PDP `allow` decision (3.2) for the requested action/resource/capability; if the capability's obligations include `require_human_approval`, a matching valid approval record (3.8) |
| Postconditions | A `SET jti:{jti} 1 EX {ttl} NX` registration in the replay store (3.4) |
| Idempotency rule | **Deliberately not idempotent** — every successful call mints a distinct token with a fresh `jti`, even for an identical request body; the caller (not this API) is responsible for not requesting a token it doesn't intend to use. A collision on `SET ... NX` (extremely unlikely `jti` reuse) is surfaced as a mint-time error, not silently retried |
| Synchronous result | The signed breath JWT, or a typed deny reflecting the failed precondition (PDP deny, missing/expired approval, missing `initiating_human` for a delegation-required capability) |
| Asynchronous events | A Chitra evidence event (Epic 7) on every mint, successful or denied |
| Failure modes | Deny-closed on any precondition failure — no partial token, no default-permissive fallback |
| Retry behavior | Safe to retry (each retry mints an independent new token); no dedup expected or attempted |
| Compensation behavior | None — an unwanted minted token expires naturally or is never presented; there is no "unmint" |
| Security policy | mTLS-authenticated caller identity only; `initiating_human`/delegation claims are carried, never trusted as the calling identity |
| Audit requirements | Every mint (success or deny) logged with `jti`, `capability_id`, `decision_id`, and (if present) `initiating_human.sub` |
| Observability fields | `jti`, `breath_id`, `policy_epoch`, tier (default/max/high-risk) |
| Version | Tracks the claim-set version this STS build issues |
| Extension points | None identified for launch — a new claim would be an addition to this same endpoint's response, not a new API |
| Non-goals | Does not evaluate policy (PDP's job, 3.2); does not resolve tenant/world (Resolve's job, 3.6); does not perform the atomic one-use consume (broker's job, 4.1) |

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
