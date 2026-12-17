---
story_id: "2.3"
epic: 2
title: "Separate trust domains for production vs non-production"
source: docs/design/mobius-security-fabric-jira-plan.md
status: not-started
---

# STORY-2.3 — Separate trust domains for production vs non-production

- **Owner:** Platform Eng · **Points:** 8 · **Labels:** `epic-2`, `closes-invariant-3.2.10`
- **Design:** Per source spec §4.1, run separate Istio root CA/trust domains per environment (the exact domain strings below are this story's decision; story 2.1 owns the SPIFFE ID path-template convention those strings slot into, and its scoping decisions on federation/non-K8s support — both deferred to fast-follow — apply here too): `spiffe://prod.mobius.internal` for production and `spiffe://nonprod.mobius.internal` for non-production, with no shared root CA and no cross-trust configured between the two `istiod` control planes. Any sovereign/customer-isolated deployment gets its own trust domain (`spiffe://customer-<id>.mobius.internal`) rather than sharing the multi-tenant production domain — this story should stand up the production/non-production split now and document the customer-isolated pattern as the template for when that need arises. Because SPIRE (story 2.10 onward) will eventually issue these same domain strings, name the domains now exactly as the final target so no rename is needed at cutover.
- **AC:** a workload cert issued under `spiffe://nonprod.mobius.internal` is provably rejected by a production `PeerAuthentication`/mTLS check (connection fails, not silently downgraded); the reverse (prod cert presented to non-prod) is also rejected; the two trust domains' root CAs share no common trust anchor (verified by inspecting each `istiod`'s root cert bundle); a customer-isolated trust domain, if one exists in this phase, is confirmed isolated from both prod and non-prod via the same rejection test.

<!-- IMPLEMENTATION NOTES BELOW THIS LINE ARE PRESERVED ON RE-EXPLODE -->

## Implementation notes

(none yet)
