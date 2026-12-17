---
story_id: "0.3"
epic: 0
title: "Inventory external provider connections and credential storage"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.3 — Inventory external provider connections and credential storage

- **Owner:** Secrets Eng · **Points:** 5 · **Labels:** `epic-0`, `closes-SC-G2`, `closes-SC-G5`, `closes-SC-G6`, `closes-SC-G8`
- **Design:** Enumerate every third-party integration in production, regardless of which future broker shard it will land in (LLM/API, financial/payment, blockchain-signing). For each, record current secret storage location — explicitly noting whether it's Vault at a path resembling the target convention `secret/mobius/{environment}/{connection_class}/{provider_account}/{connection_id}/{version}` or something else entirely — last rotation date, and owning team. Specifically check for the already-confirmed live exposure at `secret/data/engagements/*/credentials` (end-user passwords stored recoverably and read back by application code, SC-G2), and look for secret material embedded in K-object/graph/queue/ledger records (SC-G5) and surviving in backups/snapshots/replicas (SC-G8, aggravated by SC-G2 since the password store is in every backup taken), and sprayed into environment variables across general agent processes — check K8s pod specs/deployment manifests, CI/CD variable stores, and running agent process environments (SC-G6). This same pass doubles as the evidence-gathering for story 0.9's inbound-webhook question — no separate discovery mechanism is needed.
- **AC:** doc lists every production third-party connection with its storage location, last rotation date, and owning team, with zero connections uncategorized; any connection whose secret lives outside Vault, or inside Vault with recoverable/plaintext-readback semantics like the `engagements/*/credentials` path, is flagged P0 and filed into Epic 5; the doc explicitly answers whether secret material was found embedded in K-object/graph/queue/ledger persistence (SC-G5), whether backups/snapshots retain recoverable secret material (SC-G8), and whether any provider credential was found in an environment variable, K8s manifest, or CI/CD variable store (SC-G6); the inbound-webhook yes/no required by story 0.9 is answered as a byproduct of this pass and handed to 0.9's owner with evidence.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
