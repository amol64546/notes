---
story_id: "2.5"
epic: 2
title: "EnvoyFilter-based PEPs: `jwt_authn` + `ext_authz` Breath Validator"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.5 — EnvoyFilter-based PEPs: `jwt_authn` + `ext_authz` Breath Validator

- **Owner:** Platform Eng + SecPlat Eng · **Points:** 13 · **Labels:** `epic-2`, `P0`, `critical`, `closes-SC-C2`, `closes-MAP-09`, `closes-MAP-10`, `depends-on-4.1`, `depends-on-3.4`
- **Design:** Two-filter chain per protected service, not one custom filter. Filter 1 is a `RequestAuthentication` CRD wrapping Envoy's native `jwt_authn`, configured with the STS as `issuer`, its `jwksUri`, and an exact (not wildcarded) `audiences` value per PEP (e.g. `mobius:execution-broker`) — this covers signature, algorithm, issuer, audience, and `exp`/`nbf`/`iat` correctly using Envoy's built-in logic. A companion `AuthorizationPolicy` requires `requestPrincipals` to be present (an `ALLOW` rule matching only validated JWT principals), which makes an unauthenticated request with no token at all rejected by the mesh itself via implicit deny, since `AuthorizationPolicy` defaults to deny-all once any ALLOW rule exists in the namespace. Filter 2 is an `EnvoyFilter` inserting `envoy.filters.http.ext_authz` at `SIDECAR_INBOUND` with `failure_mode_allow: false` (fail closed), calling the new Breath Validator gRPC service (implements Envoy's `CheckRequest`/`CheckResponse` protocol) which independently re-derives the caller's SPIFFE ID from the `x-forwarded-client-cert` header and compares it to the JWT `sub`, then checks tenant/world match against a fresh call to Resolve's output (3.6) and capability/action/resource match against the breath JWT's own claims (already resolved once, at mint time, by the PDP/STS — Resolve's own response shape, corrected during Epic 3's grilling pass on 2026-08-13, doesn't carry capability/resource at all), `policy_epoch` freshness, `intent_hash` match against a recomputed hash of the canonicalized request, and delegation depth/chain via the `act` claim. The one-use/replay check inside the Breath Validator is `EXISTS jti:{jti}` in Redis, against the key schema story 3.4 defines — a peek only, never a delete; it rejects fast on an already-consumed key for good UX, but the atomic delete happens exactly once, at the broker (story 4.1/§5.7.1) — if both layers deleted the same key, whichever ran first would cause the other to see a false replay on a legitimate first-time request, so this peek/consume split is a hard constraint, not a style choice.
- **AC:** a token valid for Broker A is rejected by Broker B; a token for Tenant A/World A cannot access Tenant B/World B; a token scoped to one capability/action/resource/connection cannot be substituted for another; a changed intent hash (request body altered after token issuance) requires fresh authorization and is rejected; a one-use token is rejected on a second or concurrent replay attempt, enforced at the broker via the peek/consume split (mesh-layer peek alone must not cause a false rejection of a legitimate concurrent first-use); authority is rejected after max age, policy-epoch revocation, capability disablement, or connection suspension; delegated authority is rejected if it exceeds its parent's scope or the maximum delegation depth; an unauthenticated request with no token is rejected by the mesh's `AuthorizationPolicy` before ever reaching the Breath Validator; "signature valid" alone, with one of the other checklist items failing, does not pass.

## API contract

Per constitution §0's API design gate (this is a new gRPC control-plane
surface, not reuse under ADR-0004's carve-out) — filled from
`docs/standards/api-contract-template.md`:

| Field | This story's answer |
|---|---|
| API surface name | Breath Validator `Check` API (implements Envoy's `ext_authz` `CheckRequest`/`CheckResponse` protocol) |
| Resource | An authorization decision for a single in-flight request |
| Kind | Query (side-effect-free at this layer — see idempotency rule) |
| Primary actor | Service (calling `EnvoyFilter`/`ext_authz`, on behalf of the mesh) |
| Tenant boundary | Enforced per-call: rejects if caller's tenant/world doesn't match Resolve's output for the target resource |
| Allowed states (valid source → target) | N/A — stateless per-call decision, no resource lifecycle |
| Preconditions | Valid JWT already passed `jwt_authn` (filter 1); SPIFFE ID present via `x-forwarded-client-cert`; Resolve's tenant/world output available (3.6 — capability/action/resource come from the JWT's own claims, not Resolve) |
| Postconditions | None at this layer — no state mutation. The one-use `jti` peek (`EXISTS jti:{jti}`) reads only, never deletes |
| Idempotency rule | This API is read-only/idempotent by design: it performs a peek-only check (`EXISTS jti:{jti}`), never the atomic delete. The atomic consume (`GETDEL`) happens exactly once, at the broker (story 4.1/§5.7.1) — if this layer also deleted the key, a concurrent legitimate first-use could see a false replay. This split is a hard constraint, not a style choice |
| Synchronous result | `CheckResponse`: `OK` (request may proceed) or `PERMISSION_DENIED` (with reason) |
| Asynchronous events | None emitted by this API itself |
| Failure modes | Non-recoverable per-call (deny and the caller must re-authenticate/re-request, not retry blindly) |
| Retry behavior | Caller (the `ext_authz` filter) does not retry on `PERMISSION_DENIED`; `failure_mode_allow: false` means an unreachable Breath Validator fails the request closed, not open |
| Compensation behavior | None — a denied request has no side effect to unwind |
| Security policy | Caller must already hold a JWT validated by filter 1 (issuer/audience/signature); this API independently re-derives SPIFFE ID from mTLS cert and cross-checks against the JWT `sub` |
| Audit requirements | Every deny should be logged with reason (signature/tenant/capability/policy-epoch/intent-hash/replay/delegation) for the evidence plane (Epic 7) to consume |
| Observability fields | Correlate via the request's existing trace ID; `jti` and `policy_epoch` should appear in the decision log for replay/epoch debugging |
| Version | Tracks the Breath JWT/Resolve output schema version it validates against |
| Extension points | None identified for launch — additional checks (e.g. new delegation-depth rules) would extend this same `Check` call, not add a new API |
| Non-goals | Does not perform the atomic one-use consume (broker's job, story 4.1); does not issue or refresh tokens (STS's job); does not resolve tenant/world (Resolve's job) |

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
