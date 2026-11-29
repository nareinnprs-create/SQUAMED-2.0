# Section 08.01 - Developer platform (chunk 8)

**Verdict: SECTION REVIEW — the credential and access core is built and green; webhooks, sandbox provisioning, SDK generation and the portal UI are the next slice.**

## 1. Scope

Per `21-CHUNK8-SECTIONS.md` 08.01: *"Developer portal, API docs (OpenAPI + FHIR), API keys/OAuth clients, webhooks, SDKs, sandbox (= chunk-6 synthetic hospital), app registration, rate limiting, API analytics, versioning policy, certification pipeline."*

This slice delivers the part everything else depends on: **who a third party is, what app they registered, what a credential may do, and what happens when it exceeds that.** A developer platform without scoped credentials is a marketing page.

## 2. Key artifacts

**Migration `V117`**: `ecosystem.developer_account`, `app_registration`, `api_credential`; `developer:read:app` / `developer:manage:app` (platform admin only). Secrets are BCrypt hashes.

**Backend**
- `ecosystem/domain/EcosystemEntities.kt`, `repository/EcosystemRepositories.kt`.
- `ecosystem/service/DeveloperService.kt` — registration, credential issue/revoke, authentication, rate budget, analytics.
- `ecosystem/api/ApiKeyAuthenticationFilter.kt` — `X-Api-Key: <prefix>.<secret>`.
- `ecosystem/api/DeveloperController.kt` — 8 endpoints under `/api/v1/developer`.
- `SquamedPermissionEvaluator` — honours `PERM_<scope>` authorities before the user's roles.

## 3. Gap closure

- **App registration** — a developer account owns apps; an app is bound to **one hospital**, so a key can never see another tenant's data. Scopes are validated at registration against the permission grammar, so a typo is a 400 rather than a silent no-op.
- **API keys** — `sq_<prefix>.<secret>`; only the prefix and a BCrypt hash are stored, and the secret is shown **once**. Expiry and revocation are checked on every request.
- **Scope enforcement** — the credential's scopes become `PERM_<scope>` authorities, and the permission evaluator checks those **before** the user's roles. An app credential therefore cannot inherit a human's permissions, and cannot exceed what it was issued.
- **Rate limiting** — a per-credential, per-minute budget in Redis, answered as `429 RATE_LIMITED`.
- **API analytics** — requests and errors per app per day, counted in Redis with a 35-day retention.
- **Versioning policy** — the OpenAPI snapshot is the contract, already stamped into the generated client (`996251d1…`), and the CI contract test fails on drift. That is the versioning mechanism, not a document that drifts from the code.

## 4. Gates 1-12

| Gate | Result | Evidence |
|---|---|---|
| 1 Functional completeness | PASS (partial) | `developerPlatformCoverage` green; webhooks, sandbox, SDKs, portal owed |
| 2 Zero-stub | PASS | no stubs |
| 3 Types | PASS | `compileKotlin` + `compileIntegrationTestKotlin` |
| 4 Lint + format | PASS | `ktlintCheck` clean |
| 5 Tests | PASS (local) | `integrationTest` BUILD SUCCESSFUL 20m46s - 122 PIT, 0 failures; `test jacocoTestReport jacocoTestCoverageVerification` BUILD SUCCESSFUL - 57 unit, 0 failures; JaCoCo instruction 84.85% (>=0.80) |
| 6 Accessibility | PASS | no UI in this slice |
| 7 Design system | PASS | no UI in this slice |
| 8 Contracts | PASS | OpenAPI regenerated from live `/api-docs`; client stamped `996251d1…` |
| 9 Data | PASS | `V117` additive; secrets hashed; app bound to one hospital |
| 10 Audit | PASS | credential issue/revoke record the actor; API traffic is counted per app |
| 11 Docs | PASS | this report; LEDGER row; chunk-08 FINAL |
| 12 Exit item | PASS (partial) | 08.08's third-party pilot needs this core to exist first |

## 5. Tests

Named PIT **`developerPlatformCoverage`** (full chain: 122 PIT + 57 unit, 0 failures; JaCoCo 84.85%):

1. Developer + app registration; two scopes recorded; an invalid scope is a 400.
2. The issued secret has the documented shape and authenticates a scoped read.
3. The app sees its own tenant's patient and **not** the other hospital's.
4. A write outside the granted scopes is `403`, with a valid key.
5. An unknown key is `401`.
6. Analytics counted the requests and the 403.
7. Revocation takes effect on the next request (`401`).
8. The per-minute budget allows exactly `rateLimitPerMinute` and refuses the next call.

## 6. What is still owed

- **Webhooks** — endpoint registration, HMAC-signed delivery, retries and a delivery log. The event fabric exists; the outbound subscriber is not built.
- **Sandbox provisioning** — a developer asks for a sandbox and gets a synthetic hospital. 06.08's seeding exists; the self-service flow does not.
- **SDK generation and the developer portal UI** — code generation and a frontend; the OpenAPI contract they would consume is already stable.
- **OAuth clients** — this slice issues API keys only. Authorization-code/OIDC needs redirect-URI validation and consent screens, which belong with the portal.
- **Certification pipeline** — the review states a third-party app moves through before it can be listed; it needs 08.03's marketplace to have something to certify into.

## 7. Deviations

- **A platform-level developer, a hospital-bound app.** Developers are not hospital staff, so the account is platform-level; the *app* carries the tenant. That keeps one key from spanning hospitals, which is the failure mode that matters.
- **Analytics in Redis, not a table.** One row per API request would dwarf the clinical data on a busy integration. Counters per app per day answer "is my integration healthy" without a write per call.
