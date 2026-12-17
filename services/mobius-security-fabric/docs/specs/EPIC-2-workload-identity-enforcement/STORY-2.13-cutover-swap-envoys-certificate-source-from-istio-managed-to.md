---
story_id: "2.13"
epic: 2
title: "Cutover: swap Envoy's certificate source from Istio-managed to SPIRE-issued"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.13 — Cutover: swap Envoy's certificate source from Istio-managed to SPIRE-issued

- **Owner:** Platform Eng · **Points:** 13 · **Labels:** `epic-2`, `spire-build`, `critical`, `depends-2.10`, `depends-2.11`, `depends-2.12`
- **Design:** **Unresolved, required before estimation:** choose one of two integration patterns — (a) point each Envoy sidecar's SDS configuration directly at the local SPIRE Agent's Workload API socket instead of `istiod`'s managed provisioning, or (b) configure SPIRE as Istio's upstream/external CA so `istiod` continues orchestrating cert lifecycle but signs against SPIRE's intermediate — and record the choice and its reasoning in a `## Verification` section before this story is estimated or implemented; the two patterns have different trust-boundary and rollback semantics, and the master spec itself still lists this as open. Either preserves every existing `PeerAuthentication`/`AuthorizationPolicy` untouched, since those operate on the SPIFFE ID string, not on which CA issued the cert — this is exactly why stories 2.1/2.12's byte-for-byte ID matching matters. Before any workload cuts over, establish dual-trust overlap: every verifier (sidecars, Vault's `auth/cert` trust bundle, the Breath Validator's trust config) adds SPIRE's root/intermediate to its trusted bundle first, mirroring the planned-overlap pattern used for JWKS key rotation (source spec §21.4). Roll out per-namespace, not big-bang, monitoring mTLS handshake failure rates at each step, and keep the Istio-CA path available as an immediate rollback throughout. Retire the interim Istio-CA trust root only after the full mesh has cut over and an observation window shows zero handshake failures attributable to the change — unlike Epic 8's endpoint retirements (which dropped observation windows entirely, since no live legacy traffic exists there), this cutover changes cert issuance for live mesh traffic, a materially different risk profile that warrants the window on its own merits.
- **AC:** zero `PeerAuthentication`/`AuthorizationPolicy`/Vault-policy/Capability-Registry changes are required at cutover time (confirmed by diffing those resources before/after); mTLS handshake failure rate stays at pre-cutover baseline throughout a full namespace-by-namespace rollout, monitored per namespace as it cuts over; an immediate rollback to the Istio-CA path is exercised and confirmed to work during the rollout (not just documented as an option); the interim Istio-CA trust root is retired only after a clean observation window with zero attributable handshake failures, and its retirement is a distinct, deliberate step, not silently bundled into the last namespace's cutover.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
