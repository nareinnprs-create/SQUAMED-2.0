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
## 12. Sixth slice: the developer portal (apps and keys)

The platform had an API and no way for a hospital's integration owner to use it without curl.

- **Page** `/(app)/developer` — developer accounts, apps, and the keys of the selected app, plus the
  sidebar entry. Built from house components (Card, Table, Badge, Input, Select, Modal, EmptyState).
- **Register account / app** — modals; scopes are typed as one line and parsed on submit
  (commas, semicolons or whitespace; blanks and duplicates dropped).
- **Keys** — issue shows the secret **once** in a dialog with an explicit warning, then the list shows
  only the prefix; revoke is disabled for anything not ACTIVE, and the status badge distinguishes
  active / revoked / expired.
- **Pure helpers tested without a browser** — `parseScopes`, `buildAppPayload` (trims, omits an empty
  description), `credentialBadge`.
- **Accessibility** — the page is added to the axe scan through `AXE_ONLY_ROUTES`; the visual
  regression set is unchanged because its baselines must be produced on the gate's Linux runner.

**Tests:** 10 in `developer.test.tsx` — helpers plus three interactions (list → keys, register an app
with parsed scopes, issue → secret shown once → revoke).

**Two harness facts this slice had to learn, both recorded in the test:** modals render through a
portal into `document.body`, and they stay mounted (hidden with `display: none`) when closed, so a
label lookup by text finds the *closed* modal's field first. Queries are scoped to the dialog by title.

**Still owed from 08.01:** OAuth `authorization_code` and its consent screen (the next slice: the
portal now exists to host it), and webhook/agent management in the portal.
## 13. Seventh slice: OAuth `authorization_code` and the consent screen

`client_credentials` let a backend mint tokens for itself. `authorization_code` lets a third-party app act **for a person** — which needs a human to say yes first.

- **Consent screen** `/(app)/developer/consent?client_id=…&redirect_uri=…&scope=…&state=…` — names the app, lists exactly the scopes it asks for, shows the host it will send the user back to, and offers Approve / Deny.
- **`GET /oauth/authorize/preview`** (authenticated) — app name plus the requested scopes, checked against what the app registered. The screen renders from this, so it never shows a scope the platform would refuse.
- **`POST /oauth/authorize`** (authenticated) — validates the client is ACTIVE, the redirect URI is an **exact** registered match, and every requested scope is one the app holds; then stores a single-use code and returns it on the redirect URI with `state` echoed.
- **`POST /oauth/token` `grant_type=authorization_code`** — client secret, code, and the **same** redirect URI; the code must be unused and unexpired. The token issued carries **only the approved scopes**, not the app's whole set.
- **Storage** `V133` `ecosystem.oauth_code` — SHA-256 of the code (256 random bits, five-minute life), client, app, approving user, redirect URI, scopes, expiry, `used_at`.
- **Deny** returns `error=access_denied` to the redirect URI with `state`.

**PIT `authorizationCodeCoverage`:** preview names the app; an unregistered scope and an unregistered redirect are both refused (400); approval returns a code on the registered URI with `state`; a mismatched redirect at exchange is refused; the exchanged token reads `/api/v1/patients` (200) but is refused `/api/v1/fhir/DiagnosticReport` (403) because `laboratory:read:lab` was registered for the app yet never approved; replaying the code is refused.

**Honest limitation:** the access token is an `api_credential`, so it is presented as `X-Api-Key`, not as an `Authorization: Bearer` header — one authentication path, and the API-key filter is the only one that understands it.

**Frontend:** `consent.test.tsx`, 5 tests — query parsing, the preview render, the approval POST body and navigation, and the deny redirect.

## 14. Incidental defect: reporting windows were local dates bounded in UTC

Running the suite across local midnight failed three unrelated PITs (BI, migration benchmark/ESG, and the
finance trial balance). One root cause, copied into five services: a period taken from a **local** date
was bounded in **UTC**, so an event at 00:52 local on the 1st fell into the previous UTC month. Finance
also derived **journal dates** from the instant in UTC, so those postings then fell outside their own
period's trial balance.

- All windows now go through `common.time.Periods` (`monthWindow`, `dayWindow`), and posting dates use
  `ZoneId.systemDefault()`.
- `PeriodsTest` (4) covers the boundary case, the month gap/overlap, and the half-open day window.
- The BI `periodRange` was folded into the same helper rather than kept as a second copy.

**Debt this exposes:** the system zone is the *server's*, not the hospital's. A multi-region group needs
a per-hospital timezone on the reporting boundary; today one server zone applies to every tenant.
## 15. Eighth slice: the portal manages webhooks and agents

The portal could register an app and issue keys. The two things a third-party integration actually lives on — webhook endpoints and agents — were API-only.

- **Webhook endpoints** — list per app (URL, subscribed events, status), register a new one (URL validated as absolute http(s) server-side), and open its **delivery log**: event type, status, attempts, last error. A failing endpoint is visible instead of only retried.
- **Agents** — list per app with code, tools, daily cost cap and status; register one (code, name, tools, events, cap); **activate/suspend** from the row. Activation still requires an eval run server-side — the button does not bypass that gate, it just surfaces it.
- `parseScopes` became `parseList`: scopes and event types are both one-line lists with the same separators, and one function that says what it does beats two.

**Tests:** 4 more in `developer.test.tsx` (14 total) — endpoints listed and their deliveries opened, endpoint registration payload, agent registration payload including the numeric cap, and suspend/activate hitting the right endpoints. Axe still clean on `/developer`.

**08.01 is now complete except for what is genuinely external:** the dual security review of the agent sandbox, and the third-party pilot 08.08 needs.