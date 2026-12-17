# infra/

Infrastructure-as-code for platform concerns that aren't a single
application service:

| Path | Covers | Spec reference |
|---|---|---|
| `mesh/` | Istio mTLS STRICT config, trust domains, EnvoyFilter PEPs, egress gateway, header sanitization, and (in parallel) the SPIRE build | §5.2, ADR-0002 |
| `k8s/` | Namespace layout, default-deny NetworkPolicy per namespace (story 2.14), resource limits/probes required by `docs/constitution.md` §5 | §4 Deployment Topology |
| `terraform/` | Vault/KMS/HSM provisioning, Redis (one-use/replay store), cloud resources | §5.6, §5.8 |

All three are placeholders — no code yet. OPA/Conftest policy-as-code
checks (constitution §5) apply to `terraform/` and `k8s/` once manifests
exist; wire them into `.github/workflows/ci.yml` at that point, not before
(a policy check with nothing to check against is dead CI time).
