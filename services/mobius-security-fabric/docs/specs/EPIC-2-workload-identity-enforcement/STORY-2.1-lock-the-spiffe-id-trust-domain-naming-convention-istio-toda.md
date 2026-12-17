---
story_id: "2.1"
epic: 2
title: "Lock the SPIFFE ID / trust-domain naming convention (Istio today, SPIRE-compatible by design)"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.1 — Lock the SPIFFE ID / trust-domain naming convention (Istio today, SPIRE-compatible by design)

- **Owner:** Platform Eng · **Points:** 5 · **Labels:** `epic-2`, `design-lock`, `blocks-2.10`, `blocks-2.11`, `blocks-2.12`, `closes-MAP-07`, `closes-MAP-36`
- **Design:** `istiod` today issues each workload's identity from its `ServiceAccount` + namespace as `spiffe://prod.mobius.internal/ns/<namespace>/sa/<service-account>`, with `PeerAuthentication` STRICT applied per-namespace; verify this coverage is actually true everywhere, including gov-cloud, rather than assumed. Document this exact string template as the fixed target that SPIRE's workload-attestation selectors (story 2.12) MUST reproduce byte-for-byte — this is the one hard constraint that makes the 2.13 cutover an infra/config change rather than a rename exercise across every Vault policy, Capability Registry `approved_workloads` entry, and `RequestAuthentication`/`AuthorizationPolicy` resource that already keys off this string. Also record the shared-process limitation as a deployment-topology constraint: if two logical agents share one pod/container they get one SPIFFE identity between them, so security-distinct agents MUST run in separate pods — the registration reconciler (story 2.4) enforces this via the Capability Registry's `approved_workloads` list. Separately, resolve and record the two open scoping questions that affect later work: whether per-marketplace multi-trust-domain federation is in scope for this build (feeds 2.10/§5.2.1a) and whether non-Kubernetes (VM/bare-metal) workload attestation is in scope now or deferred.
- **AC:** a written convention doc, signed off before story 2.12 begins, stating the exact trust domain name(s) and the `spiffe://<domain>/ns/<namespace>/sa/<service-account>` path template every future registration entry (Istio or SPIRE) must match; the doc explicitly states the shared-process-identity constraint and that it is enforced via story 2.4's reconciler; a documented, verified answer (not "TBD") on whether gov-cloud currently has full mTLS STRICT coverage; an explicit, dated decision recorded on multi-trust-domain federation scope and on non-Kubernetes workload support scope, each marked in-scope-now or deferred-to-fast-follow. Both are resolved as deferred-to-fast-follow: launch scope is a single fixed `prod.mobius.internal`/`nonprod.mobius.internal` domain pair (no per-marketplace federation) and K8s-only workload attestation (no VM/bare-metal support), per STORY-2.3's cross-referenced isolation decision and STORY-2.11/2.12's K8s-native design as written. Domain name strings themselves are STORY-2.3's decision to state; this story owns the ID template/path convention those strings slot into.

## Verification

Checked: no near-term multi-marketplace-isolation requirement or
specific non-K8s (VM/bare-metal) workload was identified anywhere in
this plan's scope as needing to join the trust boundary at launch. Both
are genuine security-architecture judgment calls (they determine whether
2.10-2.13's design as written is sufficient or needs rework), decided by
absence of a concrete near-term need rather than a formal security
review — no dedicated identity expert available, per
`docs/PROGRAM-RATIONALE.md`. Resolved via grilling session 2026-08-12;
revisit either decision if a concrete need materializes before cutover.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
