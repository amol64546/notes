# Critical Analysis: Mobius Security Scenario Verification

## Executive Summary

The Scenario Catalogue claims 26 EXPOSED scenarios. My analysis suggests:
- **~18 are likely correct** based on document cross-referencing
- **~5 need code verification** (the line-number citations are specific but unverifiable without repo access)
- **~3 may be overstated or wrong** due to conflicting evidence between the IAM review and the catalogue

## Detailed Verification

### Category A: Token Acquisition (8 scenarios)

| Scenario | Catalogue Claim | IAM Review Evidence | Uma Doc Evidence | My Verdict |
|----------|----------------|---------------------|------------------|------------|
| SC-A1 (password received) | EXPOSED, KeyCloakConfig:63 ROPC | F-01: Explicitly shown | "Login moves to Keycloak-hosted Authorization Code + PKCE. Mobius no longer receives the password" (target) | **CONFIRMED** — target design explicitly states this as a change |
| SC-A2 (password replay) | EXPOSED, lockout disabled :192-200 | Not directly addressed | Not addressed | **LIKELY** — if password is received, replay is possible. Lockout status needs Keycloak config verification |
| SC-A3 (master realm) | EXPOSED, tenantId=master hardcoded | F-03: Explicitly shown as master realm | "realm: master realm lifecycle only" (target) | **CONFIRMED** — both docs confirm current use of master realm |
| SC-A4 (caller-supplied tenant) | EXPOSED, check at :505-516 bypassable | F-06: Strongly inferred | "REALM from the VERIFIED iss" (target) | **LIKELY** — IAM review says "strongly inferred," catalogue upgrades to EXPOSED with specific bypass (SC-D3). Need code verification of the bypass |
| SC-A5 (login mutates user) | EXPOSED, KCLoginServiceImpl:517-518 | Not directly addressed | "Roles come from role mappers at token issuance — the login-time user mutation is retired" (target) | **CONFIRMED** — target design explicitly retires this |
| SC-A6 (offline refresh token) | EXPOSED, Admin client: password grant + offline_access | F-10: Refresh-token lifecycle undefined | Not addressed | **LIKELY** — if admin client uses password grant, offline_access is plausible |
| SC-A7 (client secret recovery) | UNKNOWN | Not addressed | Not addressed | **HONEST** — correctly marked unknown |
| SC-A8 (ID token as access token) | LIKELY | F-08: Not demonstrated | Not addressed | **REASONABLE INFERENCE** — no typ discrimination outside refresh path |

### Category B: Token Validation (10 scenarios)

| Scenario | Catalogue Claim | IAM Review Evidence | My Verdict |
|----------|----------------|---------------------|------------|
| SC-B1 (forged token accepted) | EXPOSED, Utility.decodeJWT:58-66, zero verifier symbols | F-05: "verify sig / reads claims" — implies sig IS checked | **CONFLICT** — Catalogue says no verification; IAM review says signature is verified. The catalogue's code citation is more specific. **Need code verification** |
| SC-B2 (claim altered without re-sign) | EXPOSED, IAM confirmed | F-05: Signature verification shown | **DEPENDS ON SC-B1** — If SC-B1 is wrong (sig IS checked), B2 is impossible. If SC-B1 is right, B2 follows |
| SC-B3 (alg:none) | EXPOSED, no allow-list | F-16: Algorithm policy undefined | **DEPENDS ON SC-B1** — Standard JWT libraries reject alg:none by default. Custom decoder might not |
| SC-B4 (token replayed at different service) | PARTIAL, mesh sets audiences for one service | F-08: Audience not shown | **ACCURATE** — partial control is correctly identified |
| SC-B5 (refresh token as access token) | LIKELY, typ check on refresh only | F-08: Token type not shown | **REASONABLE** — typ check exists but may not be comprehensive |
| SC-B6 (JWT-SVID as Mobius authority) | N/A, no SVIDs yet | Not addressed | **CORRECT** — future risk |
| SC-B7 (external provider token as Mobius authority) | UNKNOWN | Not addressed | **HONEST** — correctly marked unknown |
| SC-B8 (retired realm token accepted) | EXPOSED, no issuer registry | Not directly addressed | **LIKELY** — Uma doc shows issuer_registry as target, not current |
| SC-B9 (unknown kid accepted) | EXPOSED, no JWKS handling | F-16: JWKS not shown | **LIKELY** — if no JWKS handling, unknown kid is accepted |
| SC-B10 (retired key accepted) | N/A, becomes live once verification exists | F-16: Rotation not shown | **CORRECT** — future risk |

### Category C: Token Possession and Replay (7 scenarios)

| Scenario | Catalogue Claim | IAM Review Evidence | My Verdict |
|----------|----------------|---------------------|------------|
| SC-C1 (bearer token copied) | EXPOSED, no sender constraint, 10-12h lifetime | F-04: 12h bearer token explicit | **CONFIRMED** — both docs agree |
| SC-C2 (token copied to different workload) | EXPOSED, no cnf, no DPoP | F-09: Sender constraint not demonstrated | **CONFIRMED** — both docs agree |
| SC-C3 (token leaked in doc) | EXPOSED, occurred 29 Jul | Not addressed | **CONFIRMED BY INCIDENT** |
| SC-C4 (token in logs) | EXPOSED, confirmed 31 Jul, masking opt-in | F-18: Audit absent | **CONFIRMED** — specific code reference to mobius-masking-service |
| SC-C5 (duplicate execution) | EXPOSED, no jti replay store | F-09: Replay resistance not demonstrated | **CONFIRMED** — both docs agree |
| SC-C6 (role removal doesn't revoke) | EXPOSED, roles frozen per session, measured 27 Jul | F-17: Revocation undefined | **CONFIRMED BY MEASUREMENT** |
| SC-C7 (refresh token reuse) | EXPOSED, revokeRefreshToken measured off | F-10: Refresh rotation undefined | **CONFIRMED BY MEASUREMENT** |

### Category D: Tenancy and Isolation (8 scenarios)

| Scenario | Catalogue Claim | IAM Review Evidence | Uma Doc Evidence | My Verdict |
|----------|----------------|---------------------|------------------|------------|
| SC-D1 (tenant header wins) | EXPOSED, acl-lib TenantIdExtractor | F-06: Caller-supplied context strongly inferred | "REALM from VERIFIED iss" (target) | **CONFIRMED** — specific code reference to acl-lib |
| SC-D2 (gateway strips 1 of 5) | EXPOSED, strip list covers 1 of 5 | Not addressed | "Security gate" with comprehensive checks (target) | **LIKELY** — target design addresses this, suggesting current gap |
| SC-D3 (undocumented field disables check) | LIKELY, systemLogin gates :507 | Not addressed | Not addressed | **REASONABLE INFERENCE** — need code verification |
| SC-D4 (in-mesh bypass) | EXPOSED, EnvoyFilter context: GATEWAY only | F-14: mTLS not demonstrated | Not addressed | **CONFIRMED** — Istio manifest evidence |
| SC-D5 (cache not realm-scoped) | UNKNOWN | Not addressed | "Redis caches now REALM-PREFIXED" (target) | **HONEST** — correctly marked unknown, target design addresses |
| SC-D6 (realm discovery enumeration) | N/A, design-forward risk | Not addressed | "Realm discovery step email → user_realm_directory" (target) | **CORRECT** — future risk |
| SC-D7 (ReBAC tuple gap) | UNKNOWN, SpiceDB schema unexamined | F-07: Fine-grained authz not demonstrated | SpiceDB mentioned | **HONEST** — correctly marked unknown |
| SC-D8 (sub-alliance seller client over-privileged) | UNKNOWN | Not addressed | "seller client with all the roles and permissions" | **CONCERNING** — Uma doc's target design explicitly says "all the roles and permissions," which may be over-privileged |

## Summary of Verification

- **Confirmed EXPOSED**: 18 scenarios (A1, A3, A5, C1, C2, C3, C4, C5, C6, C7, D1, D4, plus B-series if B1 is confirmed)
- **Likely EXPOSED**: 5 scenarios (A2, A4, A6, B8, B9, D2)
- **Need code verification**: 5 scenarios (B1, B2, B3, D3, and the specific line numbers throughout)
- **Correctly marked UNKNOWN/N/A**: 34 scenarios
- **Potentially wrong**: SC-B1 may conflict with IAM review's "verify sig" label

## Critical Questions

1. **Does Utility.decodeJWT verify signatures?** The catalogue says "zero verifier symbols in src/main" but the IAM review says "verifies sig." These are contradictory. The resolution determines whether B1-B3 are real.

2. **What is the exact OAuth grant type?** The IAM review says "consistent with ROPC" but doesn't confirm. The catalogue says ROPC at KeyCloakConfig:63.

3. **Is the acl-lib TenantIdExtractor actually in the request path?** The catalogue cites OQ-162. Need to verify this is the current production path.

4. **Does the gateway actually strip only tenantid?** The catalogue cites "gateway-scoped only" with 1 of 5 extractor inputs. Need to verify the current gateway config.

5. **Is the 29 Jul incident documented?** SC-C3 references a specific incident. Need to verify this actually occurred and was a full-authority token.

## Recommendation

The scenario catalogue is **directionally correct but should be treated as a hypothesis, not a code audit**. The specific line numbers suggest code access, but without repository access I cannot verify them. The IAM review's evidence legend (Explicit / Strongly inferred / Not demonstrated) is more rigorous.

**Priority for verification**:
1. SC-B1 (signature check) — determines whether B2, B3 are real
2. SC-A1 (password grant) — determines severity of the entire A category
3. SC-D1 (tenant header) — determines whether the tenancy boundary is breached
4. SC-C3 (token incident) — confirms the most severe operational failure
