---
story_id: "6.3"
epic: 6
title: "Brokered object-store access"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-6.3 — Brokered object-store access

- **Owner:** Backend Eng · **Points:** 8 · **Labels:** `epic-6`, `closes-SC-I4`, `closes-SC-I5`
- **Design:** Build the object-store adapter per the §5.10 attest → authorize → native-action → evidence pattern, minting cloud-native short-lived scoped URLs (e.g. an S3 pre-signed URL) per breath rather than handing out standing bucket credentials. Policy constrains the URL to a specific bucket, prefix, object (or object pattern), operation (get/put/delete), maximum size, and the object's declared data classification, all derived from the breath's tenant/world/capability claims and the connection catalog's `allowed_capabilities`. Validate every requested path server-side against the authorized prefix to block traversal sequences (`../`, encoded variants, symlink-style tricks) before a URL is minted, enforce declared/actual size limits on both upload and download, and run type/decompression validation on any object that will be decompressed or parsed server-side to block decompression-bomb and content-type-mismatch attacks.
- **AC:** a request for an object outside the authorized bucket/prefix is denied even when the path contains traversal sequences (`../`, URL-encoded equivalents) designed to escape the prefix; an upload exceeding the configured size ceiling is rejected rather than truncated or silently accepted; a crafted small file that decompresses to an oversized payload is caught by decompression-bomb validation before it is fully expanded; an object whose actual content type doesn't match its declared/expected type is rejected; the adapter resists path traversal, oversized input, and cross-prefix access as a combined test suite (§25 t.40).

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
