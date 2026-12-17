---
story_id: "6.2"
epic: 6
title: "Queue/Kafka job-reference pattern with fresh authority per batch"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-6.2 — Queue/Kafka job-reference pattern with fresh authority per batch

- **Owner:** Backend Eng · **Points:** 8 · **Labels:** `epic-6`, `closes-SC-I3`, `closes-SC-F8`, `closes-MAP-27`, `depends-on-2.9`, `depends-on-0.8`
- **Design:** Change message payloads so they carry only a job reference, an intent hash, and non-secret context — never a breath token, credential, or other authority — closing the class of bug where enqueue-time authority sits in a queue for an unbounded delay before consumption. At consumption time, each Kafka consumer group calls the §5.2.6 non-mesh SDK (built in story 2.9) directly against the Breath Validator's `Check` gRPC API to request fresh breath authority for that specific message batch, authenticating with its workload-specific credential (e.g. a projected Kubernetes service-account token, since consumers typically run without an Envoy sidecar and Istio sidecar injection has known friction with Job-style workloads). This implements source-spec §9.4's "worker requests fresh authority at execution time" specifically for queued, potentially long-delayed work, and is the direct fix for trace T-05 and the second, currently-unenforced `node-relation-v2`/`NodeRelationCreationV2Consumer.java` write path flagged in §5.2.6/T-10 if that consumer is confirmed to trust queued messages rather than re-authorizing them. **This story is where story 0.8's spike answer lands** (resolved during Epic 6's grilling, 2026-08-13) — 0.8's own AC anticipated a new story being filed under Epic 2 or 9 for this remediation; it landed here instead, since it's the same Kafka-consumer re-authorization pattern this story already builds for every other consumer group.
- **AC:** a consumer that pulls a message whose enqueue-time context is stale still succeeds, because it independently requests fresh authority at execution rather than replaying any token attached at enqueue time (§25 t.39); a role or capability revoked after a message is enqueued but before it is consumed is enforced at consumption — the consumer's fresh-authority request is denied — rather than the stale grant being silently honored, directly closing trace T-05; a message payload inspected in transit (e.g. via topic dump) contains no breath token, secret, or credential, only job reference/intent hash/non-secret context; the `NodeRelationCreationV2Consumer` Kafka fallback path is confirmed to call the non-mesh SDK for re-authorization rather than trusting the queued write (or is remediated to do so), per story 0.8's spike finding.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
