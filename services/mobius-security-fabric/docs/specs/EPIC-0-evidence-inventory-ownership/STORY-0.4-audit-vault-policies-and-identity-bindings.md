---
story_id: "0.4"
epic: 0
title: "Audit Vault policies and identity bindings"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.4 — Audit Vault policies and identity bindings

- **Owner:** Secrets Eng · **Points:** 3 · **Labels:** `epic-0`, `blocks-5.8`
- **Design:** Build a table of Vault policy → bound identity (auth method/role, e.g. `auth/cert` role) → path glob → capabilities (`read`/`write`/`rotate`/`policy-admin`). Evaluate every policy against the target model in spec §5.8: four distinct policies per secret class (write = Provisioning Controller only, read = broker scoped to its own shard, rotate = Provisioning Controller only, policy-admin = break-glass dual-control only), and the hard rule that a broker's secret-path binding must name only that broker's own SPIFFE identity — never a broad human group, a shared/non-workload service account, or anything derived from a SpiceDB `vault_read`/`vault_write` relation (the MAP-15/T-03 bypass the current flat schema permits, see §6). Any policy bound broadly today is exactly the kind of binding a `credentials`-typed SpiceDB grant could ride to a real secret before §6's migration and this Vault-side binding both ship.
- **AC:** every production Vault policy appears in the table with bound identity, path glob, and capability set, none uncategorized; any policy bound to a broad human group, a shared service account, or more than one SPIFFE identity is explicitly flagged non-compliant with the §5.8 hard-binding rule; flagged policies are handed to stories 5.1 and 5.8 as their starting worklist rather than merely noted; the audit explicitly checks and records whether any policy's effective access today depends on a SpiceDB relation rather than a Vault-native identity binding, since that's the specific bypass this story exists to surface.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
