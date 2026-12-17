---
story_id: "6.8"
epic: 6
title: "Human-task approval with intent hashing (delivered via Human Approval Service)"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-6.8 — Human-task approval with intent hashing (delivered via Human Approval Service)

- **Owner:** Backend Eng · **Points:** 3 · **Labels:** `epic-6`, `closes-SC-I10`, `depends-on-3.8`
- **Design:** The core approval capability (request → owner review → approve/reject, intent-hash binding, expiry) is delivered by story 3.8's extension of `mobius-acl-web`'s existing accessibility-request workflow (`POST /v1/accessibility/requests`, `GET /v1/accessibility/requests/{id}`, `POST /v1/accessibility/requests/{id}/respond`) via the new `EXECUTION_APPROVAL` access-request type. This story's scope is wiring the specific human-task execution surfaces — manual ops runbooks and other human-triggered actions with consequential effects — so that each such surface, before proceeding, creates an `EXECUTION_APPROVAL` request carrying the action's `intent_hash`, `capability_id`, and a human-readable rendering of the intent (amount, counterparty, action, per the capability's registered `evidence_profile`), and blocks execution until a matching, unexpired, approved response exists. Reuse the existing approver-resolution path (migrated SpiceDB schema or RBAC role assignments) rather than building new approver-routing logic.
- **AC:** a runbook action with `require_human_approval` cannot proceed without a corresponding approved `EXECUTION_APPROVAL` record; an approval response is honored only if the `intent_hash` presented at execution time still matches the `intent_hash` that was approved; an attempt to execute a modified intent (changed amount, counterparty, or action) after human approval of the original is rejected because the intent hash no longer matches; an expired approval record is rejected even if it was originally approved; a rejected approval request blocks execution outright.

---

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
