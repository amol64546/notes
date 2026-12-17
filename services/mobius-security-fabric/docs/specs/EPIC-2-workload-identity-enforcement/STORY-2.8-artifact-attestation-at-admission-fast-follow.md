---
story_id: "2.8"
epic: 2
title: "Artifact attestation at admission [FAST-FOLLOW]"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.8 — Artifact attestation at admission [FAST-FOLLOW]

- **Owner:** Platform Eng · **Points:** 8 · **Labels:** `epic-2`, `fast-follow`, `closes-MAP-11`, `closes-T-06`, `depends-on-3.2`
- **Design:** Compensating control for the gap in §5.2.1: Istio's (and later SPIRE's) identity binds to a deployment slot — the `ServiceAccount` — not to the code actually running in the pod, so any pod scheduled under an approved `ServiceAccount` inherits its identity regardless of the binary inside it. Close this with admission-time enforcement: a Kubernetes admission webhook, or a policy engine such as Kyverno/OPA Gatekeeper (reusing the OPA investment already made for story 3.2/§5.4), that verifies the image signature against a trusted signer and pins the image digest against a signed, reviewed provenance record before the pod is scheduled, rejecting unsigned or unreviewed images outright. This defends specifically against a compromised CI pipeline deploying a different binary under an already-approved `ServiceAccount` — a real but lower-urgency supply-chain/insider-threat scenario, which is why it is scoped as fast-follow rather than launch-blocking, and it remains useful regardless of whether the workload's identity comes from Istio or (post-2.13) SPIRE.
- **AC:** a deploy attempt with an unsigned image is rejected at admission, even under an already-approved `ServiceAccount`; a deploy attempt with a signed image whose digest doesn't match its reviewed provenance record is rejected at admission; a deploy with a signed, digest-matching, reviewed image succeeds normally (no false-positive regression); the webhook/policy engine fails closed (an unreachable signer/registry blocks scheduling rather than defaulting to allow).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
