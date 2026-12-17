---
story_id: "7.4"
epic: 7
title: "Blockchain checkpoint anchoring (optional)"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-7.4 — Blockchain checkpoint anchoring (optional)

- **Owner:** Chain Eng · **Points:** 3 · **Labels:** `epic-7`, `optional`
- **Design:** On a periodic schedule, compute a Merkle root over the current window of hash-chained Chitra events and anchor only that root on-chain via a transaction through the Remote Signing Service (§5.11/§6.7) — never the event content itself, keeping raw evidence (including any tenant-identifying or resource-identifying fields) off any public or shared ledger. Each checkpoint transaction records which range of `event_hash` values it covers so any later event can be checked against the correct checkpoint.
- **AC:** a checkpoint transaction anchors a Merkle root and a reference to the event range it covers, with no event field content included in the on-chain payload; altering any off-chain event within a checkpointed range after that checkpoint is anchored causes a recomputed Merkle root over that range to no longer match the anchored root, making the tamper detectable; an event outside the checkpointed range is unaffected by that checkpoint's verification; verification can be performed by an independent party using only the on-chain root and the off-chain event set, without needing write access to the evidence store.

---

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
