---
story_id: "8.2"
epic: 8
title: "Automate the full conformance suite as a CI gate"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-8.2 — Automate the full conformance suite as a CI gate

- **Owner:** SRE/DevOps · **Points:** 13 · **Labels:** `epic-8`, `P0`
- **Design:** Build a test harness that executes all 50 acceptance/conformance tests defined in the source spec (§3/§20/§25) as an automated pipeline stage, and wire it to block production deploys on any failure — not just report. Stand the harness up as soon as the first components exist to test against (e.g. Resolve, STS, PDP orchestrator from earlier epics), running against whatever subset is testable at that point, rather than waiting until all 50 tests can pass at once. Add test cases incrementally as each epic (8, 9, and prior epics covering §5.x components) lands its corresponding behavior, so the suite's pass count grows monotonically alongside the build instead of arriving as one large end-of-programme deliverable. Each test case should map traceably to the invariant, MAP finding, or trace (T-0x) it verifies, matching the cross-reference table in spec §10 (Invariant/MAP/Trace-to-Control mapping).
- **AC:** all 50 conformance tests are present and passing (50/50) before Epic 8 is marked done; the suite runs automatically on every deploy that touches a component with existing test coverage, not only at a single launch checkpoint; a deliberately broken build (e.g. reverting one component's fix) causes the corresponding test(s) to fail and the pipeline to block the deploy; each test's mapping to its source invariant/MAP-finding/trace is documented and reviewable; partial coverage during early epochs is visible in CI output (e.g. "12/50 implemented, 12/12 passing") rather than silently reported as green.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
