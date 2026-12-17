---
story_id: "7.1"
epic: 7
title: "Hash-chained evidence ingestion"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-7.1 — Hash-chained evidence ingestion

- **Owner:** SRE/DevOps · **Points:** 8 (re-estimate after 0.5) · **Labels:** `epic-7`, `blocked-by-0.5`
- **Design:** Build the Chitra evidence-plane ingestion API around the fixed event schema (`event_id`, `event_type`, `observed_at`, `breath_id`, `decision_id`, `token_jti`, `workload_id`, `actor.iss`/`actor.sub`, `tenant_id`, `world_id`, `capability_id`, `capability_version`, `connection_id`, `action`, `resource_hash`, `provider_request_id`, `result_class`, `policy_epoch`, `evidence_profile`, `previous_event_hash`, `event_hash`), chaining each event to the prior one via `previous_event_hash`/`event_hash` so tampering is detectable independent of storage-layer access control. Validate every incoming payload against an **allowlisted JSON Schema** at the ingestion boundary — any field not in the schema is rejected outright, not stripped — so no producer can accidentally log a secret by adding an unexpected field. Store events in append-only object storage or a database table where producer identities hold `INSERT`-only database-role grants with no `UPDATE`/`DELETE` role at all, enforced at the database-role level rather than by application convention.
- **AC:** an ingestion payload containing a field not in the allowlisted schema (e.g. a raw credential accidentally attached by a producer) is rejected at the API boundary, not silently stripped and stored; an attempt to `UPDATE` or `DELETE` a stored event fails at the database-role level even when attempted directly against the store, not just through the API; recomputing the `event_hash` chain over a sequence of events detects any single altered or reordered event; every consequential execution's evidence event correlates workload_id/actor/tenant_id/world_id/capability_id/decision_id/token_jti/connection_id/provider_request_id/result_class as a fully populated record (§25 t.44); evidence contains no raw secret material and passes tamper-integrity checks end-to-end (§25 t.45).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
