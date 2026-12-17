---
story_id: "5.6"
epic: 5
title: "KMS/HSM for non-exportable STS signing keys"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-5.6 — KMS/HSM for non-exportable STS signing keys

- **Owner:** Secrets Eng · **Points:** 5 · **Labels:** `epic-5`
- **Design:** Provision the Mobius STS's asymmetric signing key (ES256) inside a KMS/HSM per §5.8's key inventory table, using the standard asymmetric KMS/HSM signing API — no BLS scheme involved for this key, so the non-exportable guarantee is the standard one, not Web3Signer's caveated BLS case. All signing happens via an API call to the KMS/HSM; key material never leaves the device unencrypted and is never loaded into the STS process's own memory. Remove any code path or configuration that could load or export this key outside the KMS/HSM boundary.
- **AC:** a direct attempt to export the STS signing key via the KMS/HSM's own API fails with the provider's standard non-exportable-key error, verified against the actual API, not just application-level policy; the STS successfully signs tokens via the KMS/HSM API call across the normal range of token issuance; no code path in the STS service holds a private-key-material variable at any point, verified by static analysis; a runtime memory scan of the STS process while signing confirms no private key bytes are resident, only the signing API request/response.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
