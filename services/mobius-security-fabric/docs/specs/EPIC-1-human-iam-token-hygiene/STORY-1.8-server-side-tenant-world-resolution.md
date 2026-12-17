---
story_id: "1.8"
epic: 1
title: "Server-side tenant/world resolution"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.8 — Server-side tenant/world resolution

- **Owner:** Backend Eng + Platform Eng · **Points:** 8 · **Labels:** `epic-1`, `P0`, `closes-SC-D1`, `closes-SC-D2`, `closes-SC-D4`, `closes-F-06`, `depends-on-2.7`, `depends-on-3.6`
- **Design:** This story wires `acl-layer` and downstream services to consume Resolve's authoritative `tenant_id`/`world_id` output and the verified-claim headers projected by the trusted internal hop — once story 2.7 has stripped the six raw headers (`tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId`, `requesterType`, `platformId`) at every inbound listener, ingress and `SIDECAR_INBOUND` alike. Today `acl-lib`'s `TenantIdExtractor`, used throughout all 88 files of `mobius-acl-layer`, reads those headers with zero verification against the caller's token (SC-D1); today's mitigation strips only `tenantId`, only at the gateway, so `tenantUserId` and the other four pass through untouched and any in-mesh workload can set all six on an east-west call bypassing the gateway entirely (SC-D2, SC-D4). This story is the consumption half — the sanitization itself is 2.7's job.
- **AC:** a cross-tenant negative test — valid Tenant A token with a header naming Tenant B — is rejected/ignored at the gateway edge; the identical negative test repeated via a direct in-mesh call that bypasses the gateway (the SC-D4 scenario) produces the same rejection; a request with all six raw headers spoofed but no corresponding verified claim is rejected regardless of path; a repo-wide check confirms `acl-layer`'s `TenantIdExtractor` no longer reads any of the six raw headers directly; a legitimate request with correct verified-claim headers resolves to the correct tenant/world via Resolve and succeeds, confirming the happy path still works.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `TenantIdExtractor` lives in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read it directly from the `mobius-iam-service` repo, not here.
