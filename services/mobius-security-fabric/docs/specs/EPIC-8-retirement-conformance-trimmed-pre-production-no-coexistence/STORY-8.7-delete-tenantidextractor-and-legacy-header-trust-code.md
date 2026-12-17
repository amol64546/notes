---
story_id: "8.7"
epic: 8
title: "Delete `TenantIdExtractor` and legacy header-trust code"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-8.7 — Delete `TenantIdExtractor` and legacy header-trust code

- **Owner:** ACL Eng · **Points:** 3 · **Labels:** `epic-8`, `depends-2.7`
- **Design:** Companion decommission to story 2.7. Per spec §5.2.4, `acl-lib`'s `TenantIdExtractor` currently reads `tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId` (selected via the `requesterType` header's values `TENANT`, `TENANT_USER`, `CONSUMER`, `AGENT_TENANT`, `AGENT_USER`) directly off HTTP headers with zero verification against the caller's token, across all 88 files of `mobius-acl-layer` — today's mitigation strips only `tenantId` at the ingress gateway, leaving `tenantUserId` and in-mesh east-west spoofing wide open (MAP-08/T-02). Once verified-claim headers (e.g. `x-mobius-verified-tenant-id`, projected only by the trusted internal hop per §5.2.4) are live across every one of those 88 files, delete `TenantIdExtractor` entirely rather than leaving it present-but-unreferenced — an unreferenced-but-intact class is exactly the kind of landmine spec §5.1 warns about for `KCLoginServiceImpl`, and the same risk applies here.
- **AC:** a full-repo grep of `acl-layer` and `acl-lib` for the six raw identity headers (`tenantId`, `tenantUserId`, `agentTenantId`, `parentTenantId`, `requesterType`, `platformId`) and for the `TenantIdExtractor` class name returns zero matches; the class file itself is removed from the repository, not just de-referenced; a build of `mobius-acl-layer` succeeds with the class absent (proving nothing still depends on it); an attempted east-west call setting the raw headers directly (bypassing the trusted internal hop) is ignored/rejected rather than trusted, re-verified as a regression test for T-02.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `KCLoginServiceImpl` and `TenantIdExtractor` live in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read them directly from the `mobius-iam-service` repo, not here.
