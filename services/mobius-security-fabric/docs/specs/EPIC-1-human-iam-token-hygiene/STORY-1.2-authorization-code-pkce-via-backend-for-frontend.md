---
story_id: "1.2"
epic: 1
title: "Authorization Code + PKCE via Backend-for-Frontend"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-1.2 — Authorization Code + PKCE via Backend-for-Frontend

- **Owner:** IAM Eng + Backend Eng · **Points:** 8 · **Labels:** `epic-1`, `P0`, `closes-F-02`, `closes-MAP-34`
- **Design:** Implement the BFF's four-endpoint contract exactly per spec §5.1: `GET /bff/login` sets `state`+`nonce`+PKCE (`S256`) and 302s to Keycloak's `GET /realms/{realm}/protocol/openid-connect/auth`; `GET /bff/callback` validates `state`/`nonce`/PKCE before exchanging the code server-side, then sets an HttpOnly/Secure/SameSite session cookie — never a token; `GET /bff/session` returns non-sensitive metadata only; `POST /bff/logout` performs Keycloak back-channel logout plus clears the cookie. Configure each client's `redirectUris` as an exact-match list with no wildcards, and enforce the session policy from the same section (max idle 8h default, 15 min for break-glass identities). Downstream services never see the human's Keycloak token: the BFF calls the Mobius STS on the user's behalf, forwarding `(iss, sub)` plus authentication assurance, and gets back a Mobius breath JWT.
- **AC:** a callback with a mismatched `state`, `nonce`, `redirect_uri`, or PKCE verifier is rejected (§25 t.8), each checked as a distinct test case; an automated browser test confirms no access/refresh token is readable from `localStorage`, `sessionStorage`, or a non-HttpOnly cookie after login; the session cookie is confirmed `HttpOnly`+`Secure`+`SameSite`; idle-timeout tests confirm invalidation at 8h for normal sessions and 15 min for break-glass; a `redirect_uri` not present verbatim in the client's allowlist is rejected before the BFF ever sees a code; downstream services observed via the BFF only ever receive a breath JWT, never the raw Keycloak token.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
