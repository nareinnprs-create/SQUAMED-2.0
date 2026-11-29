Starts chunk 8 with the part everything else depends on: **who a third party is, what app they registered, what a credential may do, and what happens when it exceeds that.** A developer platform without scoped credentials is a marketing page.

## What is built

| Deliverable | How |
|---|---|
| Developer accounts | Platform-level (developers are not hospital staff), unique email |
| App registration | Owned by a developer, bound to **one hospital**, scopes validated against the permission grammar at registration |
| API keys | `sq_<prefix>.<secret>`; prefix + BCrypt hash stored, secret shown **once**; expiry and revocation checked per request |
| Scope enforcement | Credential scopes become `PERM_<scope>` authorities; the permission evaluator checks those **before** the user's roles, so an app can never inherit a human's permissions |
| Rate limiting | Per-credential, per-minute budget in Redis → `429 RATE_LIMITED` |
| API analytics | Requests + errors per app per day (35-day retention) |
| Versioning | The OpenAPI snapshot is the contract, stamped into the generated client; the CI contract test fails on drift |

## Tests

PIT `developerPlatformCoverage`:

1. Registration; two scopes recorded; invalid scope → 400.
2. Secret shape; scoped read succeeds.
3. The app sees **its** tenant's patient and not the other hospital's.
4. A write outside its scopes → 403 with a valid key.
5. Unknown key → 401.
6. Analytics counted the requests and the 403.
7. Revocation takes effect on the next request.
8. The per-minute budget allows exactly `rateLimitPerMinute` and refuses the next call.

## Two design choices

- **Platform-level developer, hospital-bound app.** The account is not tenant-scoped; the *app* is. One key spanning hospitals is the failure mode that matters, and this makes it impossible rather than unlikely.
- **Analytics in Redis, not a table.** One row per API request would dwarf the clinical data on a busy integration; per-app daily counters answer "is my integration healthy" without a write per call.

## What this slice does not include

Webhooks (endpoint registration, HMAC delivery, retries), sandbox provisioning (the 06.08 seeding exists; the self-service flow does not), SDK generation, the portal UI, OAuth authorization-code clients, and the certification pipeline — which needs 08.03's marketplace to certify into. The section lands at **SECTION REVIEW** with those named.

Full chain: see CI on this PR.
