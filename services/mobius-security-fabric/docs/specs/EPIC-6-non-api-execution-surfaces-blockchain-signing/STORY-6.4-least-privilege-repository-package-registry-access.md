---
story_id: "6.4"
epic: 6
title: "Least-privilege repository/package-registry access"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-6.4 — Least-privilege repository/package-registry access

- **Owner:** SRE/DevOps · **Points:** 5 · **Labels:** `epic-6`, `closes-SC-I6`, `depends-on-5.3`, `depends-on-5.4`
- **Design:** Replace the current broad, standing tokens used across the ~180-repo estate with per-breath provider installation tokens (e.g. a GitHub App installation token) scoped to exactly one repository and one operation class (e.g. `read`, `write-pr`, `release-publish`), minted through the repository adapter following the §5.10 pattern — never a static personal access token. The Credential Provisioning Controller (§5.9) issues these through its normal state machine so each grant is tied to a specific breath/connection rather than a long-lived secret checked into CI config, and the adapter rejects any request for an operation class or repository outside what the connection's `allowed_capabilities` permits.
- **AC:** a token minted for repo A cannot be used to authenticate against repo B, even within the same organization; a token scoped to the `read` operation class fails when used to attempt a `write`/push operation; no static, unscoped PAT remains in use for any of the ~180 repos after rollout, verified by an inventory sweep; a credential request for an operation class not in the connection's allowlist is denied at issuance rather than at the provider API; the resulting grant never spans more than one repository and one operation class in production use.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
