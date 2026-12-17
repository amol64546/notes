---
story_id: "2.9"
epic: 2
title: "Non-mesh enforcement SDK"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.9 — Non-mesh enforcement SDK

- **Owner:** Platform Eng + Backend Eng · **Points:** 8 · **Labels:** `epic-2`, `closes-MAP-12`, `closes-MAP-27`, `closes-T-05`, `closes-T-10`, `depends-on-2.5`
- **Design:** Anything without an Envoy sidecar has no `EnvoyFilter`-based enforcement point at all: Kafka consumers, Kubernetes `Job`s (which have real, documented friction with Istio sidecar injection — the sidecar container doesn't exit when the Job's main container completes, so `Job`s are frequently run un-meshed), cron, and CI runners. Build a lightweight client SDK, matching the ACL/IAM services' existing stack, that wraps direct gRPC calls to the Breath Validator's `Check` API — the exact same logic the `ext_authz` filter calls in story 2.5, exposed as a library any workload can call regardless of sidecar presence. Non-mesh workloads authenticate to the Breath Validator using a workload-appropriate credential (e.g. a Kubernetes projected service-account token for in-cluster non-sidecar workloads) instead of mTLS-via-sidecar. This story also resolves story 0.8's open item: read `NodeRelationCreationV2Consumer.java` to confirm whether the `node-relation-v2` Kafka fallback consumer re-authorizes permission-graph writes or trusts the queued message blindly — if it trusts the message, it is a second, currently-unenforced write path into the permission graph, and it must call this SDK before acting on any queued write.
- **AC:** a Kubernetes `Job` with no sidecar successfully calls the SDK and is granted fresh authority for an allowed action; the same `Job` is denied when its authority doesn't cover the requested action; a revoked-mid-flight scenario (role/capability removed while a batch job or Kafka message is queued) is rejected at execution time via a fresh SDK check, not silently permitted because the message was already in the queue; the `node-relation-v2` consumer, once confirmed to trust queued messages, is verified post-fix to call the SDK before applying any permission-graph write.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
