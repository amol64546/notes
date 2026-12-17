---
story_id: "0.6"
epic: 0
title: "Produce as-built data-flow / trust-boundary diagram"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.6 — Produce as-built data-flow / trust-boundary diagram

- **Owner:** Platform Eng · **Points:** 5 · **Labels:** `epic-0`
- **Design:** Reverse-engineer the current system's actual trust boundaries from code — the same evidentiary standard the spec itself uses (e.g. §6.1's SpiceDB schema section is a direct 1113-line file read, not a description). Anchor each boundary/flow to a specific citation where one exists: the `TenantIdExtractor` header-trust boundary (SC-D1/SC-D2/SC-D4), the ROPC/admin-password-grant boundary (SC-A1/SC-A3/SC-A6), and the unauthenticated SpiceDB `node-relation` write path (MAP-15/T-03). Present this as a before/after pair alongside the target-state diagram (spec §4's namespace/trust-domain topology, §5's component diagrams) so a reviewer can see exactly which boundary each new component replaces.
- **AC:** the as-built diagram shows every trust-boundary crossing referenced elsewhere in this plan by an SC-XX/MAP-XX citation, with the citation labeled on the diagram; each boundary is traceable to a specific code location (file/line), not solely to the OSIB or 50-Agents docs; the before/after layout gives every target-state component a visible corresponding as-built boundary it replaces; the chief architect signs off in writing that the as-built half is accurate before it's used as a baseline for any Epic 2+ design review.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

**Pre-migration note:** `TenantIdExtractor` lives in `mobius-iam-service`, not yet migrated into this repo — see `docs/migration/SERVICE-MIGRATION-PLAN.md`. Until that runs, read it directly from the `mobius-iam-service` repo, not here.
