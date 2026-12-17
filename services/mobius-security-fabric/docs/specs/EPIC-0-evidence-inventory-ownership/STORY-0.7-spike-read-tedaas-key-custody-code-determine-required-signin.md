---
story_id: "0.7"
epic: 0
title: "Spike: read `tedaas` key-custody code, determine required signing scheme"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-0.7 — Spike: read `tedaas` key-custody code, determine required signing scheme

- **Owner:** Chain Eng · **Points:** 3 · **Labels:** `epic-0`, `spike`, `blocks-5.11`, `blocks-6.7`, `closes-MAP-32`, `closes-T-09`
- **Design:** Read `tedaas`'s existing key-custody implementation (179 Go files, on disk since 31 Jul, never read for this purpose) to determine which signing scheme Mobius's blockchain/validator operations actually invoke: Eth1-style secp256k1 (PKCS#11-compatible, key material never leaves the HSM unencrypted) or Eth2/BLS (per Web3Signer's own documentation, BLS private keys are loaded into process memory for the life of the signing operation). This is load-bearing for spec §5.8's KMS/HSM key inventory and §5.11's Remote Signing Service: Web3Signer's "non-exportable" guarantee holds for the former and explicitly does not for the latter. It is also the last unverified Critical finding carried over from the original IAM Review (F-13/OQ-165).
- **AC:** written answer states explicitly which scheme(s) `tedaas` invokes (secp256k1, BLS, or both for different operation types), citing the specific code read as evidence; the answer is delivered and reviewed before stories 5.11 and 6.7 are finalized, not developed concurrently with them; if BLS/Eth2 signing is confirmed in use, spec §5.8's key-inventory table is updated to mark that key class "non-exportable: No" and 5.11 explicitly addresses the in-memory-key exposure window rather than relying on Web3Signer's default guarantee; the finding is recorded as closing F-13/OQ-165, with a pointer back to that finding ID.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
