# VAPT scope and checklist (G4)

## Scope

- **In scope**: `squamed-core` REST API (`/api/v1/**`), web app (`apps/web`), Postgres schema,
  Redis/Kafka/object storage configuration, SSO/SCIM/MFA identity flows, integration hub probes,
  residency/assurance endpoints, container images built by this repo.
- **Out of scope**: third-party government endpoints (ABDM/NHCX/eSanjeevani/IRP/UPI) beyond
  adapter configuration, hospital LAN/printers/biomedical devices, physical security.
- **Rules of engagement**: staging/dedicated test tenants only; no destructive load; stop and
  notify on-call on Sev1; emergency contact `security@example.in` (replace per hospital);
  testing window and source IP allow-list agreed with operations.

## Checklist (tracked in `/api/v1/platform-ops/security/vapt/checklist`)

1. `VAPT_SCOPE` — scope, rules of engagement, contacts, test window.
2. `VAPT_AUTHZ` — cross-tenant IDOR/BOLA on patient, encounter, billing, audit, identity.
3. `VAPT_AUTH` — password policy, MFA enforcement, recovery codes, session revocation,
   break-glass self-approval blocked.
4. `VAPT_INJECTION` — SQLi, SSRF, command injection, file upload, JSON/XML parsing.
5. `VAPT_CRYPTO` — TLS, secrets in source/logs, encryption at rest, KMS hook.
6. `VAPT_AUDIT` — hash chain, WORM export, retention metadata.
7. `VAPT_DEPENDENCY` — dependency CVEs, CycloneDX SBOM, container scan, licenses.
8. `VAPT_DAST` — authenticated OWASP ZAP sweep.
9. `VAPT_RETEST` — retest high/critical findings and record evidence.

## Severity and SLA

| Severity | CVSS | Fix SLA | Finding status flow |
|---|---|---|---|
| Critical | 9.0–10.0 | 24 h | OPEN → IN_PROGRESS → RETEST → RESOLVED |
| High | 7.0–8.9 | 7 days | OPEN → IN_PROGRESS → RETEST → RESOLVED |
| Medium | 4.0–6.9 | 30 days | OPEN → IN_PROGRESS → RESOLVED |
| Low / Info | < 4.0 | 90 days | OPEN → RESOLVED / ACCEPTED |

## Evidence

- Findings stored in `platform_ops.ops_vapt_finding` with CVSS, component, evidence, remediation,
  owner and due date; export via `GET /api/v1/platform-ops/security/vapt/findings.csv`.
- Automated scripts under `scripts/security-*` produce SAST/DAST/SBOM/dependency evidence.
- Formal third-party VAPT execution is an external human engagement; this repository supplies
  the scope, tracking and tooling.
