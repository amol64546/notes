---
story_id: "1.7"
epic: 1
title: "Resource-server validation profile"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.7 — Resource-server validation profile

- **Owner:** IAM Eng + SecPlat Eng · **Points:** 13 · **Labels:** `epic-1`, `P0`, `critical`, `closes-SC-A8`, `closes-SC-B1`, `closes-SC-B2`, `closes-SC-B3`, `closes-SC-B8`, `closes-SC-B9`, `closes-F-05`, `closes-F-08`, `depends-on-3.7`
- **Design:** Replace `Utility.decodeJWT` (`:58-66`, zero verifier symbols anywhere in `src/main` — SC-B1, tokens accepted with no signature check at all) with a validating JWT library enforcing: a pinned asymmetric-algorithm allowlist (closes SC-B3 — today `alg` is read from the header untrusted, so `alg:none` or a symmetric-key swap would pass); `kid`-to-key resolution against issuer-pinned JWKS via the issuer registry (story 3.7), not an unpinned URL (closes SC-B9 — no JWKS handling exists today); exact `iss` match against the issuer registry (closes SC-B8 — tokens from retired or not-yet-approved realms are accepted today because no issuer allowlist exists); resource-specific `aud`; `exp`/`nbf`/`iat` with ≤30s clock skew; and `sub`+`azp` plus tenant/world claim-shape validation.
- **AC:** an ID token presented at an access-token-only endpoint is rejected (closes SC-A8); a token with one claim altered post-issuance and not re-signed is rejected, serving as the direct SC-B2 regression test; ≥8 distinct automated negative-test cases run in CI and gate merges, covering at minimum no/forged signature, `alg:none`, symmetric-key substitution for an asymmetric-expected key, unknown `kid`, wrong `iss`, wrong `aud`, expired `exp`, and >30s clock skew; a wholly forged token with a plausible claim set but no valid signature is rejected on every build, serving as the direct SC-B1 regression test; a token whose `iss` matches a retired or unapproved realm is rejected via the issuer registry (SC-B8 regression); a CI-gated repo grep confirms `Utility.decodeJWT` no longer appears anywhere in the resource-server validation path.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
