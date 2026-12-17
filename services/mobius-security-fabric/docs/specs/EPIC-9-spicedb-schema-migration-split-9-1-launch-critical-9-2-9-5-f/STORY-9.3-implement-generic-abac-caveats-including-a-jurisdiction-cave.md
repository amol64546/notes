---
story_id: "9.3"
epic: 9
title: "Implement `generic_abac` caveats, including a jurisdiction caveat [FAST-FOLLOW]"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-9.3 — Implement `generic_abac` caveats, including a jurisdiction caveat [FAST-FOLLOW]

- **Owner:** ACL Eng · **Points:** 8 · **Labels:** `epic-9`, `fast-follow`, `closes-T-07`
- **Design:** Per spec §6.1/§6.3 Step 3: the ACL README already documents `generic_abac` caveats (e.g. `relation gwrite: tenant_user with generic_abac`) as part of the design, but the deployed schema has zero caveats declared — this is a real discrepancy between documented intent and deployed reality that this story closes by treating the README as the target. Add the caveat definition and apply it to at least the risk-tiered resource types:
  ```zed
  caveat generic_abac(context map<any>, expected map<any>) {
    context.isSubset(expected)
  }
  definition dataverse {
    relation direct_read: tenant_user with generic_abac | tenant with generic_abac
    ...
  }
  ```
  Use this same caveat mechanism as the carrier for a jurisdiction caveat, evaluated against the Resolve service's (story 3.6) resolved `jurisdiction` attribute for cross-tenant grants on data-bearing resource types — the caveat's job is only to make the resolved jurisdiction attribute available for evaluation at check-time. The actual legal rule (which jurisdictions may grant to which) is authored and maintained in OPA/policy, not hardcoded into the `.zed` caveat body, so legal-rule changes don't require a schema migration.
- **AC:** a caveated relation (e.g. `direct_read: tenant_user with generic_abac`) is honored — permission check returns allowed — when the runtime context passed to `CheckPermission` satisfies the caveat's `isSubset` condition; the same relation correctly returns denied when the runtime context fails the condition (e.g. missing or mismatched jurisdiction key), tested with a specific failing context, not just an empty one; the jurisdiction caveat correctly sources its context value from Resolve's resolved `jurisdiction` attribute (story 3.6) rather than any caller-supplied field, consistent with the "resolved-not-caller-supplied" discipline used elsewhere in the spec (§5.0); a policy change in OPA (e.g. adding a new allowed jurisdiction pair) changes caveat evaluation outcomes without requiring a `.zed` schema redeploy; at least the risk-tiered data-bearing types identified in the audit have the caveat applied, not just `dataverse` as a pilot.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
