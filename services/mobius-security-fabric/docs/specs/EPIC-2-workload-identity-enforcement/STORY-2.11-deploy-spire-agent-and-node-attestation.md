---
story_id: "2.11"
epic: 2
title: "Deploy SPIRE Agent and node attestation"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.11 — Deploy SPIRE Agent and node attestation

- **Owner:** Platform Eng · **Points:** 5 · **Labels:** `epic-2`, `spire-build`, `parallel-with-epic-3`, `depends-on-2.1`
- **Design:** Deploy SPIRE Agent as a per-node DaemonSet (§4.3: one per eligible node, node-local, not independently scaled beyond node count), communicating with workloads over the local SPIFFE Workload API socket. Configure the node-attestation plugin appropriate to the infrastructure — `k8s_psat` at minimum for in-cluster nodes — and add a cloud-specific plugin (AWS IID, GCP IIT) or equivalent if bare-metal/VM workloads are in scope for this phase per story 2.1's scoping decision. A node that cannot pass node attestation must not be able to have any workload register against it, since node attestation is the foundation every subsequent workload-attestation selector (story 2.12) relies on for trust.
- **AC:** every eligible node in the cluster runs a healthy SPIRE Agent (verified via a fleet-wide health check, not a spot check); a node without a valid node-attestation result is confirmed unable to register any workload against SPIRE Agent's Workload API socket on that node; a newly-added node automatically receives a SPIRE Agent and successfully attests without manual intervention; an Agent restart/crash on a node does not leave existing workloads on that node without SVIDs beyond the expected re-attestation window.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
