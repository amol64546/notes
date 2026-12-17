---
story_id: "3.6"
epic: 3
title: "Resolve Service"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.6 — Resolve Service

- **Owner:** SecPlat Eng · **Points:** 8 · **Labels:** `epic-3`, `closes-MAP-13`, `closes-T-07`, `closes-SC-A4`
- **Design:** `POST /security/v1/resolve` — request: `{workload_spiffe_id, raw_context: {platform_id, product_id, requester_type}}`; response: `{tenant_id: "tn_...", world_id: "wd_...", jurisdiction, resolution_source: "tenant_realm_directory@v14"}`. This is the **only** component permitted to produce an authoritative `tenant_id`/`world_id`/`jurisdiction` tuple — it owns the lookup logic that today is scattered across `tenant_realm`, `user_realm_directory`, and the `platformId → world_id` mapping. `raw_context` fields are explicitly untrusted hints (never trusted claims): the PDP orchestrator (3.2) calls Resolve first and evaluates policy only against Resolve's output, never against `raw_context` directly. **Fixed during grilling (2026-08-13) — removed from response:** an earlier draft of this response shape also carried `human_actor` and `capability_version`/`resource`. Dropped as out of scope for this service: `human_actor` is already owned end-to-end by the STS (3.3), which takes `initiating_human` directly from the BFF's request body — Resolve has no input field to derive a human actor from, and carrying a second, differently-sourced `human_actor` risked exactly the kind of divergent-source-of-truth bug this program keeps finding (per constitution §6). Likewise, `capability_version`/`resource` require a `capability_id` this service's request never carries — resolving *which* capability is being invoked, and its resource, is the calling workload's/PDP's job (3.2), not Resolve's; Resolve resolves identity/context (tenant, world, jurisdiction), not the capability being exercised. **Data access:** the underlying tables live in MongoDB, owned by `mobius-iam-service` — Resolve reads them via an internal API on that service, not a direct database connection (a direct DB read would couple Resolve to `mobius-iam-service`'s internal schema, and a synchronous call per request would put `mobius-iam-service` on the hot path of every breath-authority request). Resolve maintains a local cache, invalidated by Kafka events on the `iam.realm.*`/`tenant.*` topics. `jurisdiction` is carried as a resolved attribute — load-bearing for the SpiceDB caveat work (§6) later, though Resolve itself makes no legal judgment, only surfaces the fact for OPA/SpiceDB caveats to apply policy against.
- **AC:** a request whose `raw_context.platform_id` is engineered to select a different tenant's `world_id` resolves to the *calling workload's own* authoritative tenant/world, not the requested one — a direct regression test reproducing the current system's platformId-spoofing defect and confirming it does not carry over (also the direct fix for SC-A4); the PDP orchestrator's policy evaluation is verified to never read `raw_context` fields directly, only Resolve's output; a Kafka event on `iam.realm.*` or `tenant.*` invalidates Resolve's local cache and a subsequent request reflects the updated `mobius-iam-service` data without a service restart; a `mobius-iam-service` outage or timeout on the internal API results in Resolve failing the request (not silently falling back to serving stale or unresolved data) in a way the PDP treats as `deny`; `resolution_source` in the response correctly identifies the backing dataset/version used, for audit traceability; the response contains only `tenant_id`/`world_id`/`jurisdiction`/`resolution_source` — a contract test fails if `human_actor`, `capability_version`, or `resource` ever reappear in the response shape.

## API contract

Per constitution §0's API design gate (new control-plane surface) —
filled from `docs/standards/api-contract-template.md`:

| Field | This story's answer |
|---|---|
| API surface name | Resolve API |
| Resource | An authoritative `(tenant_id, world_id, jurisdiction)` tuple for a calling workload |
| Kind | Query (side-effect-free) |
| Primary actor | Service (called by the PDP orchestrator, 3.2, and the STS, 3.3) |
| Tenant boundary | This endpoint *produces* the tenant boundary — it has none to enforce on itself beyond authenticating that `workload_spiffe_id` matches the mTLS-verified caller |
| Allowed states (valid source → target) | N/A — stateless per-call lookup |
| Preconditions | Caller is an authenticated internal service; `mobius-iam-service`'s internal API is reachable (or Resolve's local cache is warm) |
| Postconditions | None — read-only |
| Idempotency rule | Idempotent by construction — identical input yields identical output until the underlying `mobius-iam-service` data changes |
| Synchronous result | `{tenant_id, world_id, jurisdiction, resolution_source}` or a failure (never a partial/stale/default result) |
| Asynchronous events | None emitted by this API itself |
| Failure modes | `mobius-iam-service` outage/timeout → this call fails outright (no stale-cache fallback beyond the Kafka-invalidated cache's normal freshness), which the PDP treats as `deny` |
| Retry behavior | Safe to retry — read-only |
| Compensation behavior | None |
| Security policy | Internal-service-only; never called directly by an external/tenant-facing client |
| Audit requirements | `resolution_source` in every response for traceability of which dataset/version answered the call |
| Observability fields | `workload_spiffe_id`, cache hit/miss, `resolution_source` |
| Version | Tracks the `mobius-iam-service` schema/dataset version via `resolution_source` |
| Extension points | None identified for launch |
| Non-goals | Does not resolve `human_actor` (STS's job, 3.3, from the BFF-supplied `initiating_human`); does not resolve `capability_id`/`capability_version`/`resource` (caller's/PDP's job, 3.2) — removed from this story's response shape during grilling, see Design above |

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
