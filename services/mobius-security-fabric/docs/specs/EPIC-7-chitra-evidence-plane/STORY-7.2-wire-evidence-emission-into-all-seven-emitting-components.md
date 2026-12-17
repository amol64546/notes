---
story_id: "7.2"
epic: 7
title: "Wire evidence emission into all seven emitting components"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-7.2 — Wire evidence emission into all seven emitting components

- **Owner:** SecPlat Eng, Secrets Eng, Chain Eng, IAM Eng (each instruments their own component) · **Points:** 8 · **Labels:** `epic-7`, `closes-MAP-29`
- **Design:** Instrument each of the seven mandatory emitters to write a Chitra event (§7.1's schema) per decision/execution: the STS, the PDP orchestrator, the Breath Validator (mesh-layer PEP), the Broker (all three shards independently, per their separate deployments), the Credential Provisioning Controller, the Remote Signing Service, and the BFF/Keycloak authentication layer — the last one specifically covering login, MFA step-up, session revocation, and logout, not just the machine-to-machine control plane. Each component's owning team instruments their own service against the shared schema and hash-chaining contract rather than a central team retrofitting events after the fact, since only the owning team has the context to populate fields like `resource_hash` and `evidence_profile` correctly.
- **AC:** a single end-to-end breath (from PDP decision through STS token mint through broker execution) produces evidence events from every component it actually touches, all correlated and queryable by that breath's `breath_id`; a login event from the BFF/Keycloak layer is independently queryable and correlates to the specific sessions and breaths it subsequently authorized; an MFA step-up event and a session-revocation event are each emitted and queryable in isolation from the login event that preceded them; a broker-shard event correctly identifies which of the three shards handled the request; the end-to-end trace test demonstrates a fully correlated evidence chain across all seven emitting components for one breath.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
