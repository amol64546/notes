---
story_id: "0.8"
epic: 0
title: "Spike: read `NodeRelationCreationV2Consumer.java`"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.8 — Spike: read `NodeRelationCreationV2Consumer.java`

- **Owner:** ACL Eng · **Points:** 2 · **Labels:** `epic-0`, `spike`, `blocks-2.9`, `blocks-6.2`, `closes-T-10`
- **Design:** Read `NodeRelationCreationV2Consumer.java`, the consumer for the `node-relation-v2` Kafka topic — the fallback path `mobius-acl-layer` uses when permission-graph writes (the `POST /v1/node-relation` synchronous path) fail. Determine whether the consumer re-runs authorization on the queued message at consume time, or trusts that the message reaching the topic implies it was already authorized. This matters because if it trusts the message, it is a second, currently-unenforced write path directly into the exact SpiceDB permission graph story/§6 is trying to make trustworthy — the same graph a header-spoofed identity could otherwise use to self-grant `gvault_read` on a `credentials`-typed object (MAP-15/T-03).
- **AC:** written answer states explicitly whether the consumer re-authorizes or trusts the queued message, citing the specific code read as evidence; **if it trusts the message, the remediation lands in story 6.2 (Epic 6's Kafka job-reference pattern), which already builds the exact non-mesh-SDK re-authorization mechanism this consumer needs** — updated during Epic 6's grilling (2026-08-13) from this story's original "file a new story under Epic 2 or Epic 9" instruction, since a dedicated new story would only have duplicated 6.2's own scope; 6.2 links back to this spike and to T-10; the answer is delivered with enough lead time that Epic 6 planning can account for it before that epic is marked done.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
