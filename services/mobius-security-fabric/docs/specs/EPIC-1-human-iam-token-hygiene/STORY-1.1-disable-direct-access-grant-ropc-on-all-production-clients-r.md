---
story_id: "1.1"
epic: 1
title: "Disable Direct Access Grant / ROPC on all production clients, retire both custom login endpoints"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.1 — Disable Direct Access Grant / ROPC on all production clients, retire both custom login endpoints

- **Owner:** IAM Eng · **Points:** 5 · **Labels:** `epic-1`, `P0`, `closes-SC-A1`, `closes-SC-A2`, `closes-F-01`, `closes-F-02`, `closes-SC-A5`
- **Design:** Set `directAccessGrantsEnabled: false` on every production Keycloak client (per the story 0.1 inventory) — the config flip that kills ROPC at `KeyCloakConfig:63` (SC-A1). Delete `mobius-iam-service`'s `POST /v2.0/login` and `POST /v3.0/login` in full: Swagger confirms both accept `userName`/`password`/`productId`/`provider`/`platformId`, and v3.0's "enhanced... with improved validation" language is not a protocol change, so it is not exempt. This retirement MUST delete `KCLoginServiceImpl` in full, not just stop routing to it — the class mutates the user record with a caller-supplied value that a protocol mapper later emits as a trusted claim (`KCLoginServiceImpl:517-518`, SC-A5); leaving it present but unreferenced is a landmine for the next endpoint wired to it. Also retire `POST /v1.0/login/refresh-token` and `/v1.0/refresh-token/login` (superseded by story 1.5's Keycloak-native rotation) and re-enable account lockout, currently disabled at `:192-200` (SC-A2 — a harvested password is otherwise replayable without rate limiting).
- **AC:** `grant_type=password` against every production Keycloak client returns HTTP 400; `POST /v2.0/login`, `/v3.0/login`, `/v1.0/login/refresh-token`, and `/v1.0/refresh-token/login` all return 404/410 (route removed), not 401/403 (route present but rejecting), confirming deletion rather than gating; a CI grep confirms `KCLoginServiceImpl` no longer exists anywhere in the codebase; account lockout is verified via a brute-force simulation that hits the configured threshold and confirms the account actually locks; no endpoint in `mobius-iam-service`'s Swagger accepts a raw `password` field after this ships, checked against the full story 0.1 inventory.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `KeyCloakConfig` (line 63) and `KCLoginServiceImpl` (lines 517-518) live in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read them directly from the `mobius-iam-service` repo, not here.
