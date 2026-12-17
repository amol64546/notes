---
story_id: "4.4"
epic: 4
title: "Broker shard: blockchain signing path"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-4.4 — Broker shard: blockchain signing path

- **Owner:** Chain Eng · **Points:** 8 · **Labels:** `epic-4`, `sharding`, `closes-SC-J1`, `depends-on-4.1`, `closes-MAP-24`
- **Design:** Deploy `mobius-broker-chain` as its own namespace/`ServiceAccount`/SPIFFE identity, resequenced to depend only on story 4.1's validation library landing — not 4.2, 4.3, 4.5, or 4.6 — so chain isolation ships independent of the other shards' timelines. This shard runs the §5.7.1 six-step validation and connection resolution as normal, but instead of calling a provider API directly, it hands the validated, unsigned intent (`chain_id`, `contract`, `function_selector`, `value`, `gas`, `nonce_policy`, `intent_hash`) to the Remote Signing Service (§5.11/6.7) over its own authenticated channel. This shard's Vault policy grants no read/write on any KMS/HSM signing key path — it is architecturally incapable of holding a private key, not merely disciplined not to request one.
- **AC:** the 4.2 isolation test applies — this shard cannot resolve an LLM or financial connection; static analysis of this shard's dependency graph and Vault policy confirms no code path or credential reference reaches a KMS/HSM signing key path; a runtime memory scan of a running instance under load confirms no private key material is ever resident in this shard's process memory; direct testing of this shard's `auth/cert` role against the KMS/HSM key paths in §5.8's inventory table returns denied; the handoff to the Remote Signing Service carries only unsigned intent fields, never raw signing bytes, verified by inspecting the actual payload sent.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
