---
story_id: "4.7"
epic: 4
title: "Inbound webhook validation [FAST-FOLLOW — confirm assumption first]"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-4.7 — Inbound webhook validation [FAST-FOLLOW — confirm assumption first]

- **Owner:** SecPlat Eng · **Points:** 8 · **Labels:** `epic-4`, `fast-follow`, `closes-MAP-28`, `depends-on-3.4`, `depends-on-4.5`
- **Design:** Before treating this as deferred, confirm with the integrations owner whether any provider currently calls into Mobius via webhook (payment-provider webhooks, OAuth callbacks) per §5.7.4 — if one exists today, this moves back to launch scope immediately, since an unvalidated inbound path is a live gap, not hardening headroom. Once scoped, implement `POST /execution/v1/webhooks/{provider}`: (1) verify the payload signature against the provider's published scheme — HMAC over the raw body with a per-connection shared secret, or the provider's asymmetric webhook-signing key — before any parsing of the body; (2) check the provider-supplied event ID against a dedup store in the §5.6 Redis instance, keyed `webhook:{provider}:{event_id}`, rejecting a repeat; (3) never execute the implied action directly from the handler — translate the verified event into a normal breath-authority request routed through Resolve→PDP→STS→broker, exactly as an outbound-triggered action would be, so an inbound event carries no implicit trust for having arrived on an authenticated channel.
- **AC:** a payload with a valid signature but a previously-seen event ID is rejected via the `webhook:{provider}:{event_id}` dedup key, verified by a direct replay test; a payload with an invalid or missing signature is rejected before the body is parsed at all, verified by confirming only a signature-verification error surfaces (never a parse error) for a badly-signed payload; a validly-signed, non-replayed webhook results in a normal Resolve→PDP→STS→broker breath-authority request rather than a direct action, verified by tracing the call path; a webhook for a provider not registered in the connector definitions (§5.7.3) is rejected rather than silently accepted.

---

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
