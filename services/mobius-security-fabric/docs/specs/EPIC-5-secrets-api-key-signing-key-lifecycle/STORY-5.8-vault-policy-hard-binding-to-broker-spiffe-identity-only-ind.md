---
story_id: "5.8"
epic: 5
title: "Vault policy hard-binding to broker SPIFFE identity only, independent of ACL/SpiceDB"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.8 — Vault policy hard-binding to broker SPIFFE identity only, independent of ACL/SpiceDB

- **Owner:** Secrets Eng · **Points:** 8 · **Labels:** `epic-5`, `P0`, `critical`, `closes-MAP-15`, `closes-T-03`, `defense-in-depth-with-9.1`
- **Design:** Configure Vault's `auth/cert` binding for every broker secret path so the bound identity is the broker shard's own SPIFFE-derived mTLS certificate identity only — never derived from, or conditioned on, any SpiceDB relation. This must hold even though the current SpiceDB schema permits a `vault_read`/`vault_write` relation on a `credentials`-typed object (§6): that relation is a statement about the ACL system's model of the world and must never become an actual Vault credential grant. This is one of two independent controls closing the T-03 credential-exfiltration path — the other is §6's schema migration removing the grantable permission at the source — and this Vault-side binding must hold even before that migration ships.
- **AC:** a regression test directly replaying trace T-03's attack path — granting an arbitrary identity a `vault_read` relation on a `credentials` object in SpiceDB — confirms that identity still cannot obtain a Vault read, failing specifically at the `auth/cert` policy layer, not some other layer; the test is run against the system in its pre-§6-migration state (SpiceDB schema still permitting the relation) to prove the control holds independently of that migration's timing; the broker's own legitimate Vault read (its real SPIFFE identity against its own scoped paths) continues to succeed as the positive-path control; a proposed Vault policy that binds on anything other than the cert-derived SPIFFE identity (e.g. keyed to a SpiceDB lookup) is rejected in policy review/CI as violating this hard requirement.

---

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
