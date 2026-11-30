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

## 8. Second slice landed: webhooks and a self-service sandbox

Two of the five owed items are now built.

- **Webhooks** — `ecosystem.webhook_endpoint` + `webhook_delivery` (`V124`). An app subscribes to catalog event types; every delivery is **HMAC-SHA256 signed over the exact body** (`X-Squamed-Signature: sha256=…`), recorded per attempt, and retried up to three times. The bridge is its own Kafka consumer group (`…-webhook`) with its own cursor, so it sees every event independently of the notification bridge.
- **Sandbox** — `POST /api/v1/developer/sandbox` creates a real hospital flagged `sandbox` and seeds it through 06.08's `SandboxService`, so a sandbox cannot drift into something production does not run. It returns the hospital, the seeded count and a sample MRN.

**PIT `webhooksAndSandboxCoverage`** stands up a local HTTP receiver, registers it, creates a patient, waits for the `patient.created` delivery and then **recomputes the HMAC from the received body** and asserts it matches the header. A webhook that is delivered but not verifiable is not a webhook.

**Still owed from this section:** SDK generation, the portal UI, OAuth authorization-code clients, and the certification pipeline (which needs 08.03's marketplace — now built, so it is the next slice).

**Deviation:** the signing secret must be readable to compute the HMAC, so it is stored as issued rather than hashed. At-rest encryption via a KMS is owed and recorded here rather than implied by a `secret` column name.
### Full-chain evidence for the second slice

`integrationTest` **BUILD SUCCESSFUL 14m08s — 129 PIT, 0 failures**; `test` + JaCoCo **57 unit, 0 failures, instruction 84.85%**.

**A defect this slice introduced and fixed:** the first version ran the retry pass as `@Scheduled`, and Spring's default scheduler pool is one thread. The retry blocks on a third-party HTTP call, so it starved the audit-chain batcher (250 ms cadence) and the realtime bridge — three unrelated tests failed together (`dlqDepthAndAuditBreachGaugesFlip` saw no chain-linked audit row within 10 s, `redAndBusinessMetricsCoverage` saw no WS frame, `chargeCaptureLedgerCoverage` saw no charge from a lab release). The retry now owns a dedicated daemon thread with a bounded batch, so blocking I/O can never sit in the shared scheduler. All four tests pass together; the full suite is green.
## 9. Third slice: the certification pipeline

`publish` no longer rests on a security gate alone. A listing needs a **certification record** covering the checklist the marketplace promises (`V128`):

- Four criteria — `security_review`, `eval_passed`, `docs_complete`, `support_contact` — recorded as a map; `PASSED` only when every one is true.
- An unknown criterion is `CERTIFICATION_CRITERION_UNKNOWN`, so a typo cannot silently certify nothing.
- The record is **per listing version**: a v2 needs its own certificate, because inheriting v1's approval is exactly how a regression ships under an old signature.
- `publish` refuses a listing without a `PASSED` certificate for the version being published (`LISTING_CERTIFICATION_REQUIRED`).

**PIT `certificationPipelineCoverage`:** publish without a certificate → 400; a failed criterion → `FAILED` and still blocked; an unknown criterion → 400; all four pass → `PASSED` and publish succeeds; a v2 without its own certificate → blocked.

**Still owed from 08.01:** SDK generation, the portal UI, and OAuth authorization-code clients.
## 10. Fourth slice: OAuth client credentials

A backend that mints short-lived tokens instead of holding a long-lived key (`V130`).

- `POST /developer/apps/{id}/oauth-clients {redirectUris}` issues a `client_id` (`soc_…`) and a secret **shown once**; redirect URIs are validated as absolute http(s) URLs at registration.
- `POST /api/v1/oauth/token {grantType, clientId, clientSecret}` (public endpoint) supports **`client_credentials`** and returns a Bearer token with `expires_in: 3600`.
- **The token is an `api_credential` row with an expiry** — it travels the same filter and the same `PERM_<scope>` check as an API key. One authentication path, not two.

**PIT `oauthClientCredentialsCoverage`:** an invalid redirect URI is refused; a wrong secret is refused; `authorization_code` is refused with `OAUTH_GRANT_UNSUPPORTED` rather than silently downgraded; a valid exchange returns a token that authenticates a scoped read (200) and is refused a write outside the app's scopes (403).

**Still owed:** `authorization_code` — it needs a consent screen for a human to approve the grant, which belongs with the portal. Issuing a code with nobody to approve it would be theatre. SDK generation and the portal UI are also still owed.
## 11. Fifth slice: the generated SDK

The contract was stable; the client was not. `packages/sdk` is generated from
`docs/contracts/openapi-v1.json` — 881 operations keyed by `METHOD path` — with a small dependency-free
fetch wrapper.

- **Generated, not written** — `scripts/render.mjs` (pure) + `scripts/generate.mjs` (CLI). The drift
  test renders in memory and compares with the committed file, so a contract change without a
  regeneration fails CI. The renderer was split out of the CLI for exactly this reason: the first
  version imported the CLI, which rewrote the file before comparing and could never fail.
- **Keys are `METHOD path`, not `operationId`** — Spring derives ids such as `create_1` from method
  names, so a controller rename would break every caller without changing the API.
- **Runtime** — `SquamedSdk.call(id, { pathParams, query, body, headers })`: path substitution with
  encoding, query serialisation (arrays repeated, null/undefined skipped), bearer token per request,
  `ApiError` carrying the platform's `code`, `onUnauthorized` on 401, `undefined` on 204. No runtime
  dependencies.
- **README** for third-party developers, including the regeneration command.

**Tests (`packages/sdk/src/sdk.test.ts`, 7):** drift against the snapshot (verified to fail when the
file is stale), path/query building with encoding, JSON body + bearer header, missing path parameter,
error-envelope mapping to `ApiError`, 204 and 401 behaviour.

**Still owed from 08.01:** the developer portal UI and OAuth `authorization_code` (which needs a
consent screen, i.e. the portal).