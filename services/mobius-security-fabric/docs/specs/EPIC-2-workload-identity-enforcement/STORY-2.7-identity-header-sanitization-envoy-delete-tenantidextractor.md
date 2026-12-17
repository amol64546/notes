---
story_id: "2.7"
epic: 2
title: "Identity-header sanitization (Envoy + delete `TenantIdExtractor`)"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.7 — Identity-header sanitization (Envoy + delete `TenantIdExtractor`)

- **Owner:** Platform Eng + ACL Eng · **Points:** 13 · **Labels:** `epic-2`, `P0`, `critical`, `closes-MAP-08`, `closes-MAP-31`, `closes-T-02`, `depends-on-3.6`
- **Design:** Root cause: `acl-lib`'s `TenantIdExtractor` reads `tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId` off HTTP headers keyed by a `requesterType` header (live values: `TENANT`, `TENANT_USER`, `CONSUMER`, `AGENT_TENANT`, `AGENT_USER`) with zero verification against the caller's token, across all 88 files of `mobius-acl-layer`; today's mitigation strips only `tenantId`, only at the ingress gateway, so `tenantUserId` passes through untouched and any in-mesh workload can set all six headers on an east-west call since the existing filter is `context: GATEWAY` only. This is compounded by a platform-level default (`ISTIO-SECURITY-2021-008`, `ISTIO-SECURITY-2024-006`; open issue `istio/istio#53402`): Envoy trusts private-IP sources as internal by default and does not sanitize their headers, so an application-level fix alone leaves the same failure mode reachable through a different door. Three mandatory controls, all required together: (1) platform level — configure `numTrustedProxies`/Envoy's `xff_num_trusted_hops` and `internal_address_config` so no IP range is trusted as internal by default; (2) header-stripping level — an `EnvoyFilter` strips all six identity headers (`tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId`, `requesterType`, `platformId`) on every inbound listener, both ingress and every sidecar's `SIDECAR_INBOUND` context, before routing; (3) application level — the trusted internal hop (sidecar or Breath Validator) projects verified claims from the breath JWT (resolved via Resolve, §5.0) into a header namespace the outside world cannot write (e.g. `x-mobius-verified-tenant-id`), and `acl-lib`'s `TenantIdExtractor` is deleted outright, not bypassed or feature-flagged off.
- **AC:** a cross-tenant header-substitution attempt (attacker sets `tenantId`/`tenantUserId` to a victim tenant) is rejected both at ingress and via a direct in-mesh call that bypasses the gateway entirely; a full-repo grep of `mobius-acl-layer` for the six raw header names (`tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId`, `requesterType`, `platformId`) returns zero remaining reads of them as trust inputs; the platform-level trusted-proxy setting is verified to not trust any private-IP range by default (config inspection, not just a passing test); a legitimate request carrying correctly-verified claims in the new `x-mobius-verified-*` namespace still resolves the right tenant (no functional regression).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `TenantIdExtractor` lives in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read it directly from the `mobius-iam-service` repo, not here.
