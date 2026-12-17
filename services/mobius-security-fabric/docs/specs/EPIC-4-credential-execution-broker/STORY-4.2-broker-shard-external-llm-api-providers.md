---
story_id: "4.2"
epic: 4
title: "Broker shard: external LLM/API providers"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-4.2 — Broker shard: external LLM/API providers

- **Owner:** SecPlat Eng · **Points:** 8 · **Labels:** `epic-4`, `sharding`, `closes-MAP-24`, `depends-on-4.1`
- **Design:** Deploy `mobius-broker-llm` as its own namespace with its own `ServiceAccount`/SPIFFE identity, its own Vault `auth/cert` role and policy scoped only to the `connection_class` values it legitimately serves (e.g. `oauth2-client-credentials`, `api-key-brokered`, per §5.8's HCL template — never a wildcard across all classes), and a default-deny `NetworkPolicy` with `PeerAuthentication: STRICT`. It shares the §5.7.1 validation library but runs as an independently deployed process from the financial and chain shards, with no shared runtime or Vault token between them.
- **AC:** a request whose `connection_id` resolves to a financial-provider or blockchain-signing connection is denied at Vault credential resolution because this shard's `auth/cert` role has no read capability on that connection's path — not merely blocked by application logic; `NetworkPolicy` egress from this namespace toward `mobius-broker-financial`/`mobius-broker-chain`'s Vault paths is denied at the network layer as an independent second control; this shard's resolution of an in-scope LLM/API connection succeeds end-to-end as the positive-path control.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
