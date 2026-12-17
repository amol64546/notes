---
story_id: "1.12"
epic: 1
title: "Mandatory secret-redaction logging hook"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.12 — Mandatory secret-redaction logging hook

- **Owner:** Backend Eng + Secrets Eng · **Points:** 5 · **Labels:** `epic-1`, `P0`, `closes-SC-C4`
- **Design:** `mobius-masking-service` exists but registers no logging hook — masking is opt-in per call site, confirmed 31 Jul as a live exposure (a token or password reaching the log aggregator, SC-C4). Register it as a mandatory hook in the shared logging middleware/library (formatter or appender level, not a function callers must remember to invoke) so every log line, span attribute, and error body is redacted before it leaves the process — opt-out for a reviewed, explicitly non-sensitive field, rather than opt-in for sensitive ones. This ships once, in the shared library, and every service picks it up on its next dependency bump. Distinct from Chitra's evidence-plane allowlist redaction (story 7.1) — this covers general application logging, a different and previously uncontrolled surface.
- **AC:** a test log statement containing a raw token/password, emitted from any service using the shared logging library, is redacted in the aggregator with no per-call-site masking call required; a full-repo grep confirms redaction is wired at the shared logging library's formatter/appender level, not at scattered ad hoc call sites; a service that has never called `mobius-masking-service` directly still has its logs redacted after picking up the updated shared library, with no code change beyond the version bump; a reviewed, explicitly-allowlisted non-sensitive field is confirmed NOT redacted, proving the opt-out list works without over-redacting useful logs; the fix is confirmed distinct from and does not replace Chitra's evidence-plane allowlist schema (story 7.1) — both are verified present independently.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
