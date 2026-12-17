---
story_id: "2.14"
epic: 2
title: "Default-deny `NetworkPolicy` per namespace"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.14 — Default-deny `NetworkPolicy` per namespace

- **Owner:** Platform Eng · **Points:** 5 · **Labels:** `epic-2`, `P0`, `closes-spec-§4.2`
- **Design:** Per spec §4.2, every namespace below MUST carry a default-deny `NetworkPolicy` with explicit allow rules only to the namespaces it legitimately talks to — a distinct control from `PeerAuthentication` STRICT (story 2.2), which authenticates a connection but does not restrict who may attempt one. Author one `NetworkPolicy` per namespace, derived from its documented interaction contract: `mobius-idp` (Keycloak, BFF — human-identity boundary, isolated from everything else); `mobius-resolve` (Resolve service — called by `mobius-control`'s PDP/STS, reads from `mobius-iam-service`'s internal API in `iam-system`); `mobius-control` (Capability Registry, PDP orchestrator, OPA, STS, Entitlement Service — calls `mobius-resolve`, `mobius-replay`, `mobius-secrets`, and is called by every PEP/broker namespace); `mobius-replay` (Redis one-use store — called only by `mobius-control`'s Breath Validator and by each broker shard at consume-time; must not share a namespace/failure domain with general caching); `mobius-secrets` (Vault, Credential Provisioning Controller — called by broker shards and `mobius-assets`); `mobius-broker-llm`, `mobius-broker-financial`, `mobius-broker-chain` (each broker shard — calls `mobius-secrets`, `mobius-replay`, `mobius-control`; shards do not talk to each other); `mobius-signing` (Web3Signer, KMS/HSM adapter — called only by `mobius-broker-chain`; smallest possible allowed-caller set); `mobius-assets` (non-API adapters — calls `mobius-control` and `mobius-secrets`); `mobius-approval` (Human Approval Service — human-facing, step-up boundary, called by `mobius-control`, distinct from the machine-to-machine path); `mobius-evidence` (Chitra — write-only inbound from every enforcement point, append-only); `acl-system` (existing `mobius-acl-layer`/`mobius-acl-web`, retained under current ownership through coexistence); `iam-system` (existing `mobius-iam-service`, retained with specific endpoints retired per §3/§7.1). Each policy's allow list must match this contract exactly — no namespace gets a blanket allow from "anything in the mesh."
- **AC:** a pod in an unrelated namespace (e.g. `mobius-broker-llm`) cannot open a connection to a namespace it has no documented contract with (e.g. `mobius-signing`), even before any application-layer auth runs — tested via a direct connection attempt from every namespace against every other namespace in the table above, confirming only documented edges succeed; a documented legitimate edge (e.g. `mobius-control` to `mobius-resolve`) continues to work after the policy is applied (no false-positive regression); `mobius-replay` and `mobius-signing` specifically are confirmed reachable only from their documented narrow caller set, not from the general mesh; the two existing namespaces (`acl-system`, `iam-system`) also carry default-deny policies consistent with their current, unchanged interaction pattern, not left unpoliced as "legacy."

---

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
