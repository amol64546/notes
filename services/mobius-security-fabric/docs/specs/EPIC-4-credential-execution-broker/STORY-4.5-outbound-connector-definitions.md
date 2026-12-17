---
story_id: "4.5"
epic: 4
title: "Outbound connector definitions"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-4.5 — Outbound connector definitions

- **Owner:** SecPlat Eng · **Points:** 8 · **Labels:** `epic-4`, `closes-SC-H4`
- **Design:** Register one typed adapter per provider or provider-class in code per §5.7.3 (e.g. `connectors/openai_responses.go`, `connectors/stripe_charges.go`) rather than a caller-supplied or generic template. Each adapter statically declares its allowed method/path templates, request/response JSON schema, header allowlist, and payload size limits; a call outside that finite, code-reviewed operation set is rejected by the adapter itself before any outbound network call is made, making "allowlisted connector" an enforced code property rather than a documented convention.
- **AC:** a crafted request targeting a hostname, path, or HTTP method not declared in the adapter's allowlist is rejected before any outbound call, for every registered connector, verified by a red-team test suite run per connector; a payload not matching the adapter's declared JSON schema is rejected; a payload exceeding the adapter's size limit is rejected; a header outside the adapter's allowlist is stripped or the request rejected per the adapter's declared behavior, never passed through unmodified; adding a new provider requires a new code-reviewed adapter file — verified by confirming no generic/dynamic-template code path exists in the connector registry.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
