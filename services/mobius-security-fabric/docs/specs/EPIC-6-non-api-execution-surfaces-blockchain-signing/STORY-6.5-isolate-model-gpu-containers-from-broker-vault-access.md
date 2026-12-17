---
story_id: "6.5"
epic: 6
title: "Isolate model/GPU containers from broker/vault access"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-6.5 — Isolate model/GPU containers from broker/vault access

- **Owner:** Backend Eng · **Points:** 5 · **Labels:** `epic-6`, `closes-SC-I7`, `closes-SC-I8`, `closes-SC-G1`
- **Design:** Issue a separate SVID per GPU/batch job (not a shared model-tier identity), and enforce broker/Vault isolation as an active deny rather than the mere absence of a grant: apply a `NetworkPolicy` blocking network paths to the broker and Vault from model/GPU pods, and ensure no Vault policy binding exists for those SPIFFE identities at all (per §5.8's cert-auth binding, which names identities explicitly rather than inferring access from a relation-graph grant). This closes the case where a compromised or misconfigured model container could otherwise reach broker or Vault endpoints simply because nothing explicitly blocked it.
- **AC:** a model/GPU container attempting a network connection to the broker or Vault endpoint is blocked by `NetworkPolicy` at the network layer, independent of any application-level check; a model/GPU SPIFFE identity presented to Vault's `auth/cert` endpoint is rejected because no policy binds that identity, not merely because it wasn't granted a specific path; two GPU batch jobs running concurrently hold distinct SVIDs, verifiable by inspecting their mTLS certificates; a model container's Vault/broker access attempt is denied by active policy, not passive absence of grant, confirmed by a dedicated denial test.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
