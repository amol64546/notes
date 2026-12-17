---
story_id: "5.1"
epic: 5
title: "Reconfigure Vault policies to bind workload SPIFFE identity"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.1 — Reconfigure Vault policies to bind workload SPIFFE identity

- **Owner:** Secrets Eng · **Points:** 8 · **Labels:** `epic-5`, `P0`, `closes-SC-G2-containment`
- **Design:** Adopt the Vault path convention `secret/mobius/{environment}/{connection_class}/{provider_account}/{connection_id}/{version}` (e.g. `secret/mobius/prod/oauth2-client-credentials/acct_7f3a/cn_8b22/v3`), partitioning by environment, connection class, provider account, connection, and version. Bind every read policy via `auth/cert` to a specific workload's SPIFFE-derived mTLS certificate — a broker shard's own narrow role, scoped per §5.8's HCL template to only the `connection_class` values that shard legitimately serves — never to broad human groups or a wildcard across classes. Implement four distinct policies per secret class: write (Provisioning Controller only), read (broker, scoped to its own shard), rotate (Provisioning Controller only), and policy-admin (break-glass only, requiring dual control for any change).
- **AC:** a Vault policy lookup for an unrelated workload's SPIFFE identity (e.g. `mobius-broker-financial`'s cert presented against `mobius-broker-llm`'s path) is denied, per §25 t.26; a broker shard's read policy denies a `connection_class` it isn't scoped to (e.g. broker-llm attempting a class reserved for another shard); a write or rotate attempt using the broker's read-only role is denied; a policy-admin change attempted by a single actor without a second approver is denied, enforcing dual control; the in-scope shard's read against its own `connection_class`/`provider_account`/`connection_id` path succeeds as the positive-path control.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
