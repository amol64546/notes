---
story_id: "2.4"
epic: 2
title: "Registration reconciler tying workload selectors to the Capability Registry"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.4 — Registration reconciler tying workload selectors to the Capability Registry

- **Owner:** Platform Eng · **Points:** 8 · **Labels:** `epic-2`, `closes-SC-E2`, `depends-on-3.1`
- **Design:** Build a controller that watches deployment manifests (namespace + `ServiceAccount` per workload) and cross-checks each workload's resulting identity against the Capability Registry's `approved_workloads` JSONB column (`[{spiffe_id, artifact_policy}]`, story 3.1's `capabilities` table) for the capability(ies) it's meant to serve, alerting or blocking on drift — e.g. a deployment running under a `ServiceAccount` whose SPIFFE ID isn't listed in any active capability's `approved_workloads`. This is the same source-of-truth mechanism story 2.1 relies on to enforce the "one identity per pod, no shared-process agents" constraint, and story 2.12 extends it to additionally emit SPIRE registration entries so Istio and SPIRE can never drift apart during the parallel-build period. Reconciliation should run continuously (not just at deploy time) so that a manifest changed out-of-band (e.g. via `kubectl edit`) is still caught.
- **AC:** a deployment manifest naming a namespace/service-account combination not present in any capability's `approved_workloads` list is blocked or triggers an alert before (or immediately after) it can serve traffic; a workload running under an image digest not matching its capability's `artifact_policy` is flagged; drift introduced by an out-of-band manifest edit (not through the normal deploy path) is detected within the reconciler's poll interval; a valid, approved workload is not falsely flagged (no false-positive regression test).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
