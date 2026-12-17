---
story_id: "2.2"
epic: 2
title: "Enforce mTLS STRICT mesh-wide"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.2 — Enforce mTLS STRICT mesh-wide

- **Owner:** Platform Eng · **Points:** 5 · **Labels:** `epic-2`, `closes-SC-E3`
- **Design:** Apply `PeerAuthentication` with `mtls.mode: STRICT` at the mesh (or, at minimum, per-namespace) level across every namespace in the §4.2 topology table, including gov-cloud — this authenticates the connection (proves both peers hold a valid mesh cert) but is a distinct control from the default-deny `NetworkPolicy` work in story 2.14, which restricts who may attempt a connection in the first place; both are required, neither substitutes for the other. Certificate lifetime follows Istio's default rotation (workload certs rotate on the order of hours) with no application-level action required, so this story is pure policy application plus verification, not new cert-management code. Treat this as the mesh-wide default and require any narrower PERMISSIVE exception (if one is ever proposed for a migration window) to be explicitly time-boxed and tracked, not left in place silently.
- **AC:** an unauthenticated/plaintext connection attempt into any mesh service is rejected, tested in every environment including gov-cloud; a connection presenting a cert from an untrusted root is rejected; the `PeerAuthentication` resource for every namespace in the §4.2 table is confirmed present and set to STRICT (no namespace silently defaults to PERMISSIVE); a rollout/upgrade does not silently widen any namespace back to PERMISSIVE (regression test in CI).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
