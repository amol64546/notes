---
story_id: "0.5"
epic: 0
title: "Confirm whether Chitra exists as a running service"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.5 — Confirm whether Chitra exists as a running service

- **Owner:** SRE/DevOps · **Points:** 1 · **Labels:** `epic-0`, `blocks-epic-7`
- **Design:** Per spec §5.12/§9, nothing reviewed so far (OSIB doc, 50-Agents doc) proves Chitra runs in production — both are silent on this, not confirming. Check the service registry and/or codebase directly: a running deployment/namespace, a repo with Chitra's name, or an equivalent artifact. This gates whether §5.12's seven mandatory evidence emitters (STS, PDP orchestrator, Breath Validator, Broker, Provisioning Controller, Remote Signing Service, BFF/Keycloak auth layer) get wired into an existing service (extend) or require a new append-only, hash-chained, allowlist-schema-validated service built from scratch (build) — a materially different Epic 7 scope either way.
- **AC:** written yes/no delivered with concrete evidence — a service-registry entry, a running deployment, or a specific repo/commit — not an absence of denial; the answer is delivered before Epic 7 is estimated, not after; if "no," a follow-up note re-scopes Epic 7's stories from extend to build and that note is visible to whoever estimates the epic; if "yes," the located service's current event schema and storage model are noted so Epic 7 can assess the gap against spec §5.12's target schema.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
