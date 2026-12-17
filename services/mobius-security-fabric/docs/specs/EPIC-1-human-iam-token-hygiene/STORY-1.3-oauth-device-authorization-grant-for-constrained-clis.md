---
story_id: "1.3"
epic: 1
title: "OAuth Device Authorization Grant for constrained CLIs"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.3 — OAuth Device Authorization Grant for constrained CLIs

- **Owner:** IAM Eng · **Points:** 5 · **Labels:** `epic-1`, `closes-MAP-04`
- **Design:** Implement `POST /v1/oauth/device/authorize` → poll `POST /v1/oauth/device/token` per the constrained-CLI row of spec §5.1's flow table. Honor `authorization_pending` (keep polling at the given interval) and `slow_down` (increase interval) as normal flow states, not failures. Rate-limit the poll endpoint per `device_code`/client to blunt brute-force `user_code` guessing, and size `user_code` entropy so it resists brute-force within its validity window — the same window a legitimate user has to type it in.
- **AC:** a token is issued only after the human completes out-of-band verification — a poll before verification returns `authorization_pending`, not a token; a client polling faster than the returned interval after receiving `slow_down` gets throttled further rather than gaining an advantage; a brute-force simulation against `user_code` fails to guess a valid code before it expires; an expired device code's token request returns `expired_token`, not a token; the poll endpoint is rate-limited independent of any single `device_code` to prevent abuse across many concurrently-issued codes.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
