---
story_id: "1.4"
epic: 1
title: "Dedicated production realms; lock `master` to admin + one scoped provisioning account"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.4 — Dedicated production realms; lock `master` to admin + one scoped provisioning account

- **Owner:** IAM Eng · **Points:** 5 · **Labels:** `epic-1`, `P0`, `closes-SC-A3`, `closes-F-03`, `depends-on-1.14`
- **Design:** `realm: t-{tenantId}` per tenant/agent-tenant, auto-created when a `Tenant`/`AgentTenant` entity is created upstream, holding that tenant's own product clients (per the Uma design: "products are created as clients inside the tenant's realm") — not centralized. `realm: platform` for cross-tenant machine clients, platform admin humans, and break-glass identities, with **no OIDC federation to tenant realms** — realms are isolated from each other, never federated. `master` gets exactly one narrowly-scoped realm-provisioning service account (`create-realm`/`manage-realm` only, on the realms it provisions), unavoidable because Keycloak's cross-realm management roles only exist on `master`-resident `<realm-name>-realm` clients; CI checks that no *other* client type is ever added under `master`.
- **AC:** application realm is operationally separate from the admin realm (§25 t.12), verified by an automated realm-audit script in CI; that script explicitly allow-lists the one provisioning service account (by client ID and its `create-realm`/`manage-realm` scope) and fails the build on any other client under `master`; creating a new tenant/agent-tenant upstream results in a `t-<tenantId>` realm being auto-provisioned end-to-end; an attempt to configure OIDC federation from a `t-<tenantId>` realm to `platform` or another tenant realm fails, confirming no federation path exists; story 1.14's drift-detection job, run after a backup-restore drill, is confirmed to flag any retired identity silently reintroduced under `master` — this story does not build a second, separate backup-restore-drill mechanism.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
