---
story_id: "9.4"
epic: 9
title: "Gate whole-organization (`tenant`-as-subject) grants on sensitive types behind the jurisdiction caveat [FAST-FOLLOW]"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-9.4 — Gate whole-organization (`tenant`-as-subject) grants on sensitive types behind the jurisdiction caveat [FAST-FOLLOW]

- **Owner:** ACL Eng · **Points:** 5 · **Labels:** `epic-9`, `fast-follow`, `closes-T-07`
- **Design:** Per spec §6.3 Step 4: the `relation gread: tenant | tenant_user` pattern — where the subject of a grant can be an entire tenant, not just an individual user — is a deliberate, designed capability for genuine cross-tenant B2B collaboration (per the ACL README's example), not a bug, and must not be removed wholesale. For data-bearing resource types where cross-border data transfer is a real legal question, require story 9.3's `generic_abac`/jurisdiction caveat specifically on the `tenant`-typed subject of the grant (e.g. `relation gread: tenant with generic_abac | tenant_user`), so a whole-org grant is evaluated against jurisdiction context at check-time rather than recorded and honored unconditionally. Non-sensitive resource types (e.g. `notification`, `widgets`) explicitly keep the existing unconditional whole-org grant capability — this is a targeted gate on specific types, not a global policy change.
- **AC:** a whole-organization grant (`tenant`-typed subject) on a jurisdiction-sensitive dataverse across a modeled legal boundary (e.g. a jurisdiction pair that OPA policy marks as disallowed) is rejected at check-time, or requires an explicit override path if one is designed — this is the direct regression test for trace T-07; the same whole-org grant across a jurisdiction pair that OPA policy allows succeeds normally; a whole-org grant on a non-sensitive type (e.g. `notification`) succeeds unconditionally with no caveat evaluation, confirming the gate is scoped and not applied globally; an individual (`tenant_user`-typed subject) grant on the same sensitive type is unaffected by the jurisdiction caveat, confirming the gate targets the `tenant`-subject case specifically; the list of resource types this gate applies to is documented and matches the "data-bearing types where cross-border transfer is a real legal question" criterion from the audit, not an arbitrary subset.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
