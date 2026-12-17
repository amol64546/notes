---
story_id: "0.2"
epic: 0
title: "Decode and document every current token class"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.2 — Decode and document every current token class

- **Owner:** IAM Eng · **Points:** 2 · **Labels:** `epic-0`
- **Design:** Capture sanitized specimens — decoded header and claims JSON only, never signature material — for each of the three currently-issued token classes: access tokens (RS256, ~12h), refresh tokens (HS512, 24h), and admin/service tokens issued via the `KeyCloakConfig:42-55` password-grant + `offline_access` path. For each class, document every claim name, its type, and its observed value range or format (e.g. `sub`, `iss`, `aud`, `exp`, `tenantId`, role claims, any custom protocol-mapper-emitted claim). This doc is the baseline story 1.7 diffs against when designing negative tests — a claim never catalogued here can't be asserted against later — and the algorithm/lifetime findings feed directly into stories 1.5 (TTL) and 1.7 (algorithm allowlisting, given SC-B1/SC-B3 show nothing today verifies `alg` at all).
- **AC:** specimens are captured from a dedicated test/service account, never a real user or tenant session; the doc has one section per class (access/refresh/admin-service), each with algorithm, lifetime, and a claim table (name/type/example value); no raw signature material appears anywhere in the doc; the doc is reviewed against IAM Review findings F-01 through F-20 with an explicit yes/no per finding on whether that token class exhibits it; any claim discovered that isn't already named in the target token reference (spec §8) is flagged as a migration/mapping gap for story 1.7 and the protocol-mapper work in 5.1.

## Verification

Checked: no existing internal policy in `docs/constitution.md` or `docs/PROGRAM-RATIONALE.md` addresses specimen sourcing for evidence docs. Decided by data-minimization first principles — `sub`/`tenantId` claims are real identifiers even with signature material stripped, so capturing from a real session would put real customer data in a spec-repo doc with no operational need to. Resolved via grilling session 2026-08-12: dedicated test/service account only.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `KeyCloakConfig` (lines 42-55) lives in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read it directly from the `mobius-iam-service` repo, not here.
