# API contract template

Copy this into the relevant `docs/specs/EPIC-*/STORY-*.md` file (as a new
"## API contract" section) for **any story that introduces or changes an
API endpoint**, before writing the implementation. This operationalizes
the Chief Architect's API Design Gate — see
`docs/design/platform-engineering-design-specifications.md` §16–17 for the
full rationale; this file is the fill-in-the-blanks version.

Don't skip fields. A field with nothing to say is itself a finding — e.g.
"Extension points: none identified" is a legitimate answer that invites
review, "not specified" invites a rejected design.

| Field | This story's answer |
|---|---|
| API surface name | |
| Resource | |
| Kind (resource / command / query / transition / event / notification / workflow run) | |
| Primary actor (human, agent, workflow, service, partner, compiler, marketplace operator) | |
| Tenant boundary | |
| Allowed states (valid source → target) | |
| Preconditions (validation, policy, evidence, dependencies) | |
| Postconditions (state changes, artifacts, events) | |
| Idempotency rule (key, payload hash, replay, conflict, expiry) | |
| Synchronous result | |
| Asynchronous events (with schema version) | |
| Failure modes (recoverable / non-recoverable) | |
| Retry behavior | |
| Compensation behavior (rollback, reversal, cancellation, manual review) | |
| Security policy (AuthN, AuthZ, scopes, tenancy, delegation, obligations) | |
| Audit requirements | |
| Observability fields (trace/correlation/causation/command/event/workflow IDs actually emitted) | |
| Version (API, schema, event, workflow) | |
| Extension points | |
| Non-goals (what this endpoint explicitly must not do) | |

**Design-gate questions** (answer in prose above the table, or inline
against the relevant row — see the source doc §16 for the full 14
questions if the table above doesn't surface something specific to this
endpoint, e.g. "how will this support the second, third, and fourth use
case?").

**Review rubric** (source doc §19) — a design at **2 or below is not
ready for implementation**; hold it for design-gate completion rather than
starting code against it.
