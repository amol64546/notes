---
story_id: "9.2"
epic: 9
title: "Implement computed permissions with traversals for ownership/hierarchy resource types [FAST-FOLLOW]"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-9.2 — Implement computed permissions with traversals for ownership/hierarchy resource types [FAST-FOLLOW]

- **Owner:** ACL Eng · **Points:** 13 · **Labels:** `epic-9`, `fast-follow`
- **Design:** Per spec §6.3 Step 2, replace the flat 1:1 alias pattern with real arrow-traversal permissions for resource types with a genuine ownership/hierarchy relationship — `dataverse`, `workflow`, `cohorts`, and other similarly-structured types identified during the audit. Reference shape from the spec:
  ```zed
  definition dataverse {
    relation owner: tenant_user
    relation parent: dataverse
    relation direct_read: tenant_user | tenant
    permission read = direct_read + owner + parent->read
  }
  ```
  i.e. `read` is a union of a direct grant, ownership, and a `->` traversal to the parent's own `read` permission, so a child resource inherits access transitively through its hierarchy without a separate relation having to be written for every descendant. Apply the same pattern (`write`, `execute`, etc., as applicable) consistently across each identified type rather than one-off per type. This is the capability that makes SpiceDB worth having over a flat relational ACL table — do the audit of which of the 65 types actually have a real parent/owner relationship before writing definitions, so the pattern isn't applied to types (like the now-restricted secrets types from 9.1) where it doesn't belong.
- **AC:** a permission check (`CheckPermission`) on a child resource (e.g. a `dataverse` with no direct grant of its own) correctly resolves to allowed when its `parent` has granted the equivalent permission, verified via the `parent->read` traversal — a capability the current flat schema cannot demonstrate at all; a permission check on a child resource whose parent has revoked/never had the permission correctly resolves to denied; direct `owner` relation grants `read` even with no `parent` chain; multi-level hierarchies (grandparent → parent → child) resolve correctly through more than one traversal hop; the traversal pattern is applied to all identified ownership/hierarchy types (`dataverse`, `workflow`, `cohorts`, plus any others found in the audit), not just one pilot type; none of story 9.1's secret-adjacent types (`credentials`, `web3_wallets`, `ledger`, `authority`) receive a traversal permission that could reach vault-adjacent access.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
