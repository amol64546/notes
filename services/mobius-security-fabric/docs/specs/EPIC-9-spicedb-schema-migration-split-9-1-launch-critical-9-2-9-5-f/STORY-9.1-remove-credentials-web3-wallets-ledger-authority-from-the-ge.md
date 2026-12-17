---
story_id: "9.1"
epic: 9
title: "Remove `credentials`/`web3_wallets`/`ledger`/`authority` from the generic 7-permission template"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-9.1 — Remove `credentials`/`web3_wallets`/`ledger`/`authority` from the generic 7-permission template

- **Owner:** ACL Eng · **Points:** 8 · **Labels:** `epic-9`, `P0`, `critical`, `closes-MAP-15`, `closes-T-03`
- **Design:** Per spec §6.1/§6.3 Step 1: today all 65 resource types in `mobius-aclweb/src/main/resources/spicedb-schema.zed` (1113 lines), including `credentials`, `web3_wallets`, `ledger`, and `authority`, share an identical 7-permission template (`gread`/`read`, `gwrite`/`write`, `gexecute`/`execute`, `gapproval`/`approval`, `gdecrypt`/`decrypt`, `gvault_read`/`vault_read`, `gvault_write`/`vault_write`), each permission a 1:1 alias of its relation — meaning `vault_read`/`vault_write` on these four types is an ordinary grantable permission reachable via the same `POST /v1/node-relation` API as `notification` or `widgets`. Redefine these four types (and any other type whose "access" means obtaining real credential or signing capability) with no relation or permission that maps to actual secret-material access at all. Any `vault_read`/`vault_write`-shaped question about them is answered exclusively by story 5.8's Vault `auth/cert` policy binding, which names only the broker's own SPIFFE identity — SpiceDB is removed from that decision path for these four types by construction, not by convention. A separate, low-risk metadata-visibility permission set (e.g. "does this user know this connection exists / see its non-secret description") may remain on these types since it carries no secret-material exposure.
- **AC:** the redefined `credentials`, `web3_wallets`, `ledger`, and `authority` schema definitions contain no relation or permission through which any enforcement point can resolve to secret-material access; a direct test that attempts to recreate trace T-03's grant — call `POST /v1/node-relation` to grant `gvault_read`/`vault_read` on a `credentials`-typed object to an arbitrary identity, exactly as MAP-15/T-03 describes — either fails outright (relation/permission doesn't exist in the new schema) or, if some relation is still nominally creatable, is confirmed to have zero effect on actual Vault access when tested against the broker; the retained metadata-visibility permission set (if implemented) is verified to expose only non-secret descriptive fields, never a value derivable into a credential; existing relations under the old template for these four types are identified for cleanup ahead of story 9.5's shadow cutover; the change is deployed and confirmed live before Epic 9's P0 items are marked done, independent of whether §5.8's Vault binding (story 5.8) has also shipped, since each control closes MAP-15/T-03 independently.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
