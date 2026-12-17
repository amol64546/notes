---
story_id: "8.5"
epic: 8
title: "Decommission `mobius-iam-service` legacy login/refresh endpoints"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-8.5 — Decommission `mobius-iam-service` legacy login/refresh endpoints

- **Owner:** IAM Eng · **Points:** 2 · **Labels:** `epic-8`
- **Design:** Once story 8.3 confirms the new Authorization Code + PKCE / Device Auth / Keycloak-native-refresh path works end-to-end for every client class, delete — not feature-flag, not return-403-disabled — the route handlers, controller methods, and any now-dead service-layer code for `POST /v2.0/login`, `POST /v3.0/login`, `POST /v1.0/login/refresh-token`, and `POST /v1.0/refresh-token/login`, including `KCLoginServiceImpl` per §5.1's explicit instruction to delete the class in full. Do this the same day 8.3's verification completes; per spec §7.3, neither service carries live production traffic yet, so there is no coexistence/observation-window requirement to wait out.
- **AC:** all four endpoints return HTTP 404 (route no longer exists), not 403 or a "disabled" response body; a route/binary inspection of the deployed artifact (e.g. Spring route registry dump or decompiled route table) confirms the handler code paths are absent, not merely unreachable; `KCLoginServiceImpl` is absent from the deployed artifact's class list; no remaining code (including tests, docs-as-code, or client SDKs) references the four retired paths; the decommission lands on the same deploy as or immediately following 8.3's cutover, with no multi-day gap.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `KCLoginServiceImpl` lives in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read it directly from the `mobius-iam-service` repo, not here.
