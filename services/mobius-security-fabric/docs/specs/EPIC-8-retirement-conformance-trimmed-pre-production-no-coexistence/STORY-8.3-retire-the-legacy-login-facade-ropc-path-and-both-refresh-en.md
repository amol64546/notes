---
story_id: "8.3"
epic: 8
title: "Retire the legacy login facade, ROPC path, and both refresh endpoints"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-8.3 — Retire the legacy login facade, ROPC path, and both refresh endpoints

- **Owner:** IAM Eng · **Points:** 3 · **Labels:** `epic-8`
- **Design:** Retirement criteria to verify before cutover: every interactive client (browser, native CLI, constrained CLI) is confirmed using Authorization Code + PKCE or the Device Authorization Grant per spec §5.1's client-type table; no service receives raw passwords; all workloads carry an approved SPIFFE/workload identity; consequential surfaces require breath authority; provider credentials are brokered (never held by calling code); and signing keys remain remote (Web3Signer, never exportable). Verify `GET /realms/{realm}/protocol/openid-connect/auth` (browser/native) and `POST /v1/oauth/device/authorize` + `/v1/oauth/device/token` (constrained CLI) work end-to-end for every client class, and that Keycloak-native refresh with rotation/reuse detection is live, before touching the legacy endpoints. Per spec §5.1, this retirement MUST delete `KCLoginServiceImpl` in full (not just stop routing to it) — the class mutates the user record with a caller-supplied value that a protocol mapper later emits as a trusted claim (SC-A5), so a merely-unreferenced class is still a landmine for the next engineer who wires a new endpoint to it. There is no observation window: cut over directly for `POST /v2.0/login`, `POST /v3.0/login`, `POST /v1.0/login/refresh-token`, and `POST /v1.0/refresh-token/login` once verification passes.
- **AC:** Authorization Code + PKCE (browser, via the BFF) and Device Authorization Grant (constrained and native CLI) each complete a full successful login end-to-end in the target environment before any legacy endpoint is touched; Keycloak-native refresh with rotation and reuse detection is verified working for a real refresh cycle; `KCLoginServiceImpl` is deleted from the codebase (not feature-flagged off), confirmed by source/artifact inspection; there is no recorded time gap between "new path verified" and "old path removed" in the deployment history; a post-cutover attempt to call any of the four legacy endpoints fails (paired with story 8.5's decommission, which confirms 404 rather than a soft-disabled 403).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `KCLoginServiceImpl` lives in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read it directly from the `mobius-iam-service` repo, not here.
