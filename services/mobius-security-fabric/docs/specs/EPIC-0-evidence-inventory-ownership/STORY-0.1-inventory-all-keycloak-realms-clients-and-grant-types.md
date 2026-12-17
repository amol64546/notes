---
story_id: "0.1"
epic: 0
title: "Inventory all Keycloak realms, clients, and grant types"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.1 — Inventory all Keycloak realms, clients, and grant types

- **Owner:** IAM Eng · **Points:** 3 · **Labels:** `epic-0`, `closes-SC-A1`, `closes-SC-A3`, `closes-SC-A6`
- **Design:** Enumerate every client in every realm in the production Keycloak instance via the Keycloak Admin REST API (`GET /admin/realms/{realm}/clients`); for each client capture `standardFlowEnabled`, `directAccessGrantsEnabled`, `serviceAccountsEnabled`, `implicitFlowEnabled`, redirect URIs, and role mappings, keyed by realm. Cross-reference the two known code-confirmed ROPC/offline-token sites — `KeyCloakConfig:63` (ROPC grant, SC-A1) and `KeyCloakConfig:42-55` (the admin client's password grant plus `offline_access` scope, i.e. a service identity holding a non-expiring refresh token, SC-A6) — against what the Admin API reports, so the table reflects both config flags and known code call sites. This inventory is the direct input to story 1.1 (which clients need `directAccessGrantsEnabled: false`) and story 1.4 (diffing today's realm layout against the target `master`/`platform`/`t-<tenantId>` topology), so it must be organized by realm, not just by client.
- **AC:** a repo-committed CSV (`docs/evidence/0.1-keycloak-realm-client-inventory.csv`) lists every production realm × client with columns for `standardFlowEnabled`, `directAccessGrantsEnabled`, `serviceAccountsEnabled`, redirect URIs, and role mappings, with zero clients from the Admin API left undocumented; a dedicated "uses ROPC: yes/no" column is set from `directAccessGrantsEnabled=true` and cross-checked against a codebase grep for `grant_type=password`; the `KeyCloakConfig:63` and `:42-55` call sites each have their own flagged row regardless of what the config flag shows; the `master` realm's client list is broken out separately since story 1.4 needs to know exactly what exists there before locking it down; SC-A6's offline-token pattern is called out explicitly, not folded silently into a generic "service account" row.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `KeyCloakConfig` (lines 42-55, 63) lives in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read it directly from the `mobius-iam-service` repo, not here.
