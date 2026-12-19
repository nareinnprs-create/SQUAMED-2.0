# Identity: SSO, SCIM, MFA, sessions and break-glass (G1)

Migration: `V291__identity_sso_scim_mfa_security.sql`. UI: `/login` (SSO buttons,
MFA verification/enrolment, recovery-code entry) and `/settings` (MFA recovery codes,
sessions/devices, SSO/SCIM/security-policy/break-glass administration).

## SSO (OIDC / SAML / LDAP)

Admin endpoints (`/api/v1/identity/sso`):

| Method | Path | Permission | Notes |
|---|---|---|---|
| GET | `/configs` | `identity:read:sso` | Tenant + global configs, readiness, missing keys, last test |
| POST | `/configs` | `identity:manage:sso` | Upsert by `code`; secrets masked (`********`) on read and preserved when blank/masked |
| DELETE | `/configs/{id}` | `identity:manage:sso` | Delete provider |
| POST | `/configs/{id}/test` | `identity:manage:sso` | Live reachability probe or sandbox readiness |

Public login endpoints (`/api/v1/auth/sso`, permitted without a session):

| Method | Path | Notes |
|---|---|---|
| GET | `/providers?hospitalId=` | Enabled providers (code, name, type, effective mode) |
| POST | `/{code}/start?redirectUri=` | Returns `redirectUrl` + `state`. OIDC builds authorization URL; SAML builds deflated `AuthnRequest`; LDAP returns password-login instruction |
| GET/POST | `/{code}/callback` | OIDC code exchange + JWKS RS256 ID-token verification; SAML response parse + XMLDSig verification; sandbox fallback accepts `email` |
| POST | `/{code}/ldap-login` | LDAP bind + search (`{username, password, hospitalId?}`) |
| GET | `/{code}/status` | Provider readiness and endpoint metadata |

Config JSON examples:

- OIDC: `issuer`, `authorizationEndpoint`, `tokenEndpoint`, `userinfoEndpoint`,
  `jwksUri`, `clientId`, `clientSecret`, `redirectUri`, `scopes`, `sandboxEmail`,
  `requireSignature`.
- SAML: `idpSsoUrl`, `spEntityId`, `redirectUri`, `idpCertificate` (base64 X.509),
  `emailAttribute`, `sandboxEmail`, `requireSignature`.
- LDAP: `url`, `baseDn`, `bindDn`, `bindPassword`, `searchFilter` (use `{0}` for username),
  `emailAttribute`, `nameAttribute`, `sandboxEmail`.

Mode: `SANDBOX` (default, no external calls) or `LIVE`. If `LIVE` is requested but required
config is missing, the provider stays in sandbox and reports `missingConfig`. Live SAML ACS
should point at `POST /api/v1/auth/sso/{code}/callback` (or a frontend relay that posts the
form fields to that endpoint); OIDC redirect URI should be the web `/login` page with the
provider remembered in `localStorage` or a `?sso=<code>` query parameter.

## SCIM 2.0 provisioning

Admin token endpoints (`/api/v1/identity/scim`, permission `identity:manage:scim`):
`GET/POST /tokens`, `POST /tokens/{id}/revoke`, `GET /logs`. Tokens are `scim_<prefix>.<secret>`,
stored hashed, and shown once.

SCIM endpoints (`/api/v1/scim/v2`, `Authorization: Bearer <token>`):

- `GET /ServiceProviderConfig`
- `GET /Users?filter=userName eq "..."` / `POST /Users`
- `GET|PUT|PATCH|DELETE /Users/{id}` (delete deactivates the user; `active=false` disables)
- `GET|POST /Groups`, `PATCH|DELETE /Groups/{id}` (groups map to roles; members get/lose the role
  in the token's hospital scope)

Example create user payload:

```json
{
  "schemas": ["urn:ietf:params:scim:schemas:core:2.0:User"],
  "userName": "nurse1@hospital.in",
  "externalId": "hr-1024",
  "name": { "givenName": "Asha", "familyName": "Rao" },
  "active": true,
  "roles": [{ "value": "NURSE" }]
}
```

## MFA enforcement and recovery codes

- Security policy (`/api/v1/identity/security/policy`, `identity:read|manage:security`):
  `mfaRequiredAll`, `mfaRequiredRoles`, `sessionIdleMinutes`, `maxActiveSessions`,
  `breakGlassMaxMinutes`.
- On password/SSO/LDAP login, a user with MFA enabled receives `MFA_REQUIRED`; a user covered by
  policy without MFA receives `MFA_ENROLLMENT_REQUIRED` with a 10-minute `mfaToken`.
- Enrolment: `POST /api/v1/auth/mfa/enroll` (`{mfaToken}`) returns `otpAuthUrl`/`secret`;
  `POST /api/v1/auth/mfa/enroll/confirm` (`{mfaToken, code}`) enables MFA, returns 10 one-time
  recovery codes and a login result.
- Self-service recovery codes: `GET /api/v1/auth/mfa/recovery-codes` (remaining count),
  `POST /api/v1/auth/mfa/recovery-codes` (regenerate, shown once, hashed at rest).
- `POST /api/v1/auth/mfa/verify` accepts a 6-digit TOTP or a one-time `XXXX-XXXX` recovery code.
- `maxActiveSessions` is enforced at login (oldest sessions revoked and blacklisted).

## Sessions, devices and break-glass

- `GET /api/v1/identity/security/sessions`, `DELETE /sessions/{id}`,
  `POST /sessions/revoke-others` (self-service).
- Existing device registry remains at `GET/DELETE /api/v1/auth/devices`.
- Break-glass (`/api/v1/identity/security/break-glass`): any authenticated user can request
  (`reason`, `scope`, optional `expiresAt`, capped by policy); `identity:approve:breakglass`
  approves/rejects (self-approval blocked); `identity:manage:security` revokes; the requester
  redeems an approved request (`POST /{id}/redeem`) to receive a short-lived access token carrying
  the approved scope (`bg` claim) and a revocable session.
