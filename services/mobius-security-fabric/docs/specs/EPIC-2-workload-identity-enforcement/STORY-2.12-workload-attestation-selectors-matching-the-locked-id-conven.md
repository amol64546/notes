---
story_id: "2.12"
epic: 2
title: "Workload attestation selectors matching the locked ID convention"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.12 — Workload attestation selectors matching the locked ID convention

- **Owner:** Platform Eng · **Points:** 8 · **Labels:** `epic-2`, `spire-build`, `parallel-with-epic-3`, `depends-2.1`, `depends-on-2.4`
- **Design:** Author SPIRE registration entries with workload-attestation selectors (namespace + `ServiceAccount`, matching the `k8s_psat`/node-attestation identity from story 2.11) such that the resulting SPIFFE ID is byte-identical to what Istio issues today for the same workload — `spiffe://prod.mobius.internal/ns/<namespace>/sa/<service-account>`, per the convention locked in story 2.1. This is the hard constraint that makes story 2.13's cutover a pure infrastructure/config change: every `PeerAuthentication`, `AuthorizationPolicy`, Vault policy, and Capability Registry `approved_workloads` entry that already keys off this SPIFFE ID string continues to match without modification. Extend the registration reconciler from story 2.4 so it emits SPIRE registration entries from the exact same deployment-manifest source of truth it already uses to keep Istio and the Capability Registry in sync — this prevents Istio's and SPIRE's views of "what identity does this workload have" from drifting apart during the parallel-build period.
- **AC:** for a representative sample of workloads across every namespace in §4.2, an automated test confirms the SPIFFE ID SPIRE would issue is byte-for-byte identical to the SPIFFE ID Istio currently issues for the same workload; a newly-deployed workload automatically gets a matching SPIRE registration entry emitted by the extended reconciler, with no manual registration step; a workload's registration entry is confirmed to be revoked/updated automatically when its deployment manifest's namespace or `ServiceAccount` changes; a mismatch (SPIRE ID differs from Istio ID for the same workload) is caught by the reconciler's drift-detection before it reaches production, not discovered manually at cutover time.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
