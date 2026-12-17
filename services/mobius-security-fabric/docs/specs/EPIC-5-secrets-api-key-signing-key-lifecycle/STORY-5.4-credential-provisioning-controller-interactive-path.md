---
story_id: "5.4"
epic: 5
title: "Credential Provisioning Controller: interactive path"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.4 — Credential Provisioning Controller: interactive path

- **Owner:** Secrets Eng · **Points:** 8 · **Labels:** `epic-5`, `depends-on-5.3`
- **Design:** The connection row itself is created via `POST /security/v1/connections` with `provisioning_path: "interactive"` (5.3 owns that shared creation endpoint); this story implements everything from `requested` onward for that path. Implement the interactive enrollment ingress as a one-time endpoint using Vault's response-wrapping (`wrap-ttl` on the write, §5.9), so the application tier that served the enrollment form can never itself retrieve the plaintext afterward — only the intended one-time unwrap can. The human completes the provider's own MFA/CAPTCHA directly against the provider; the UI displays only success, a fingerprint, and metadata after submission and never redisplays the secret, even to the submitter. For high-privilege keys, require a second approver's explicit action, distinct from the submitter, before the connection can leave `pending_approval` — the same privilege-driven gate 5.3 now applies to the programmatic path, so the requirement holds regardless of which path provisioned the connection.
- **AC:** the wrapped enrollment token expires after its configured `wrap-ttl` and a late unwrap attempt fails; an unwrap succeeds exactly once — a second unwrap attempt against the same wrapped token fails, verified by a direct replay test; the secret is never returned in any API response or rendered in the UI after initial submission, including to the original submitter, verified by inspecting every response the flow produces; a high-privilege enrollment cannot reach `active` without a recorded second-approver action distinct from the submitter's identity; the application tier's own Vault role is confirmed unable to unwrap the wrapping token, verified directly against Vault.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
