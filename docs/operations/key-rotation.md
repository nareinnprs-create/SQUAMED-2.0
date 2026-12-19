# Key rotation and KMS hook (G4)

## JWT signing keys

- Configure `SQUAMED_SECURITY_JWT_KEYS={"old-kid":"...","new-kid":"..."}` and
  `SQUAMED_SECURITY_JWT_ACTIVE_KID=new-kid`; deploy, wait for access/refresh TTL expiry, then
  remove the old kid. Verification pins `kid`; kid-less legacy tokens are tried against all keys.
- On suspected compromise, rotate immediately and revoke active sessions via
  `POST /api/v1/identity/security/sessions/revoke-others` (or per-device revoke).

## Application KMS hook

- Status: `GET /api/v1/platform-ops/security/kms-status` (`platform-ops:read:security`).
- Rotate: `POST /api/v1/platform-ops/security/kms-rotations/rotate` with
  `{ "keyAlias": "squamed-data", "provider": "AWS_KMS", "kmsKeyId": "..." }`.
- Live mode requires:
  - `SQUAMED_KMS_PROVIDER=AWS_KMS` (or any value other than `LOCAL_KMS`/`SANDBOX`)
  - `SQUAMED_KMS_ENDPOINT` (rotate API URL)
  - `SQUAMED_KMS_API_KEY`
  - `SQUAMED_KMS_KEY_ID`
- The hook sends `POST` JSON `{"operation":"rotate","keyAlias":"...","keyId":"..."}` with
  `Authorization: Bearer <apiKey>`. Any 2xx response is accepted; `externalRef` is read from the
  JSON body if present. Non-2xx fails with `KMS_ROTATE_FAILED`.
- Sandbox mode records the rotation in `platform_ops.ops_kms_rotation` with
  `rotationMechanism=SANDBOX` and an `externalRef` prefixed `sandbox-kms:`.
- Every rotation marks the previous ACTIVE key for the same alias as `ROTATED`, stores version,
  next rotation date (default 90 days) and verifies `lastVerifiedAt`.
- Keys due within 7 days are counted in `/platform-ops/security/assurance-summary` and
  `/platform-ops/security/kms-status`.

## Database / storage encryption

- Postgres SSL: enforce `sslmode=require` on managed/Neon Mumbai connections.
- Encryption at rest: AES-256 on Neon/volume/object storage; `pgcrypto` extension is installed
  for hashing/encryption helpers.
- WORM audit export uses object-lock retention (10 years); verify via
  `GET /api/v1/platform-ops/security/worm-check`.
- Audit `audit.audit_log` cannot be moved or deleted by archival rules.
