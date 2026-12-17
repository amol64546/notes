---
story_id: "3.8"
epic: 3
title: "Human Approval Service (extends existing ACL accessibility-request API)"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.8 — Human Approval Service (extends existing ACL accessibility-request API)

- **Owner:** ACL Eng + SecPlat Eng · **Points:** 8 · **Labels:** `epic-3`, `closes-MAP-25`, `reuse`, `depends-on-3.1`
- **Design:** Extends `mobius-acl-web`'s existing accessibility-request workflow — `POST /v1/accessibility/requests`, `GET /v1/accessibility/requests/{id}`, `POST /v1/accessibility/requests/{id}/respond` — which already implements "request → owner reviews → approve/reject" for resource-access requests. New `accessType: EXECUTION_APPROVAL` request type carries `intent_hash`, `capability_id`, a human-readable rendering of the intent (amount, counterparty, action — whatever the capability's registered `evidence_profile` requires be shown), and an expiry. `POST /v1/accessibility/requests` (existing endpoint, extended payload) creates the approval request; the designated approver is resolved via existing role/relationship data (migrated SpiceDB schema or RBAC role assignments) rather than new plumbing — **if no approver can be resolved for the request, `POST /v1/accessibility/requests` MUST fail at creation time with a typed error, rather than creating a request that can never be responded to.** `POST /v1/accessibility/requests/{id}/respond` (existing endpoint) records the decision — but the decision is only valid if the `intent_hash` presented at breath-authority request time still matches what was approved; a modified amount, recipient, or action after approval invalidates the approval record. The STS (3.3) requires a matching, unexpired, valid approval record before minting a token for any capability whose PDP obligation includes `require_human_approval: true`.
- **AC:** an approval granted for one `intent_hash` (e.g. a specific amount/recipient) does not authorize execution of a modified intent with a different `intent_hash` — the STS refuses to mint, verified by an intent-hash-mismatch test; an expired approval record is rejected by the STS even if the `intent_hash` still matches; the existing accessibility-request UI/API (non-`EXECUTION_APPROVAL` request types) continues to serve its original resource-access-request purpose unmodified by this extension; a capability with `require_human_approval: false` in its PDP obligations never blocks on an approval record, confirming the gate is obligation-driven and not applied blanket; the approver resolved for an `EXECUTION_APPROVAL` request is drawn from existing role/relationship data, not a newly introduced approver-assignment mechanism; creating an `EXECUTION_APPROVAL` request for a capability with zero resolvable approvers is rejected at creation time with a typed error — a direct test for this case, distinct from the intent-hash-mismatch and expiry tests above.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
