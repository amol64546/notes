---
story_id: "1.14"
epic: 1
title: "Realm configuration as code, with drift detection"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.14 — Realm configuration as code, with drift detection

- **Owner:** IAM Eng + SRE/DevOps · **Points:** 8 · **Labels:** `epic-1`, `closes-SC-L7`
- **Design:** No realm definition exists in version control today (SC-L7: "SEC-N-11: no realm definition in version control anywhere in the estate — drift undetectable"), so a backup restore or an undocumented console change can silently reintroduce a retired identity or a stale policy setting with no review and no detection. Manage realm configuration (clients, flows, session policy, required actions) as versioned config, exported via Keycloak's own export tooling or a Terraform/GitOps provider, and add a scheduled job that diffs live realm state against that versioned source of truth, alerting on drift.
- **AC:** a manual console change to a tracked realm setting (e.g. flipping `directAccessGrantsEnabled` back on for a client) is detected and alerted on within a defined window without a human noticing it first; the alert identifies the specific setting and client/realm that drifted, not just "drift detected somewhere"; a backup-restore drill (restoring an older realm snapshot) is followed by a drift-detection run that flags every retired identity or stale setting the restore silently reintroduced; the versioned realm config round-trips correctly (export → apply → re-export produces no diff), confirming the source of truth is reliable; this is verified to close SC-L7 specifically — the SEC-N-11 gap it cites no longer holds.

---

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
