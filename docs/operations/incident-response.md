# Security incident response (G4)

## Severity

| Severity | Examples | Response |
|---|---|---|
| SEV1 | Confirmed cross-tenant data exposure, audit tampering, key compromise, prolonged outage | Immediate incident commander, containment, DPDP/CERT-In assessment |
| SEV2 | Auth bypass, privilege escalation, ransomware attempt, integration credential leak | Same-day containment, DPO notification assessment |
| SEV3 | Isolated service degradation, failed probe/backup, medium finding exploited | Next-business-day |
| SEV4 | Low-risk misconfiguration, informational | Scheduled fix |

## Lifecycle (also seeded in `/api/v1/platform-ops/security/incidents/checklist`)

1. **Declare** — `POST /api/v1/platform-ops/security/incidents` with title, severity, category,
   commander, summary, linked alert code. Ref format `INC-YYYYMMDD-XXXXXX`.
2. **Contain** — revoke sessions (`POST /api/v1/identity/security/sessions/revoke-others` or
   device revoke), revoke SCIM tokens/API keys, rotate KMS/JWT keys
   (`POST /api/v1/platform-ops/security/kms-rotations/rotate`), block egress if needed.
3. **Eradicate** — patch root cause, remove persistence, verify audit hash chain
   (`GET /api/v1/platform-ops/security/worm-check`).
4. **Recover** — restore from backup/DR if needed (`POST /api/v1/platform-ops/reliability/backup-drills/restore-drill`),
   run smoke and tenant isolation suite (`/platform-ops/security/tenant-isolation-suite`).
5. **Notify** — assess DPDP breach notification and CERT-In 6-hour reporting obligations; notify
   DPO/hospital/regulator as required.
6. **Review** — `PATCH /incidents/{id}` with rootCause, actions, status RESOLVED; add timeline
   events with `POST /incidents/{id}/events`.

## Alert-to-incident link

`AlertEvaluationService` creates a deduplicated OPEN error event (fingerprint `alert:<ruleId>`)
when an alert fires. The on-call operator converts a confirmed alert into an incident and records
the alert code in `linkedAlertCode`.
