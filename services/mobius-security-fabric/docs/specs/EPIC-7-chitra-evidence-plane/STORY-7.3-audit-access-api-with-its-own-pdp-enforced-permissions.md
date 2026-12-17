---
story_id: "7.3"
epic: 7
title: "Audit-access API with its own PDP-enforced permissions"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-7.3 — Audit-access API with its own PDP-enforced permissions

- **Owner:** SecPlat Eng · **Points:** 5 · **Labels:** `epic-7`, `closes-SC-G9`
- **Design:** Build audit access to the evidence plane as a separate API, gated by the PDP as its own privileged capability rather than as an implicit side-channel of any existing role. An auditor role granted read access to evidence records must not automatically inherit any relation or grant that would let them pivot from an evidence record's `connection_id`/`resource_hash` reference into the underlying secret, credential, or provider account it points to — that pivot has to go through the normal broker/Vault authorization path (§5.7/§5.8) and be denied there, exactly as it would for any other caller without that specific capability.
- **AC:** a user with the auditor role can successfully query evidence events (e.g. by breath_id, tenant_id, or time range) through the audit-access API; the same auditor role, attempting to use a `connection_id` or credential reference found in an evidence record to retrieve the underlying secret via the broker or Vault, is denied by PDP policy; granting the audit-access capability alone does not implicitly grant any `vault_read` or broker-execution capability; an actor without the audit-access capability is denied at the audit API even if they hold other unrelated privileged roles.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
