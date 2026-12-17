---
story_id: "5.7"
epic: 5
title: "Eliminate undocumented permanent bootstrap keys"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.7 — Eliminate undocumented permanent bootstrap keys

- **Owner:** Secrets Eng · **Points:** 5 · **Labels:** `epic-5`, `closes-SC-K8`, `depends-on-5.3`
- **Design:** Run a secret-zero audit across every connector to confirm each one's first credential (used to reach that provider's own management API before any Mobius-issued credential exists) follows one of §5.9's documented bootstrap patterns: platform workload identity, HSM-backed key, cloud workload federation, an approved human ceremony, or a one-time Vault-wrapped secret. For the TPU adapter's static deploy-time token specifically — flagged as matching none of these — either migrate it to an approved mechanism (most likely cloud workload federation or an HSM-backed key) or file and obtain sign-off on a time-bounded exception with an explicit owner and expiry, rather than leaving it undocumented and permanent.
- **AC:** the secret-zero audit produces a connector-by-connector inventory, and every connector's bootstrap mechanism maps to one of the five approved patterns or has an approved, time-bounded exception on file; the TPU adapter's token is either replaced with an approved mechanism or has a signed, dated, owner-attributed exception with an expiry, not left undocumented; any bootstrap credential without a matching pattern and without an approved exception blocks this story from closing; an exception on file has a scheduled re-review before its expiry so it can't silently lapse into permanence.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
