---
story_id: "2.6"
epic: 2
title: "Istio egress gateway as the Controlled Egress Gateway"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.6 — Istio egress gateway as the Controlled Egress Gateway

- **Owner:** Platform Eng · **Points:** 8 · **Labels:** `epic-2`, `closes-SC-H1`, `closes-SC-H2`, `closes-SC-H7`
- **Design:** Author one `ServiceEntry` per approved external destination (e.g. `hosts: ["api.openai.com"]`, `ports: [{number: 443, name: https, protocol: TLS}]`, `resolution: DNS`, `location: MESH_EXTERNAL`) — no wildcard host entries, ever. Set `resolution: STRICT_DNS` with a short TTL (not cached indefinitely) so DNS is re-resolved on every connection, closing the DNS-rebinding path where a destination first resolves to an approved IP and later to an attacker-controlled one. Every agent-namespace `Sidecar` resource sets `outboundTrafficPolicy.mode: REGISTRY_ONLY` so any destination not explicitly listed in a `ServiceEntry` is refused at the sidecar itself, not merely logged — this is the control that actually stops SSRF, not the `ServiceEntry` allowlist alone.
- **AC:** an SSRF attempt to an arbitrary/internal IP not covered by any `ServiceEntry` is blocked at the sidecar; an SSRF attempt to a listed hostname that DNS-rebinds to a different (unapproved) IP mid-session is blocked on re-resolution, not permitted because the connection was "already established"; a request to a listed destination succeeds normally (no false-positive regression); a `Sidecar` missing `REGISTRY_ONLY` in any agent namespace is caught by a config-linting check before merge.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
