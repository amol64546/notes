---
story_id: "3.4"
epic: 3
title: "Redis-backed one-use/replay store with corrected role split"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-3.4 — Redis-backed one-use/replay store with corrected role split

- **Owner:** SecPlat Eng · **Points:** 5 · **Labels:** `epic-3`, `closes-SC-C5`, `closes-MAP-10`, `closes-MAP-22`
- **Design:** Single key schema, `jti:{jti} -> "1"` with `EX` set to `token exp - now` in seconds. Three components touch this key, each with exactly one permitted operation: the **Mobius STS** (3.3), at mint time, runs `SET jti:{jti} 1 EX {ttl} NX` to register the token; the **Breath Validator** (story 2.5), in the mesh `ext_authz` path, runs `EXISTS jti:{jti}` only — a peek that fast-fails if the key is already gone, and never deletes; the **broker** (story 4.1), or the executing non-API adapter, runs `GETDEL jti:{jti}` as the sole authoritative consumption step — if it returns nil, the token was already consumed and the broker denies with `REPLAY_DETECTED`. This three-way split (register at mint / peek at the mesh layer / consume exactly once at the point of actual execution) is a hard design constraint: if both the mesh layer and the broker independently deleted the same key, whichever ran first would cause the other to see a false replay and reject a legitimate first-time request. Deployment: a dedicated Redis instance or logical database (`SELECT` index), not shared with general application caching, so an unrelated cache-eviction policy or memory-pressure event cannot silently drop replay-critical keys. Any future change to the Breath Validator or the broker MUST preserve this split — peek-only at the mesh, delete-only at the broker.
- **AC:** concurrent replay of the same one-use token (two simultaneous execution requests carrying the same `jti`) results in exactly one `GETDEL` success at the broker and all others rejected with `REPLAY_DETECTED`; a mesh-layer `EXISTS` peek never deletes the key and never causes a legitimate first request to subsequently fail at the broker's `GETDEL` (regression test specifically for this failure mode); a token's key expires (via `EX`) at or before the token's own `exp`, so an expired-but-unconsumed key cannot be replayed after expiry; the replay-store Redis instance/logical DB is verified isolated from general application caching (distinct instance or `SELECT` index) so a cache-eviction event elsewhere cannot drop a live `jti` key; a `SET NX` at mint time against an already-existing `jti` (collision) is surfaced as a mint-time error rather than silently succeeding.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
